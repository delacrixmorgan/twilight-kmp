@file:OptIn(ExperimentalCoroutinesApi::class)

package ui.dashboard.settings

import data.daylight.AwakeHours
import data.daylight.hours
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import fakes.FakePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsViewModelTest {

    private var preferences: PreferencesRepository = FakePreferences()
    private var deviceIs24Hour = true
    private lateinit var viewModel: SettingsViewModel
    private val state get() = viewModel.uiState.value

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun settingsTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        viewModel = SettingsViewModel(preferences, DeviceClock { deviceIs24Hour })
        assertFalse(state.isLoaded)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        block()
    }

    @Test
    fun `Given nothing chosen yet When it opens Then every setting has its default`() = settingsTest {
        assertTrue(state.isLoaded)
        assertEquals(AwakeHours.Default, state.awakeHours)
        assertEquals(DateFormatPreference.System, state.clock)
        assertTrue(state.locationFormat.showsNames)
        assertFalse(state.locationFormat.showsOffset)
        assertEquals(ThemePreference.System, state.theme)
    }

    @Test
    fun `Given each choice When made Then it shows and is saved`() = settingsTest {
        viewModel.onAction(SettingsAction.OnHoursChanged(hours("6:00", "22:30")))
        viewModel.onAction(SettingsAction.OnClockChosen(DateFormatPreference.Twelve))
        viewModel.onAction(SettingsAction.OnThemeChosen(ThemePreference.Dark))
        runCurrent()

        assertEquals(hours("6:00", "22:30"), state.awakeHours)
        assertEquals(DateFormatPreference.Twelve, state.clock)
        assertEquals(ThemePreference.Dark, state.theme)
        assertEquals(hours("6:00", "22:30"), preferences.getAwakeHours().first())
        assertEquals(DateFormatPreference.Twelve, preferences.getDateFormat().first())
        assertEquals(ThemePreference.Dark, preferences.getTheme().first())
    }

    @Test
    fun `Given the clock follows the phone When another is chosen Then the awake hours change with it`() {
        deviceIs24Hour = false
        settingsTest {
            assertFalse(state.is24Hour)
            viewModel.onAction(SettingsAction.OnClockChosen(DateFormatPreference.TwentyFour))
            runCurrent()
            assertTrue(state.is24Hour)
        }
    }

    @Test
    fun `Given names and offsets share one saved value When one changes Then the other stays`() = settingsTest {
        suspend fun saved() = preferences.getLocationFormat().first()

        viewModel.onAction(SettingsAction.OnShowOffsetChanged(true))
        runCurrent()
        assertEquals(LocationFormatPreference.PersonWithGMT, saved())
        viewModel.onAction(SettingsAction.OnShowNamesChosen(false))
        runCurrent()
        assertEquals(LocationFormatPreference.PlaceWithGMT, saved())
        viewModel.onAction(SettingsAction.OnShowOffsetChanged(false))
        runCurrent()
        assertEquals(LocationFormatPreference.Place, saved())
        viewModel.onAction(SettingsAction.OnShowNamesChosen(true))
        runCurrent()
        assertEquals(LocationFormatPreference.Person, saved())
    }

    @Test
    fun `Given saving takes a while When the bar is dragged Then it keeps up`() {
        val slow = object : PreferencesRepository by FakePreferences() {
            override suspend fun saveAwakeHours(value: AwakeHours) = delay(1_000)
        }
        preferences = slow
        settingsTest {
            viewModel.onAction(SettingsAction.OnHoursChanged(hours("6:15", "23:00")))
            runCurrent()
            assertEquals(hours("6:15", "23:00"), state.awakeHours)
        }
    }
}
