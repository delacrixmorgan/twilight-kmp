@file:OptIn(ExperimentalCoroutinesApi::class)

package com.delacrixmorgan.twilight.android.widget

import data.location.model.Location
import data.preferences.DeviceClock
import data.preferences.model.DateFormatPreference
import data.preferences.model.ThemePreference
import fakes.FakeLocations
import fakes.FakePreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class WidgetSourceTest {

    private val locations = FakeLocations()
    private val preferences = FakePreferences()
    private var now = Instant.parse("2026-12-29T05:05:00Z")
    private var zone = TimeZone.of("Asia/Kuala_Lumpur")
    private var phoneIs24Hour = true
    private val source = WidgetSource(
        locations = locations,
        preferences = preferences,
        deviceClock = DeviceClock { phoneIs24Hour },
        clock = object : Clock { override fun now() = this@WidgetSourceTest.now },
        deviceZone = { zone },
    )

    @Test
    fun `Given a change in the app When it is saved Then widgets hear about it once`() = runTest {
        val heard = mutableListOf<WidgetSettings>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.settings.collect(heard::add) }
        assertEquals(1, heard.size)
        locations.addLocation(Location(name = "Aya", regionName = "Tokyo", zoneId = "Asia/Tokyo"))
        preferences.saveTheme(ThemePreference.Dark)
        preferences.saveHintUsed() // Nothing on a widget.
        assertEquals(3, heard.size)
        assertEquals("Aya", heard.last().people.single().name)
    }

    @Test
    fun `Given a phone that travels or changes its clock When looking again Then widgets follow`() = runTest {
        val seen = mutableListOf<WidgetInput>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.input.collect(seen::add) }
        assertTrue(seen.last().is24Hour)

        now = Instant.parse("2026-12-29T20:00:00Z")
        zone = TimeZone.of("Europe/Amsterdam")
        phoneIs24Hour = false
        source.lookAgain()
        assertEquals(now, seen.last().now)
        assertEquals("Europe/Amsterdam", seen.last().yourZone.id)
        assertFalse(seen.last().is24Hour)

        preferences.saveDateFormat(DateFormatPreference.TwentyFour)
        assertTrue(seen.last().is24Hour)
    }
}
