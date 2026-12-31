@file:OptIn(ExperimentalCoroutinesApi::class)

package ui.dashboard.today

import data.daylight.AppPresence
import data.daylight.HalfOfDay
import data.daylight.SharedFromNow
import data.daylight.SharedLine
import data.daylight.TimeText
import data.daylight.WhoCounts
import data.daylight.at
import data.daylight.hours
import data.daylight.kualaLumpur
import data.daylight.now
import data.daylight.person
import data.kairos.KairosRepository
import data.location.RemovedPerson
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private val mum = person("Mum", "Australia/Melbourne", hours("6:30", "23:30"))
private val aya = person("Aya", "Asia/Tokyo", hours("7:30", "0:00"))
private val priya = person("Priya", "Asia/Kolkata", hours("6:30", "23:00"))
private val lars = person("Lars", "Europe/Amsterdam", hours("7:30", "23:00"))
private val theo = person("Theo", "America/New_York", hours("6:30", "23:30"))

class TodayViewModelTest {

    private var preferences = FakePreferences()
    private var locations = FakeLocations(theo, lars, priya, aya, mum)
    private val removedPerson = RemovedPerson()
    private lateinit var presence: AppPresence
    private lateinit var viewModel: TodayViewModel
    private val state get() = viewModel.uiState.value

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    /** The screen is open, and it's 13:05 in Kuala Lumpur to begin with. */
    private fun todayTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val clock = object : Clock {
            override fun now() = now + currentTime.milliseconds
        }
        presence = AppPresence(clock)
        viewModel = TodayViewModel(
            preferences = preferences,
            repository = locations,
            kairosRepository = KairosRepository(),
            removedPerson = removedPerson,
            deviceClock = DeviceClock { true },
            presence = presence,
            clock = clock,
            deviceZone = { kualaLumpur },
        )
        assertFalse(state.isLoaded)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        block()
    }

    private fun move(time: String) = viewModel.onAction(TodayAction.OnTimeMoved(at(time)))
    private fun settle(time: String) = viewModel.onAction(TodayAction.OnTimeSettled(at(time)))
    private val names get() = state.people.map { it.name + it.words }

    @Test
    fun `Given sample people When it opens Then everything is about now`() = todayTest {
        assertTrue(state.isLoaded)
        assertEquals("You, Kuala Lumpur", state.yourLabel)
        assertEquals(TimeText("13:05", null), state.yourTime)
        assertEquals("Now", state.distance)
        assertEquals(listOf("Mum", "Aya", "Priya", "Lars, asleep", "Theo, asleep"), names)
        assertEquals(listOf("16:05", "14:05", "10:35", "6:05", "0:05"), state.people.map { it.time.digits })
        assertTrue(state.people.all { it.offset == null })
        assertEquals("Everyone", state.whoCounts)
        assertEquals("Awake 19:30\u201320:30", state.sharedLine?.text)
        assertFalse(state.isAwayFromNow)
    }

    @Test
    fun `Given nobody added When it opens Then there is nothing about shared hours`() {
        locations = FakeLocations()
        todayTest {
            assertTrue(state.isLoaded)
            assertTrue(state.people.isEmpty())
            assertNull(state.whoCounts)
            assertNull(state.sharedLine)
            assertTrue(state.shared.isEmpty())
            assertFalse(state.showsHint)
        }
    }

    @Test
    fun `Given the 12-hour clock and offsets When shown Then they are in every place`() {
        preferences = FakePreferences(DateFormatPreference.Twelve, LocationFormatPreference.PersonWithGMT)
        todayTest {
            assertEquals("You, Kuala Lumpur, GMT+8", state.yourLabel)
            assertEquals(TimeText("1:05", HalfOfDay.Pm), state.yourTime)
            assertEquals(TimeText("10:35", HalfOfDay.Am), state.people[2].time)
            assertEquals("GMT+5:30", state.people[2].offset)
            assertEquals("Awake 7:30\u20138:30 pm", state.sharedLine?.text)
        }
    }

    @Test
    fun `Given places are shown When listing people Then their cities take the place of names`() {
        preferences = FakePreferences(locationFormat = LocationFormatPreference.Place)
        todayTest { assertEquals(listOf("Melbourne", "Tokyo", "Kolkata", "Amsterdam, asleep", "New York, asleep"), names) }
    }

    @Test
    fun `Given a minute goes by When at now Then the times go along`() = todayTest {
        advanceTimeBy(1.minutes + 1.milliseconds)
        assertEquals("13:06", state.yourTime.digits)
        assertEquals("Now", state.distance)
        assertTrue(state.isFollowingNow)
    }

    @Test
    fun `Given a time you moved to When minutes go by Then it stays and the distance shrinks`() = todayTest {
        move("2026-12-29T15:10")
        settle("2026-12-29T15:10")
        assertEquals("+2 h 5 min", state.distance)
        advanceTimeBy(5.minutes + 1.milliseconds)
        assertEquals("15:10", state.yourTime.digits)
        assertEquals("+2 h", state.distance)
    }

    @Test
    fun `Given another day When shown Then its date takes the place of your city`() = todayTest {
        move("2026-12-30T00:00")
        assertEquals("You, Wed 30 Dec", state.yourLabel)
        assertEquals("Priya, Tue", names[2])
    }

    @Test
    fun `Given the ruler is moving When people fall asleep Then the order only changes once it stops`() = todayTest {
        move("2026-12-29T18:00")
        move("2026-12-29T20:45")
        assertEquals(listOf("Mum, asleep", "Aya", "Priya", "Lars", "Theo"), names)
        settle("2026-12-29T20:45")
        assertEquals(listOf("Aya", "Priya", "Lars", "Theo", "Mum, asleep"), names)

        move("2026-12-29T18:00")
        assertEquals("Mum", state.people.last().name, "Still in the last order")
        settle("2026-12-29T18:00")
        assertEquals("Mum", state.people.first().name)
    }

    @Test
    fun `Given another time When going back to now Then it follows the clock again`() = todayTest {
        move("2026-12-29T18:00")
        settle("2026-12-29T18:00")
        assertTrue(state.isAwayFromNow)
        move("2026-12-29T13:05")
        settle("2026-12-29T13:05")
        assertTrue(state.isFollowingNow)
        advanceTimeBy(1.minutes + 1.milliseconds)
        assertEquals("13:06", state.yourTime.digits)
    }

    @Test
    fun `Given another time When away for 5 minutes Then it opens at now`() = todayTest {
        move("2026-12-29T18:00")
        settle("2026-12-29T18:00")
        presence.onHidden()
        advanceTimeBy(5.minutes)
        presence.onShown()
        runCurrent()
        assertTrue(state.isFollowingNow)
        assertEquals("13:10", state.yourTime.digits)
    }

    @Test
    fun `Given another time When away for 4 minutes Then it is still there`() = todayTest {
        move("2026-12-29T18:00")
        settle("2026-12-29T18:00")
        presence.onHidden()
        advanceTimeBy(4.minutes)
        presence.onShown()
        runCurrent()
        assertEquals("18:00", state.yourTime.digits)
    }

    @Test
    fun `Given past tonight's stretch When shown Then the bottom line still offers it`() = todayTest {
        move("2026-12-30T10:00")
        settle("2026-12-30T10:00")
        assertEquals("Awake 19:30\u201320:30", state.sharedLine?.text)
        assertEquals(SharedLine.Tap.GoTo(at("2026-12-29T20:00")), state.sharedLine?.tap)
    }

    @Test
    fun `Given the first person When time moves Then the hint goes for good`() {
        locations = FakeLocations(mum)
        todayTest {
            assertTrue(state.showsHint)
            move("2026-12-29T13:06")
            assertFalse(state.showsHint)
            settle("2026-12-29T13:05")
            assertFalse(state.showsHint)
            assertTrue(preferences.hintUsed.value)
        }
    }

    @Test
    fun `Given nobody added When time moves Then the hint is still to come`() {
        locations = FakeLocations()
        todayTest {
            move("2026-12-29T15:00")
            settle("2026-12-29T13:05")
            assertFalse(preferences.hintUsed.value)
            locations.addLocation(mum)
            runCurrent()
            assertTrue(state.showsHint)
        }
    }

    /** What the person screen does. */
    private suspend fun TestScope.removeMum() {
        locations.deleteLocation(mum.id)
        removedPerson.keep(mum)
        runCurrent()
    }

    @Test
    fun `Given someone removed When undone Then they are back where they were`() = todayTest {
        preferences.saveWhoCounts(WhoCounts.Only(setOf(mum.id, aya.id)))
        removeMum()
        assertEquals("Mum", state.removedName)
        assertEquals(listOf("Aya", "Priya", "Lars", "Theo"), state.people.map { it.name })

        viewModel.onAction(TodayAction.OnUndoClicked)
        viewModel.onAction(TodayAction.OnUndoClicked)
        runCurrent()
        assertNull(state.removedName)
        assertEquals(listOf("Mum", "Aya", "Priya", "Lars", "Theo"), state.people.map { it.name })
        assertEquals(mum, locations.people.value.last())
        assertEquals("You, Aya and Mum", state.whoCounts)
    }

    @Test
    fun `Given someone without a name removed When shown Then they go by their city`() = todayTest {
        removedPerson.keep(mum.copy(name = ""))
        runCurrent()
        assertEquals("Melbourne", state.removedName)
    }

    @Test
    fun `Given someone removed When only time passes Then it can still be undone`() = todayTest {
        removeMum()
        advanceTimeBy(30.minutes)
        assertEquals("Mum", state.removedName)
    }

    @Test
    fun `Given someone removed When time is moved Then it is too late to undo`() = todayTest {
        removeMum()
        move("2026-12-29T13:06")
        assertNull(state.removedName)
        viewModel.onAction(TodayAction.OnUndoClicked)
        runCurrent()
        assertFalse(mum in locations.people.value)
    }

    @Test
    fun `Given someone removed When another screen opens Then it is too late to undo`() = todayTest {
        removeMum()
        viewModel.onAction(TodayAction.OnOtherScreenOpened)
        runCurrent()
        assertNull(state.removedName)
    }

    @Test
    fun `Given someone removed When away for 5 minutes Then it is too late to undo`() = todayTest {
        removeMum()
        presence.onHidden()
        advanceTimeBy(5.minutes)
        presence.onShown()
        runCurrent()
        assertNull(state.removedName)
    }

    @Test
    fun `Given the only person removed When shown Then it can still be undone`() {
        locations = FakeLocations(mum)
        todayTest {
            removeMum()
            assertTrue(state.people.isEmpty())
            assertEquals("Mum", state.removedName)
        }
    }

    private val ticked get() = state.whoItsFor.people.filter { it.isChosen }.map { it.label }
    private suspend fun savedChoice() = preferences.getWhoCounts().first()

    private fun TestScope.onAction(action: TodayAction) {
        viewModel.onAction(action)
        runCurrent()
    }

    @Test
    fun `Given everyone counts When choosing Then all are ticked with the furthest ahead first`() = todayTest {
        onAction(TodayAction.OnWhoOpened)
        val people = state.whoItsFor.people
        assertEquals(listOf("Mum", "Aya", "Priya", "Lars", "Theo"), people.map { it.label })
        assertEquals(listOf("Melbourne", "Tokyo", "Kolkata", "Amsterdam", "New York"), people.map { it.beside })
        assertTrue(state.whoItsFor.isEveryone)
        assertEquals(SharedFromNow("All awake", "19:30\u201320:30"), state.whoItsFor.shared)
    }

    @Test
    fun `Given places are shown When choosing Then the name goes beside the city`() {
        preferences = FakePreferences(locationFormat = LocationFormatPreference.Place)
        locations = FakeLocations(mum, aya.copy(name = ""))
        todayTest {
            assertEquals(listOf("Melbourne", "Tokyo"), state.whoItsFor.people.map { it.label })
            assertEquals(listOf("Mum", null), state.whoItsFor.people.map { it.beside })
        }
    }

    @Test
    fun `Given boxes are ticked When it changes Then Today and what is saved follow at once`() = todayTest {
        onAction(TodayAction.OnWhoOpened)
        onAction(TodayAction.OnEveryoneTicked)
        onAction(TodayAction.OnPersonTicked(lars.id))
        onAction(TodayAction.OnPersonTicked(theo.id))
        assertEquals(listOf("Lars", "Theo"), ticked)
        assertEquals(SharedFromNow("All awake", "19:30\u201323:00"), state.whoItsFor.shared)
        assertEquals("You, Theo and Lars", state.whoCounts)
        assertEquals("Awake 19:30\u201323:00", state.sharedLine?.text)
        assertEquals(5, state.people.size, "The rest are still on Today")
        assertEquals(WhoCounts.Only(setOf(lars.id, theo.id)), savedChoice())

        onAction(TodayAction.OnWhoClosed)
        assertEquals("You, Theo and Lars", state.whoCounts)
    }

    @Test
    fun `Given all but one are ticked When the last one is Then everyone counts again`() = todayTest {
        onAction(TodayAction.OnWhoOpened)
        onAction(TodayAction.OnPersonTicked(mum.id))
        assertFalse(state.whoItsFor.isEveryone)
        assertEquals("You and 4 others", state.whoCounts)
        onAction(TodayAction.OnPersonTicked(mum.id))
        assertTrue(state.whoItsFor.isEveryone)
        assertEquals(WhoCounts.Everyone, savedChoice())
    }

    @Test
    fun `Given nobody is ticked When it closes Then the choice from before is back`() = todayTest {
        preferences.saveWhoCounts(WhoCounts.Only(setOf(mum.id, aya.id)))
        runCurrent()
        onAction(TodayAction.OnWhoOpened)
        onAction(TodayAction.OnPersonTicked(mum.id))
        assertEquals(WhoCounts.Only(setOf(aya.id)), savedChoice())
        onAction(TodayAction.OnPersonTicked(aya.id))
        assertTrue(state.whoItsFor.isNobody)
        assertEquals("Choose at least one person", state.whoItsFor.shared.words)
        assertTrue(state.shared.isEmpty())
        assertNull(state.sharedLine)
        // The app may be closed from here too.
        assertEquals(WhoCounts.Only(setOf(mum.id, aya.id)), savedChoice())

        onAction(TodayAction.OnWhoClosed)
        assertEquals(listOf("Mum", "Aya"), ticked)
        assertEquals("You, Aya and Mum", state.whoCounts)
    }

    @Test
    fun `Given time was moved When choosing Then the sheet still counts from now`() = todayTest {
        move("2026-12-31T10:00")
        settle("2026-12-31T10:00")
        assertEquals(SharedFromNow("All awake", "19:30\u201320:30"), state.whoItsFor.shared)
    }

    @Test
    fun `Given someone removed When choosing who counts Then it is too late to undo`() = todayTest {
        removeMum()
        onAction(TodayAction.OnWhoOpened)
        assertNull(state.removedName)
        assertEquals(listOf("Aya", "Priya", "Lars", "Theo"), ticked)
    }

    @Test
    fun `Given someone asleep on another day When a screen reader says it Then it is one clean phrase`() {
        val time = TimeText("5:02", HalfOfDay.Am)
        assertEquals("Priya, asleep, Thu, 5:02 am", PersonRow("c", "Priya", ", asleep, Thu", true, time, null).spoken)
        assertEquals("Mum, 5:02 am, GMT+11", PersonRow("a", "Mum", "", false, time, "GMT+11").spoken)
    }
}
