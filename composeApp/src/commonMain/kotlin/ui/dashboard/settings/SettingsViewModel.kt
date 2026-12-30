package ui.dashboard.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.daylight.AwakeHours
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import getVersionCode
import getVersionName
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val preferences: PreferencesRepository,
    deviceClock: DeviceClock,
) : ViewModel() {

    /** What the hours were changed to here. Saving takes a moment, and the bar has to keep up with a finger. */
    private val changedHours = MutableStateFlow<AwakeHours?>(null)

    private val awakeHours = combine(preferences.getAwakeHours(), changedHours) { saved, changed -> changed ?: saved }

    val uiState: StateFlow<SettingsUiState> = combine(
        awakeHours,
        preferences.getDateFormat(),
        deviceClock.is24Hour,
        preferences.getLocationFormat(),
        preferences.getTheme(),
    ) { awakeHours, clock, deviceIs24Hour, locationFormat, theme ->
        SettingsUiState(
            isLoaded = true,
            awakeHours = awakeHours,
            is24Hour = clock.is24Hour(deviceIs24Hour),
            clock = clock,
            locationFormat = locationFormat,
            theme = theme,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnHoursChanged -> {
                changedHours.value = action.hours
                // A time can still be typed when leaving, which ends this view model.
                viewModelScope.launch { withContext(NonCancellable) { preferences.saveAwakeHours(action.hours) } }
            }
            is SettingsAction.OnClockChosen -> viewModelScope.launch { preferences.saveDateFormat(action.clock) }
            is SettingsAction.OnShowNamesChosen -> saveLocationFormat { it.with(showsNames = action.showsNames) }
            is SettingsAction.OnShowOffsetChanged -> saveLocationFormat { it.with(showsOffset = action.showsOffset) }
            is SettingsAction.OnThemeChosen -> viewModelScope.launch { preferences.saveTheme(action.theme) }
        }
    }

    private fun saveLocationFormat(change: (LocationFormatPreference) -> LocationFormatPreference) {
        val changed = change(uiState.value.locationFormat)
        viewModelScope.launch { preferences.saveLocationFormat(changed) }
    }
}

data class SettingsUiState(
    /** Until then nothing shows, so that no choice jumps from the default to yours. */
    val isLoaded: Boolean = false,
    val awakeHours: AwakeHours = AwakeHours.Default,
    val is24Hour: Boolean = true,
    val clock: DateFormatPreference = DateFormatPreference.Default,
    /** One saved value, shown as two choices. */
    val locationFormat: LocationFormatPreference = LocationFormatPreference.Default,
    val theme: ThemePreference = ThemePreference.Default,
    val version: String = "Twilight ${getVersionName()} (${getVersionCode()}), by Delacrix Morgan",
)

sealed interface SettingsAction {
    data class OnHoursChanged(val hours: AwakeHours) : SettingsAction
    data class OnClockChosen(val clock: DateFormatPreference) : SettingsAction
    data class OnShowNamesChosen(val showsNames: Boolean) : SettingsAction
    data class OnShowOffsetChanged(val showsOffset: Boolean) : SettingsAction
    data class OnThemeChosen(val theme: ThemePreference) : SettingsAction
}
