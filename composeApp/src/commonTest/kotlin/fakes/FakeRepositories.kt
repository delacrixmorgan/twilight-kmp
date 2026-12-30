package fakes

import data.daylight.AwakeHours
import data.daylight.WhoCounts
import data.location.LocationRepository
import data.location.model.Location
import data.locationform.LocationFormRepository
import data.locationform.model.NewLocationData
import data.preferences.PreferencesRepository
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class FakeLocations(vararg people: Location) : LocationRepository {
    val people = MutableStateFlow(people.toList())

    override fun getLocation(location: Location): Flow<Location?> =
        people.map { all -> all.firstOrNull { it.id == location.id } }

    override fun getLocations(): Flow<List<Location>> = people
    override suspend fun addLocation(location: Location) = people.update { it + location }
    override suspend fun updateLocation(location: Location) =
        people.update { all -> all.map { if (it.id == location.id) location else it } }

    override suspend fun deleteLocation(id: String) = people.update { all -> all.filter { it.id != id } }
    override suspend fun deleteLocations() {
        people.value = emptyList()
    }
}

internal class FakePreferences(
    dateFormat: DateFormatPreference = DateFormatPreference.Default,
    locationFormat: LocationFormatPreference = LocationFormatPreference.Person,
) : PreferencesRepository {
    private val theme = MutableStateFlow(ThemePreference.Default)
    private val dateFormat = MutableStateFlow(dateFormat)
    private val locationFormat = MutableStateFlow(locationFormat)
    private val awakeHours = MutableStateFlow(AwakeHours.Default)
    private val whoCounts = MutableStateFlow<WhoCounts>(WhoCounts.Everyone)
    val hintUsed = MutableStateFlow(false)

    override suspend fun saveTheme(value: ThemePreference) { theme.value = value }
    override suspend fun saveDateFormat(value: DateFormatPreference) { dateFormat.value = value }
    override suspend fun saveLocationFormat(value: LocationFormatPreference) { locationFormat.value = value }
    override suspend fun saveAwakeHours(value: AwakeHours) { awakeHours.value = value }
    override suspend fun saveWhoCounts(value: WhoCounts) { whoCounts.value = value }
    override suspend fun saveHintUsed() { hintUsed.value = true }

    override fun getTheme(): Flow<ThemePreference> = theme
    override fun getDateFormat(): Flow<DateFormatPreference> = dateFormat
    override fun getLocationFormat(): Flow<LocationFormatPreference> = locationFormat
    override fun getAwakeHours(): Flow<AwakeHours> = awakeHours
    override fun getWhoCounts(): Flow<WhoCounts> = whoCounts
    override fun isHintUsed(): Flow<Boolean> = hintUsed
    override suspend fun clear() = error("Not used in tests")
}

internal class FakeLocationForm(location: NewLocationData = NewLocationData()) : LocationFormRepository {
    val location = MutableStateFlow(location)

    override suspend fun saveID(value: String) = location.update { it.copy(id = value) }
    override suspend fun saveName(value: String) = location.update { it.copy(label = value) }
    override suspend fun saveRegionName(value: String) = location.update { it.copy(regionName = value) }
    override suspend fun saveZoneId(value: String) = location.update { it.copy(zoneId = value) }

    override fun getID(): Flow<String?> = location.map { it.id }
    override fun getName(): Flow<String?> = location.map { it.label }
    override fun getRegionName(): Flow<String?> = location.map { it.regionName }
    override fun getZoneId(): Flow<String?> = location.map { it.zoneId }
    override fun observeLocation(): Flow<NewLocationData> = location

    override suspend fun clear() {
        location.value = NewLocationData()
    }
}
