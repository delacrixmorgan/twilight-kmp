package data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import data.daylight.AwakeHours
import data.daylight.WhoCounts
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesRepositoryTest {

    private val dataStore = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
            transform(data.value).also { data.value = it }
    }
    private val preferences: PreferencesRepository = PreferencesRepositoryImpl(dataStore)

    @Test
    fun `Given the clock was never chosen When read Then it follows the phone`() = runTest {
        val choice = preferences.getDateFormat().first()
        assertEquals(DateFormatPreference.System, choice)
        assertEquals(true, choice.is24Hour(deviceIs24Hour = true))
        assertEquals(false, choice.is24Hour(deviceIs24Hour = false))
    }

    /** The key and both values as 2026.03 saved them. */
    @Test
    fun `Given a clock chosen in the old version When read Then it stays whatever the phone uses`() = runTest {
        listOf("TwentyFour" to true, "Twelve" to false).forEach { (saved, expected) ->
            dataStore.edit { it[stringPreferencesKey("fqHCanepiXQpFWDhYMBk")] = saved }
            val choice = preferences.getDateFormat().first()
            assertEquals(expected, choice.is24Hour(deviceIs24Hour = true), saved)
            assertEquals(expected, choice.is24Hour(deviceIs24Hour = false), saved)
        }
    }

    @Test
    fun `Given the phone's clock changes When refreshed Then it is picked up`() {
        var phone = true
        val deviceClock = DeviceClock { phone }
        phone = false
        assertEquals(true, deviceClock.is24Hour.value)
        deviceClock.refresh()
        assertEquals(false, deviceClock.is24Hour.value)
    }

    @Test
    fun `Given nothing saved When read Then hours and who counts and the hint have their defaults`() = runTest {
        assertEquals(AwakeHours(420, 1380), preferences.getAwakeHours().first())
        assertEquals(WhoCounts.Everyone, preferences.getWhoCounts().first())
        assertEquals(false, preferences.isHintUsed().first())
    }

    @Test
    fun `Given choices When saved Then they are read back`() = runTest {
        preferences.saveAwakeHours(AwakeHours(600, 120))
        preferences.saveWhoCounts(WhoCounts.Only(setOf("1", "2")))
        preferences.saveHintUsed()

        assertEquals(AwakeHours(600, 120), preferences.getAwakeHours().first())
        assertEquals(WhoCounts.Only(setOf("1", "2")), preferences.getWhoCounts().first())
        assertEquals(true, preferences.isHintUsed().first())

        preferences.saveWhoCounts(WhoCounts.Everyone)
        assertEquals(WhoCounts.Everyone, preferences.getWhoCounts().first())
    }

    @Test
    fun `Given nothing saved When read Then people go by their names without offsets`() = runTest {
        assertEquals(LocationFormatPreference.Person, preferences.getLocationFormat().first())
    }

    /** The key and all values as 2026.03 saved them. */
    @Test
    fun `Given a choice made in the old version When read Then it stays`() = runTest {
        listOf(
            "Place" to LocationFormatPreference.Place,
            "PlaceWithGMT" to LocationFormatPreference.PlaceWithGMT,
            "Person" to LocationFormatPreference.Person,
            "PersonWithGMT" to LocationFormatPreference.PersonWithGMT,
        ).forEach { (saved, expected) ->
            dataStore.edit { it[stringPreferencesKey("gUdTtuUsuBtaxjjxCsdE")] = saved }
            assertEquals(expected, preferences.getLocationFormat().first())
        }
    }
}
