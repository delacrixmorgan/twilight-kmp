package data.location

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import data.daylight.AwakeHours
import data.location.model.Location
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Keeps the locations as a JSON list in the browser instead of SQLDelight, whose web driver is
 * in-memory by default and would force the async API onto Android and iOS.
 */
internal class WebLocationRepository(
    private val dataStore: DataStore<Preferences>,
) : LocationRepository {
    private companion object {
        val KEY_LOCATIONS = stringPreferencesKey("locations")
        val json = Json {
            ignoreUnknownKeys = true
            // So that changing a default later can't change what somebody has saved.
            encodeDefaults = true
        }
    }

    override fun getLocation(location: Location): Flow<Location?> =
        getLocations().map { locations -> locations.firstOrNull { it.id == location.id } }

    override fun getLocations(): Flow<List<Location>> =
        dataStore.data.map { preferences -> preferences.readLocations() }

    override suspend fun addLocation(location: Location) =
        edit { locations -> locations.filterNot { it.id == location.id } + location }

    override suspend fun updateLocation(location: Location) =
        edit { locations -> locations.map { if (it.id == location.id) location else it } }

    override suspend fun deleteLocation(id: String) =
        edit { locations -> locations.filterNot { it.id == id } }

    override suspend fun deleteLocations() = edit { emptyList() }

    private suspend fun edit(transform: (List<Location>) -> List<Location>) {
        dataStore.edit { preferences ->
            val records = transform(preferences.readLocations()).map { it.toRecord() }
            preferences[KEY_LOCATIONS] = json.encodeToString(records)
        }
    }

    private fun Preferences.readLocations(): List<Location> =
        this[KEY_LOCATIONS]
            ?.let { json.decodeFromString<List<LocationRecord>>(it) }
            .orEmpty()
            .map { it.toLocation() }
}

/** The stored format, separate from [Location] so renaming a field there can't lose saved data. */
@Serializable
private data class LocationRecord(
    val id: String,
    val label: String,
    val regionName: String,
    val zoneId: String,
    // Lists saved by 2026.03 and earlier don't have these two.
    val wakeMinute: Int = AwakeHours.Default.wakeMinute,
    val sleepMinute: Int = AwakeHours.Default.sleepMinute,
)

private fun Location.toRecord() =
    LocationRecord(id, name, regionName, zoneId, awakeHours.wakeMinute, awakeHours.sleepMinute)

private fun LocationRecord.toLocation() =
    Location(id, label, regionName, zoneId, AwakeHours(wakeMinute, sleepMinute))
