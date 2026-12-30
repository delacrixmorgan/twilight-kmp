package data.daylight

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class TimeTextTest {

    @Test
    fun `Given a time When shown in both clocks Then midnight and noon are right`() {
        val expected = mapOf(
            "00:00" to ("0:00" to "12:00 am"),
            "00:05" to ("0:05" to "12:05 am"),
            "06:05" to ("6:05" to "6:05 am"),
            "11:59" to ("11:59" to "11:59 am"),
            "12:00" to ("12:00" to "12:00 pm"),
            "13:05" to ("13:05" to "1:05 pm"),
            "23:59" to ("23:59" to "11:59 pm"),
        )
        assertEquals(expected, expected.mapValues { (time) ->
            val localTime = LocalTime.parse(time)
            localTime.toText(is24Hour = true).toString() to localTime.toText(is24Hour = false).toString()
        })
        assertEquals(TimeText("1:05", HalfOfDay.Pm), LocalTime(13, 5).toText(is24Hour = false))
        assertEquals(TimeText("13:05", null), LocalTime(13, 5).toText(is24Hour = true))
    }

    @Test
    fun `Given a range When in one half of the day Then the half is named once`() {
        fun range(start: String, end: String, is24Hour: Boolean = false) =
            formatRange(LocalDateTime.parse(start), LocalDateTime.parse(end), is24Hour)
        assertEquals("19:30–20:30", range("2026-12-29T19:30", "2026-12-29T20:30", is24Hour = true))
        assertEquals("7:30–8:30 pm", range("2026-12-29T19:30", "2026-12-29T20:30"))
        assertEquals("11:30 am–1:30 pm", range("2026-12-29T11:30", "2026-12-29T13:30"))
        assertEquals("10:00 pm–12:00 am", range("2026-12-29T22:00", "2026-12-30T00:00"))
        // Both are "pm", but not the same afternoon.
        assertEquals("8:00 pm–7:00 pm", range("2026-12-29T20:00", "2026-12-30T19:00"))
    }

    @Test
    fun `Given a distance from now When shown Then it drops the minutes from a day`() {
        assertEquals("Now", formatSpan(0.minutes))
        assertEquals("+6 h 25 min", formatSpan(6.hours + 25.minutes))
        assertEquals("+6 h", formatSpan(6.hours))
        assertEquals("−45 min", formatSpan(-45.minutes))
        assertEquals("−1 h 5 min", formatSpan(-65.minutes))
        assertEquals("+23 h 59 min", formatSpan(1.days - 1.minutes))
        assertEquals("+1 day", formatSpan(1.days + 20.minutes))
        assertEquals("+1 day 6 h", formatSpan(30.hours + 25.minutes))
        assertEquals("+2 days", formatSpan(2.days))
        assertEquals("−1 day", formatSpan(-1.days))
    }

    @Test
    fun `Given a zone When its offset is shown Then it is the one for that moment`() {
        fun offset(zoneId: String, moment: String = "2026-12-29T13:05") = formatOffset(TimeZone.of(zoneId), at(moment))
        assertEquals("GMT+11", offset("Australia/Melbourne"))
        assertEquals("GMT+10", offset("Australia/Melbourne", "2026-07-01T12:00"))
        assertEquals("GMT+5:30", offset("Asia/Kolkata"))
        assertEquals("GMT+5:45", offset("Asia/Kathmandu"))
        assertEquals("GMT−5", offset("America/New_York"))
        assertEquals("GMT−3:30", offset("America/St_Johns"))
        assertEquals("GMT", offset("Europe/London"))
        assertEquals("GMT+1", offset("Europe/London", "2026-07-01T12:00"))
    }

    @Test
    fun `Given a typed time When it is one Then every accepted form is read`() {
        listOf("15:10", "15.10", "1510", " 15:10 ").forEach { assertEquals(LocalTime(15, 10), parseTime(it), it) }
        listOf("6:45", "6.45", "645", "06:45", "0645").forEach { assertEquals(LocalTime(6, 45), parseTime(it), it) }
        assertEquals(LocalTime(0, 0), parseTime("0:00"))
        assertEquals(LocalTime(23, 59), parseTime("2359"))
    }

    @Test
    fun `Given typed text When it is not a time Then it is refused`() {
        listOf("", " ", "24:00", "2400", "7:60", "760", "7", "15", "7:5", "15:100", "15101", "-7:00", "7:00:00", "7-00", "noon")
            .forEach { assertNull(parseTime(it), it) }
    }

    @Test
    fun `Given the 12-hour clock When a time is typed Then the half only applies where it is needed`() {
        assertEquals(LocalTime(15, 10), parseTime("3:10", HalfOfDay.Pm))
        assertEquals(LocalTime(3, 10), parseTime("3:10", HalfOfDay.Am))
        assertEquals(LocalTime(12, 0), parseTime("12:00", HalfOfDay.Pm))
        assertEquals(LocalTime(0, 0), parseTime("12:00", HalfOfDay.Am))
        assertEquals(LocalTime(15, 10), parseTime("15:10", HalfOfDay.Am))
        assertEquals(LocalTime(0, 10), parseTime("0:10", HalfOfDay.Pm))
    }

    @Test
    fun `Given another day is shown When a time is typed Then it stays on that day`() {
        val shown = at("2026-12-30T23:30")
        assertEquals(at("2026-12-30T00:15"), momentAt(LocalTime(0, 15), shown, kualaLumpur))
        assertEquals(at("2026-12-30T15:10"), momentAt(LocalTime(15, 10), shown, kualaLumpur))
    }

    @Test
    fun `Given a typed time When going there Then it is on the day being shown`() {
        val shown = at("2026-12-30T01:00")
        assertEquals(at("2026-12-30T15:10"), typedMoment("1510", null, shown, kualaLumpur))
        assertEquals(at("2026-12-30T15:10"), typedMoment("3.10", HalfOfDay.Pm, shown, kualaLumpur))
        assertEquals(null, typedMoment("24:00", null, shown, kualaLumpur))
    }

    @Test
    fun `Given either half of the day When switching Then it stays on the same day`() {
        assertEquals(at("2026-12-29T01:05"), otherHalf(now, kualaLumpur))
        assertEquals(now, otherHalf(at("2026-12-29T01:05"), kualaLumpur))
        assertEquals(at("2026-12-29T12:00"), otherHalf(at("2026-12-29T00:00"), kualaLumpur))
    }

    @Test
    fun `Given a date When written short Then it has its weekday and month`() =
        assertEquals("Wed 30 Dec", LocalDate(2026, 12, 30).shortText())
}
