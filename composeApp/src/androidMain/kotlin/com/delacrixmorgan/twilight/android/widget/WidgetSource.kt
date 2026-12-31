package com.delacrixmorgan.twilight.android.widget

import data.location.LocationRepository
import data.location.model.Location
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/** What the app has saved that widgets show. */
data class WidgetSettings(
    val people: List<Location>,
    val clock: DateFormatPreference,
    val locationFormat: LocationFormatPreference,
    val theme: ThemePreference,
)

/** What widgets are made from. */
data class WidgetInput(val now: Instant, val yourZone: TimeZone, val is24Hour: Boolean, val settings: WidgetSettings)

class WidgetSource(
    locations: LocationRepository,
    preferences: PreferencesRepository,
    private val deviceClock: DeviceClock,
    clock: Clock = Clock.System,
    deviceZone: () -> TimeZone = TimeZone::currentSystemDefault,
) {
    private val lookedAgain = MutableStateFlow(0)

    val settings: Flow<WidgetSettings> = combine(
        locations.getLocations(),
        preferences.getDateFormat(),
        preferences.getLocationFormat(),
        preferences.getTheme(),
        ::WidgetSettings,
    ).distinctUntilChanged()

    /** Changes with the [settings], and with [lookAgain]. */
    val input: Flow<WidgetInput> = combine(settings, lookedAgain) { settings, _ ->
        WidgetInput(
            now = clock.now(),
            yourZone = deviceZone(),
            is24Hour = settings.clock.is24Hour(deviceClock.is24Hour.value),
            settings = settings,
        )
    }

    /** A widget that was drawn less than a minute ago is still waiting for changes, and wouldn't look at the time by itself. */
    fun lookAgain() {
        deviceClock.refresh()
        lookedAgain.update { it + 1 }
    }
}
