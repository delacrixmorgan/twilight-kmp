package data.daylight

import data.location.model.Location
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val lars = person("Lars", "Europe/Amsterdam", hours("7:30", "23:00"))
private val theo = person("Theo", "America/New_York", hours("6:30", "23:30"))
private val mum = person("Mum", "Australia/Melbourne", hours("6:30", "23:30"))

class ShareCardTest {

    private fun card(time: String, vararg people: Location, is24Hour: Boolean = true) =
        shareCard(at(time), you, "Kuala Lumpur", people.toList(), is24Hour)

    @Test
    fun `Given the design's sample When copied Then it reads as plain lines`() {
        val card = card("2026-12-29T20:30", theo, lars)
        assertEquals(
            """
            Tuesday 29 December, 20:30 in Kuala Lumpur
            Lars, Amsterdam: 13:30
            Theo, New York: 7:30
            Everyone’s awake
            """.trimIndent(),
            card.toText(),
        )
        assertEquals(20 * 60 + 30, card.minuteOfDay)
    }

    @Test
    fun `Given the 12-hour clock When copied Then every time follows it`() {
        assertEquals(
            """
            Tuesday 29 December, 8:30 pm in Kuala Lumpur
            Lars, Amsterdam: 1:30 pm
            Theo, New York: 7:30 am
            Everyone’s awake
            """.trimIndent(),
            card("2026-12-29T20:30", lars, theo, is24Hour = false).toText(),
        )
    }

    @Test
    fun `Given another date for someone When shown Then their weekday goes before the time`() {
        val card = card("2026-12-30T12:30", lars, theo)
        assertEquals(listOf(null, "Tue"), card.people.map { it.weekday })
        assertEquals("Theo, New York: Tue 23:30", card.toText().lines().last())
    }

    @Test
    fun `Given the clocks went forward When copied Then the times are for that day`() {
        assertEquals("Lars, Amsterdam: 13:30", card("2027-03-27T20:30", lars).toText().lines()[1])
        assertEquals("Lars, Amsterdam: 14:30", card("2027-03-28T20:30", lars).toText().lines()[1])
    }

    @Test
    fun `Given the clocks went back When copied Then the times are for that day`() {
        assertEquals("Theo, New York: 8:30", card("2027-11-06T20:30", theo).toText().lines()[1])
        assertEquals("Theo, New York: 7:30", card("2027-11-07T20:30", theo).toText().lines()[1])
    }

    @Test
    fun `Given someone asleep When shown Then it does not say everyone is awake`() {
        assertTrue(card("2026-12-29T20:30", lars, theo).isEveryoneAwake)
        assertFalse(card("2026-12-29T20:30", lars, theo, mum).isEveryoneAwake)
        assertNull(card("2026-12-29T13:05", lars).summary)
    }

    @Test
    fun `Given only you are asleep When shown Then it does not say everyone is awake`() {
        assertFalse(card("2026-12-29T23:30", lars).isEveryoneAwake)
    }

    @Test
    fun `Given nobody but you When shown Then it says nothing about everyone`() {
        assertEquals("Tuesday 29 December, 13:05 in Kuala Lumpur", card("2026-12-29T13:05").toText())
    }

    @Test
    fun `Given no name or a name that is the city When shown Then the city is there once`() {
        val people = card("2026-12-29T13:05", lars.copy(name = " "), theo.copy(name = "New York")).people
        assertEquals(listOf("Amsterdam", "New York"), people.map { it.label })
    }

    @Test
    fun `Given any people When the picture gets a file name Then nobody is in it`() {
        assertEquals("twilight-2026-12-29-0705.png", card("2026-12-29T07:05", lars, theo).fileName)
        assertEquals("twilight-2026-12-29-2030.png", card("2026-12-29T20:30", mum, is24Hour = false).fileName)
    }
}
