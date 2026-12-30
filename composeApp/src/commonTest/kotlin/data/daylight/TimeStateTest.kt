package data.daylight

import data.daylight.Wakefulness.Asleep
import data.daylight.Wakefulness.Awake
import data.daylight.Wakefulness.BedSoon
import data.daylight.Wakefulness.JustUp
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeStateTest {

    private fun wakefulnessAt(time: String, hours: AwakeHours, zone: TimeZone = kualaLumpur) =
        Schedule(zone, hours).timeState(at(time, zone), yourZone = kualaLumpur).wakefulness

    @Test
    fun `Given 7 to 23 When the day passes Then each edge falls on the right side`() {
        val expected = mapOf(
            "06:59" to Asleep,
            "07:00" to JustUp,
            "07:59" to JustUp,
            "08:00" to Awake,
            "21:59" to Awake,
            "22:00" to BedSoon,
            "22:59" to BedSoon,
            "23:00" to Asleep,
            "00:00" to Asleep,
        )
        assertEquals(expected, expected.mapValues { (time) -> wakefulnessAt("2026-12-29T$time", AwakeHours.Default) })
    }

    @Test
    fun `Given hours past midnight When the night passes Then bed soon comes after midnight`() {
        val expected = mapOf(
            "09:59" to Asleep,
            "10:00" to JustUp,
            "11:00" to Awake,
            "23:59" to Awake,
            "00:59" to Awake,
            "01:00" to BedSoon,
            "01:59" to BedSoon,
            "02:00" to Asleep,
        )
        val nightOwl = hours("10:00", "2:00")
        assertEquals(expected, expected.mapValues { (time) -> wakefulnessAt("2026-12-29T$time", nightOwl) })
    }

    @Test
    fun `Given waking just before midnight When midnight passes Then they are still just up`() {
        val nightShift = hours("23:30", "15:00")
        assertEquals(JustUp, wakefulnessAt("2026-12-30T00:29", nightShift))
        assertEquals(Awake, wakefulnessAt("2026-12-30T00:30", nightShift))
    }

    @Test
    fun `Given the same time twice When any time Then they are awake`() {
        listOf("00:00", "06:59", "07:00", "12:00").forEach {
            assertEquals(Awake, wakefulnessAt("2026-12-29T$it", hours("7:00", "7:00")), it)
        }
    }

    /** Amsterdam goes from 2:00 to 3:00 on 28 March 2027, and from 3:00 to 2:00 on 31 October 2027. */
    @Test
    fun `Given a night when the clocks change When waking Then it follows their own clock`() {
        listOf("2027-03-28", "2027-10-31").forEach { day ->
            assertEquals(Asleep, wakefulnessAt("${day}T06:59", AwakeHours.Default, amsterdam), day)
            assertEquals(JustUp, wakefulnessAt("${day}T07:00", AwakeHours.Default, amsterdam), day)
        }
    }

    @Test
    fun `Given zones with half and quarter hours When converting Then the minutes are right`() {
        fun localTime(zoneId: String) =
            Schedule(TimeZone.of(zoneId), AwakeHours.Default).timeState(now, kualaLumpur).localTime
        assertEquals(LocalDateTime.parse("2026-12-29T10:35"), localTime("Asia/Kolkata"))
        assertEquals(LocalDateTime.parse("2026-12-29T10:50"), localTime("Asia/Kathmandu"))
        assertEquals(LocalDateTime.parse("2026-12-29T18:50"), localTime("Pacific/Chatham"))
    }

    @Test
    fun `Given people either side of the date line When it is Tuesday for you Then they have their own weekday`() {
        fun weekday(zoneId: String, moment: String) =
            Schedule(TimeZone.of(zoneId), AwakeHours.Default).timeState(at(moment), kualaLumpur).weekday
        // 13:05 in Kuala Lumpur is 18:05 in Apia and 18:05 the day before in Pago Pago.
        assertNull(weekday("Pacific/Apia", "2026-12-29T13:05"))
        assertEquals(DayOfWeek.MONDAY, weekday("Pacific/Pago_Pago", "2026-12-29T13:05"))
        assertEquals(DayOfWeek.WEDNESDAY, weekday("Pacific/Apia", "2026-12-29T20:00"))
    }

    /** "Today" is the day on screen, so somebody still on the present date is the one who's different. */
    @Test
    fun `Given you moved past midnight When their date is still today Then it shows today's weekday`() {
        val priya = Schedule(TimeZone.of("Asia/Kolkata"), AwakeHours.Default)
        assertNull(priya.timeState(now, kualaLumpur).weekday)
        assertEquals(DayOfWeek.TUESDAY, priya.timeState(at("2026-12-30T01:00"), kualaLumpur).weekday)
        assertNull(priya.timeState(at("2026-12-30T03:00"), kualaLumpur).weekday)
    }

    @Test
    fun `Given people awake and asleep When ordered Then awake comes first and each group is furthest ahead first`() {
        val people = listOf(
            person("Lars", "Europe/Amsterdam"), // 6:05, asleep
            person("Priya", "Asia/Kolkata"), // 10:35
            person("Ana", "America/New_York"), // 0:05, asleep
            person("Mum", "Australia/Melbourne"), // 16:05
            person("Aya", "Asia/Tokyo"), // 14:05
        )
        assertEquals(listOf("Mum", "Aya", "Priya", "Lars", "Ana"), peopleInOrder(people, now).map { it.name })
    }

    @Test
    fun `Given two people in one zone When ordered Then they keep their places`() {
        val people = listOf(person("Theo", "Europe/London"), person("Lars", "Europe/London"))
        assertEquals(people, peopleInOrder(people, now))
        assertEquals(people.reversed(), peopleInOrder(people.reversed(), now))
    }
}
