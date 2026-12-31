package data.daylight

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

private val mum = person("Mum", "Australia/Melbourne", hours("6:30", "23:30"))
private val aya = person("Aya", "Asia/Tokyo")
private val priya = person("Priya", "Asia/Kolkata")
private val lars = person("Lars", "Europe/Amsterdam", hours("7:30", "23:00"))
private val theo = person("Theo", "America/New_York", hours("6:30", "23:30"))
private val everyone = listOf(lars, theo, mum, aya, priya)

class WidgetTest {

    private fun namesOn(room: Int, vararg chosen: String, time: String = "2026-12-29T13:05") =
        peopleOnWidget(everyone, chosen.toSet(), room, at(time)).map { it.name }

    @Test
    fun `Given nobody picked When shown Then it is the usual order and as many as fit`() {
        assertEquals(listOf("Mum", "Aya", "Priya", "Lars", "Theo"), namesOn(room = 5))
        assertEquals(listOf("Mum", "Aya"), namesOn(room = 2))
        assertEquals(listOf("Mum"), namesOn(room = 1))
    }

    @Test
    fun `Given people picked When shown Then it is only them and awake first`() {
        assertEquals(listOf("Priya", "Lars"), namesOn(room = 2, "Lars", "Priya"))
        assertEquals(listOf("Theo"), namesOn(room = 1, "Theo"))
    }

    @Test
    fun `Given someone picked who was removed When shown Then the others stay`() {
        assertEquals(listOf("Theo"), namesOn(room = 2, "Theo", "Gone"))
        assertEquals(listOf("Mum", "Aya"), namesOn(room = 2, "Gone"))
    }

    @Test
    fun `Given someone's hours When shown Then it says until when in their own time`() {
        assertEquals("Awake until 23:30", awakeUntilText(mum.schedule, now, is24Hour = true))
        assertEquals("Awake until 11:30\u00A0pm", awakeUntilText(mum.schedule, now, is24Hour = false))
        assertEquals("Awake until 11:30\u00A0PM", awakeUntilText(mum.schedule, now, is24Hour = false) { it.label.uppercase() })
        assertEquals("Asleep until 6:30", awakeUntilText(theo.schedule, now, is24Hour = true))
        val nightOwl = Schedule(kualaLumpur, hours("10:00", "2:00"))
        assertEquals("Awake until 2:00", awakeUntilText(nightOwl, now, is24Hour = true))
        assertEquals("Always awake", awakeUntilText(Schedule(kualaLumpur, hours("7:00", "7:00")), now, is24Hour = true))
    }

    @Test
    fun `Given the moment someone falls asleep When shown Then it is already the next one`() {
        assertEquals("Awake until 23:00", awakeUntilText(you, at("2026-12-29T22:59"), is24Hour = true))
        assertEquals("Asleep until 7:00", awakeUntilText(you, at("2026-12-29T23:00"), is24Hour = true))
        assertEquals("Awake until 23:00", awakeUntilText(you, at("2026-12-30T07:00"), is24Hour = true))
    }

    private fun refreshAfter(time: String, vararg people: data.location.model.Location, zone: TimeZone = kualaLumpur) =
        nextWidgetRefresh(at(time, zone), zone, people.toList())

    @Test
    fun `Given a night with nobody changing When asked for the next refresh Then it waits for the light`() {
        assertEquals(at("2026-12-30T05:30"), refreshAfter("2026-12-29T23:10"))
    }

    @Test
    fun `Given someone who falls asleep in the night When asked for the next refresh Then it is at that minute`() {
        // 23:30 in Melbourne is 20:30 in Kuala Lumpur, and 7:30 in Amsterdam is 14:30.
        assertEquals(at("2026-12-29T20:30"), refreshAfter("2026-12-29T20:29", mum))
        assertEquals(at("2026-12-30T02:00"), refreshAfter("2026-12-29T23:40", person("Ola", "Asia/Kuala_Lumpur", hours("10:00", "2:00"))))
    }

    @Test
    fun `Given coral turning navy When asked for the next refresh Then it is when that is over`() {
        assertEquals(at("2026-12-29T21:00"), refreshAfter("2026-12-29T20:45"))
        assertEquals(at("2026-12-29T21:00"), refreshAfter("2026-12-29T20:52"))
        assertEquals(at("2026-12-30T06:15"), refreshAfter("2026-12-30T06:05"))
    }

    @Test
    fun `Given a whole day When refreshing each time it is asked for Then it is well under once a quarter hour`() {
        val end = at("2026-12-30T13:05")
        val refreshes = generateSequence(now) { nextWidgetRefresh(it, kualaLumpur, everyone) }.takeWhile { it < end }.count() - 1
        assertEquals(true, refreshes in 20..60, "$refreshes refreshes a day")
    }

    @Test
    fun `Given clocks that change in the night When asked for the next refresh Then it follows the real morning`() {
        // Clocks go forward at 2:00 on 28 March 2027 in Amsterdam.
        assertEquals(at("2027-03-28T05:30", amsterdam), refreshAfter("2027-03-27T23:10", zone = amsterdam))
    }
}
