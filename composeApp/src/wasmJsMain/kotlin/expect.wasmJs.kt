import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.core.okio.WebSessionStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import data.location.LocationRepository
import data.location.WebLocationRepository
import data.utils.LocalDataStore
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val LOCATIONS_STORAGE_NAME = "twilight.locations_data_store.preferences_pb"

actual val rateUsStoreLink: String by lazy { "https://github.com/delacrixmorgan/twilight-kmp" }

// Doesn't use the common createDataStore(): on the web its createWithPath() always picks
// sessionStorage, which the browser discards when the tab is closed.
actual fun platformModule() = module {
    single(named(LocalDataStore.Preferences.name)) {
        dataStore(WebLocalStorage(PreferencesSerializer, LocalDataStore.Preferences.path()))
    }
    // An unfinished form belongs to its tab, so two tabs can't overwrite each other's draft.
    single(named(LocalDataStore.CreateNewLocation.name)) {
        dataStore(WebSessionStorage(PreferencesSerializer, LocalDataStore.CreateNewLocation.path()))
    }
    single<LocationRepository> {
        WebLocationRepository(dataStore(WebLocalStorage(PreferencesSerializer, LOCATIONS_STORAGE_NAME)))
    }
}

private fun dataStore(storage: Storage<Preferences>): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(storage = storage)

@OptIn(ExperimentalUuidApi::class)
actual fun randomUUID(): String = Uuid.random().toString()

actual fun getVersionCode(): String = WebAppVersion.CODE

actual fun getVersionName(): String = WebAppVersion.NAME
