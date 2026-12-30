@file:OptIn(ExperimentalCoroutinesApi::class)

package ui.dashboard.today

import data.daylight.AppPresence
import data.daylight.HalfOfDay
import data.daylight.SharedLine
import data.daylight.TimeText
import data.daylight.at
import data.daylight.hours
import data.daylight.kualaLumpur
import data.daylight.now
import data.daylight.person
import data.kairos.KairosRepository
import data.locationform.model.NewLocationData
import data.preferences.DeviceClock
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import fakes.FakeLocationForm
import fakes.FakeLocations
import fakes.FakePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val form = FakeLocationForm()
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
            locationFormRepository = form,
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

    @Test
    fun `Given leftovers in the form When adding someone Then it opens empty`() = todayTest {
        form.saveName("Leftover")
        viewModel.onAction(TodayAction.OnAddClicked)
        runCurrent()
        assertTrue(state.isFormReady)
        assertEquals(NewLocationData(), form.location.value)
        viewModel.onAction(TodayAction.OnFormOpened)
        runCurrent()
        assertFalse(state.isFormReady)
    }

    @Test
    fun `Given a person When editing Then the form has their details`() = todayTest {
        viewModel.onAction(TodayAction.OnPersonClicked(mum.id))
        runCurrent()
        assertEquals(mum, state.selectedPerson)
        viewModel.onAction(TodayAction.OnEditClicked(mum))
        runCurrent()
        assertNull(state.selectedPerson)
        assertTrue(state.isFormReady)
        assertEquals(NewLocationData(mum.id, mum.name, mum.regionName, mum.zoneId), form.location.value)
    }

    @Test
    fun `Given a person When deleted Then they are gone and the dialog too`() = todayTest {
        viewModel.onAction(TodayAction.OnPersonClicked(mum.id))
        viewModel.onAction(TodayAction.OnDeleteClicked(mum))
        runCurrent()
        assertNull(state.selectedPerson)
        assertEquals(listOf("Aya", "Priya", "Lars", "Theo"), state.people.map { it.name })
    }
}
