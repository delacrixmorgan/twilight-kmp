package data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import data.daylight.AwakeHours
import data.daylight.WhoCounts
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import data.utils.LocalDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.qualifier.named

interface PreferencesRepository {
    suspend fun saveTheme(value: ThemePreference)
    suspend fun saveDateFormat(value: DateFormatPreference)
    suspend fun saveLocationFormat(value: LocationFormatPreference)

    /** Your own awake hours. Other people's are saved with them. */
    suspend fun saveAwakeHours(value: AwakeHours)
    suspend fun saveWhoCounts(value: WhoCounts)
    suspend fun saveHintUsed()

    fun getTheme(): Flow<ThemePreference>
    fun getDateFormat(): Flow<DateFormatPreference>
    fun getLocationFormat(): Flow<LocationFormatPreference>
    fun getAwakeHours(): Flow<AwakeHours>
    fun getWhoCounts(): Flow<WhoCounts>

    /** Whether the one-time hint about moving time has done its job. */
    fun isHintUsed(): Flow<Boolean>
    suspend fun clear()
}

internal class PreferencesRepositoryImpl : PreferencesRepository, KoinComponent {
    companion object {
        const val KEY_THEME = "CCYQrgtgsNRFEDuyTpWa"
        const val KEY_DATE_FORMAT = "fqHCanepiXQpFWDhYMBk"
        const val KEY_LOCATION_FORMAT = "gUdTtuUsuBtaxjjxCsdE"

        val KEY_WAKE_MINUTE = intPreferencesKey("wakeMinute")
        val KEY_SLEEP_MINUTE = intPreferencesKey("sleepMinute")
        val KEY_WHO_COUNTS = stringSetPreferencesKey("whoCounts")
        val KEY_HINT_USED = booleanPreferencesKey("hintUsed")
    }

    private val dataStore: DataStore<Preferences> by inject(qualifier = named(LocalDataStore.Preferences.name))

    override suspend fun saveTheme(value: ThemePreference) {
        dataStore.edit { it[stringPreferencesKey(KEY_THEME)] = value.name }
    }

    override suspend fun saveDateFormat(value: DateFormatPreference) {
        dataStore.edit { it[stringPreferencesKey(KEY_DATE_FORMAT)] = value.name }
    }

    override suspend fun saveLocationFormat(value: LocationFormatPreference) {
        dataStore.edit { it[stringPreferencesKey(KEY_LOCATION_FORMAT)] = value.name }
    }

    override suspend fun saveAwakeHours(value: AwakeHours) {
        dataStore.edit {
            it[KEY_WAKE_MINUTE] = value.wakeMinute
            it[KEY_SLEEP_MINUTE] = value.sleepMinute
        }
    }

    override suspend fun saveWhoCounts(value: WhoCounts) {
        dataStore.edit {
            when (value) {
                WhoCounts.Everyone -> it.remove(KEY_WHO_COUNTS)
                is WhoCounts.Only -> it[KEY_WHO_COUNTS] = value.ids
            }
        }
    }

    override suspend fun saveHintUsed() {
        dataStore.edit { it[KEY_HINT_USED] = true }
    }

    override fun getTheme(): Flow<ThemePreference> =
        dataStore.data.map {
            ThemePreference.valueOf(it[stringPreferencesKey(KEY_THEME)] ?: ThemePreference.Default.name)
        }

    override fun getDateFormat(): Flow<DateFormatPreference> =
        dataStore.data.map {
            DateFormatPreference.valueOf(it[stringPreferencesKey(KEY_DATE_FORMAT)] ?: DateFormatPreference.Default.name)
        }

    override fun getLocationFormat(): Flow<LocationFormatPreference> =
        dataStore.data.map {
            LocationFormatPreference.valueOf(it[stringPreferencesKey(KEY_LOCATION_FORMAT)] ?: LocationFormatPreference.Default.name)
        }

    override fun getAwakeHours(): Flow<AwakeHours> =
        dataStore.data.map {
            AwakeHours(
                wakeMinute = it[KEY_WAKE_MINUTE] ?: AwakeHours.Default.wakeMinute,
                sleepMinute = it[KEY_SLEEP_MINUTE] ?: AwakeHours.Default.sleepMinute,
            )
        }

    override fun getWhoCounts(): Flow<WhoCounts> =
        dataStore.data.map { it[KEY_WHO_COUNTS]?.let(WhoCounts::Only) ?: WhoCounts.Everyone }

    override fun isHintUsed(): Flow<Boolean> =
        dataStore.data.map { it[KEY_HINT_USED] ?: false }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}