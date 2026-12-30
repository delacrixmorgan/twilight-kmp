package data.daylight

import data.daylight.SharedLine.Tap.BackToNow
import data.daylight.SharedLine.Tap.GoTo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class BottomLinesTest {

    private val lars = person("Lars", "Europe/Amsterdam")
    private val mum = person("Mum", "Australia/Melbourne")
    private val theo = person("Theo", "Europe/London")
    private val priya = person("Priya", "Asia/Kolkata")
    private val people = listOf(mum, lars, theo, priya)

    private fun line(
        choice: WhoCounts = WhoCounts.Everyone,
        shown: Instant? = null,
        now: Instant = data.daylight.now,
        among: List<data.location.model.Location> = people,
        yours: AwakeHours = AwakeHours.Default,
        is24Hour: Boolean = true,
    ): SharedLine? {
        val counted = choice.filter(among)
        val shared = sharedAwake(listOf(you.copy(awakeHours = yours)) + counted.map { it.schedule }, now)
        return sharedLine(shared, counted.size, shown ?: now, now, kualaLumpur, is24Hour)
    }

    @Test
    fun `Given the next is today When not moved Then it offers it`() {
        // Theo wakes at 15:00 your time and Mum sleeps at 20:00.
        assertEquals(SharedLine("Awake 15:00–20:00", GoTo(at("2026-12-29T16:00"))), line())
        assertEquals(SharedLine("Awake 3:00–8:00 pm", GoTo(at("2026-12-29T16:00"))), line(is24Hour = false))
    }

    @Test
    fun `Given the next is on another day When not moved Then it names the day`() {
        val evening = at("2026-12-29T21:00")
        assertEquals(SharedLine("Awake Wed 15:00–20:00", GoTo(at("2026-12-30T16:00"))), line(now = evening))
    }

    @Test
    fun `Given the time shown is inside a stretch When they are awake Then it is not a button`() {
        assertEquals(SharedLine("All awake until 20:00"), line(now = at("2026-12-29T15:30")))
        assertEquals(SharedLine("All awake until 20:00"), line(shown = at("2026-12-29T19:59")))
        assertEquals(SharedLine("Both awake until 11:00 pm"), line(WhoCounts.Only(setOf("Lars")), now = at("2026-12-29T15:30"), is24Hour = false))
    }

    @Test
    fun `Given they are awake now When moved away Then it goes back to now`() {
        val line = line(now = at("2026-12-29T15:30"), shown = at("2026-12-30T03:00"))
        assertEquals(SharedLine("Awake now until 20:00", BackToNow), line)
    }

    /** Tomorrow's would be the next one after the time on screen. */
    @Test
    fun `Given you scrolled past today's When looking at tonight Then today's is still offered`() {
        assertEquals(SharedLine("Awake 15:00–20:00", GoTo(at("2026-12-29T16:00"))), line(shown = at("2026-12-29T22:00")))
        assertEquals(SharedLine("Awake 15:00–20:00", GoTo(at("2026-12-29T16:00"))), line(shown = at("2026-12-31T02:00")))
    }

    @Test
    fun `Given hours that never meet When shown Then it says so`() {
        assertEquals(SharedLine("No shared hours"), line(among = listOf(person("Aya", "Asia/Tokyo", hours("0:00", "7:00")))))
    }

    @Test
    fun `Given everyone is awake around the clock When shown Then there is no until`() {
        val always = hours("0:00", "0:00")
        assertEquals(SharedLine("Both awake"), line(among = listOf(lars.copy(awakeHours = always)), yours = always))
    }

    @Test
    fun `Given nobody added When shown Then both lines are empty`() {
        assertNull(line(among = emptyList()))
        assertNull(whoCountsText(WhoCounts.Everyone, emptyList()))
    }

    @Test
    fun `Given a choice When named Then it reads naturally`() {
        assertEquals("Everyone", whoCountsText(WhoCounts.Everyone, people))
        assertEquals("You and Mum", whoCountsText(WhoCounts.Only(setOf("Mum")), people))
        assertEquals("You, Lars and Theo", whoCountsText(WhoCounts.Only(setOf("Theo", "Lars")), people))
        assertEquals("You and 3 others", whoCountsText(WhoCounts.Only(setOf("Theo", "Lars", "Mum")), people))
        assertEquals("You and Mum", whoCountsText(WhoCounts.Everyone, listOf(mum)))
        assertEquals("You and Melbourne", whoCountsText(WhoCounts.Everyone, listOf(mum.copy(name = ""))))
        assertEquals("You and Melbourne", whoCountsText(WhoCounts.Everyone, listOf(mum)) { it.regionName })
    }

    @Test
    fun `Given a chosen person is removed When others are left Then only they count`() {
        val choice = WhoCounts.Only(setOf("Mum", "Lars"))
        assertEquals(listOf(lars), choice.filter(people - mum))
        assertEquals("You and Lars", whoCountsText(choice, people - mum))
    }

    @Test
    fun `Given every chosen person is removed When shown Then it goes back to everyone`() {
        val choice = WhoCounts.Only(setOf("Mum"))
        assertEquals(WhoCounts.Everyone, choice.among(people - mum))
        assertEquals(people - mum, choice.filter(people - mum))
        assertEquals("Everyone", whoCountsText(choice, people - mum))
    }

    @Test
    fun `Given someone is added When a choice is set Then they only join everyone`() {
        val aya = person("Aya", "Asia/Tokyo")
        assertEquals(listOf(mum), WhoCounts.Only(setOf("Mum")).filter(people + aya))
        assertEquals(people + aya, WhoCounts.Everyone.filter(people + aya))
    }
}
