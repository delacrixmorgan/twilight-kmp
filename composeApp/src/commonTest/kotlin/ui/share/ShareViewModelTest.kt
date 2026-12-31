@file:OptIn(ExperimentalCoroutinesApi::class)

package ui.share

import data.daylight.WhoCounts
import data.daylight.at
import data.daylight.hours
import data.daylight.kualaLumpur
import data.daylight.now
import data.daylight.person
import data.kairos.KairosRepository
import data.preferences.DeviceClock
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import fakes.FakeLocations
import fakes.FakePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val mum = person("Mum", "Australia/Melbourne", hours("6:30", "23:30"))
private val aya = person("Aya", "Asia/Tokyo", hours("7:30", "0:00"))
private val priya = person("Priya", "Asia/Kolkata", hours("6:30", "23:00"))
private val lars = person("Lars", "Europe/Amsterdam", hours("7:30", "23:00"))
private val theo = person("Theo", "America/New_York", hours("6:30", "23:30"))

class ShareViewModelTest {

    private var preferences = FakePreferences()
    private var locations = FakeLocations(lars, theo, priya, aya, mum)
    private lateinit var viewModel: ShareViewModel
    private val state get() = viewModel.uiState.value
    private val card get() = assertNotNull(state.card)
    private val labels get() = card.people.map { it.label }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    /** The screen is open, and it's 13:05 in Kuala Lumpur to begin with. */
    private fun shareTest(moment: Instant? = null, block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        viewModel = ShareViewModel(
            moment = moment,
            preferences = preferences,
            repository = locations,
            kairosRepository = KairosRepository(),
            deviceClock = DeviceClock { true },
            clock = object : Clock {
                override fun now() = now + currentTime.milliseconds
            },
            deviceZone = { kualaLumpur },
        )
        assertNull(state.card)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        block()
    }

    private fun TestScope.onAction(action: ShareAction) {
        viewModel.onAction(action)
        runCurrent()
    }

    @Test
    fun `Given two people chosen When sharing Then nobody else is anywhere on it`() {
        shareTest(at("2026-12-29T20:30")) {
            preferences.saveWhoCounts(WhoCounts.Only(setOf(lars.id, theo.id)))
            runCurrent()
            assertEquals("You, Lars and Theo", state.whoCounts)
            assertEquals(listOf("Lars, Amsterdam", "Theo, New York"), labels)
            // All there is to the picture, the text and the file's name.
            val everything = "$card ${card.toText()} ${card.fileName}"
            listOf(mum, aya, priya).forEach {
                assertFalse(it.name in everything, "${it.name} wasn't chosen")
                assertFalse(it.regionName in everything, "${it.name}'s city shouldn't be there either")
            }
            listOf(mum, aya, priya, lars, theo).forEach { assertFalse(it.name in card.fileName) }
        }
    }

    @Test
    fun `Given everyone counts When sharing Then they are in the order Today has them in`() =
        shareTest(at("2026-12-29T20:45")) {
            assertEquals("Everyone", state.whoCounts)
            assertEquals(listOf("Aya", "Priya", "Lars", "Theo", "Mum"), labels.map { it.substringBefore(",") })
            assertNull(card.summary, "Mum is asleep")
        }

    @Test
    fun `Given another time When minutes go by Then the card stays`() = shareTest(at("2026-12-29T20:30")) {
        advanceTimeBy(5.minutes)
        assertEquals("20:30", card.time.digits)
        assertEquals("Kuala Lumpur", card.city)
    }

    @Test
    fun `Given the present When minutes go by Then the card goes along`() = shareTest {
        assertEquals("13:05", card.time.digits)
        advanceTimeBy(1.minutes + 1.milliseconds)
        assertEquals("13:06", card.time.digits)
    }

    @Test
    fun `Given the 12-hour clock When sharing Then the card and the text follow it`() {
        preferences = FakePreferences(DateFormatPreference.Twelve)
        locations = FakeLocations(lars)
        shareTest(at("2026-12-29T20:30")) {
            assertEquals("8:30 pm", card.time.toString())
            assertEquals("1:30 pm", card.people.single().time.toString())
            assertTrue("Lars, Amsterdam: 1:30 pm" in card.toText())
        }
    }

    @Test
    fun `Given people go by their city When sharing Then the card still says whose time it is`() {
        preferences = FakePreferences(locationFormat = LocationFormatPreference.Place)
        locations = FakeLocations(lars)
        shareTest {
            assertEquals("You and Amsterdam", state.whoCounts)
            assertEquals(listOf("Lars, Amsterdam"), labels)
        }
    }

    @Test
    fun `Given one person When sharing Then there is nobody to choose from`() {
        locations = FakeLocations(mum)
        shareTest {
            assertEquals("You and Mum", state.whoCounts)
            assertFalse(state.canChooseWho)
        }
    }

    @Test
    fun `Given a link opened with nobody added When sharing Then the card has only you`() {
        locations = FakeLocations()
        shareTest {
            assertNull(state.whoCounts)
            assertTrue(card.people.isEmpty())
        }
    }

    @Test
    fun `Given boxes are ticked When it changes Then the card and what is saved follow at once`() = shareTest {
        assertTrue(state.canChooseWho)
        onAction(ShareAction.OnWhoOpened)
        onAction(ShareAction.OnEveryoneTicked)
        assertEquals("Only you", state.whoCounts)
        assertTrue(card.people.isEmpty())

        onAction(ShareAction.OnPersonTicked(aya.id))
        assertEquals(listOf("Aya, Tokyo"), labels)
        assertEquals(WhoCounts.Only(setOf(aya.id)), preferences.getWhoCounts().first())
        onAction(ShareAction.OnWhoClosed)
        assertEquals(listOf("Aya, Tokyo"), labels)
    }

    @Test
    fun `Given nobody is ticked When it closes Then the choice from before is back`() = shareTest {
        preferences.saveWhoCounts(WhoCounts.Only(setOf(aya.id)))
        runCurrent()
        onAction(ShareAction.OnWhoOpened)
        onAction(ShareAction.OnPersonTicked(aya.id))
        assertTrue(state.whoItsFor.isNobody)
        onAction(ShareAction.OnWhoClosed)
        assertEquals(listOf("Aya, Tokyo"), labels)
    }
}
