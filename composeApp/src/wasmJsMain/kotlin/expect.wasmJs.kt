import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import data.location.LocationRepository
import data.location.WebLocationRepository
import data.preferences.DeviceClock
import data.utils.LocalDataStore
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.js.ExperimentalWasmJsInterop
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
    single { DeviceClock { !browserHourCycle().startsWith("h1") } }
    single<LocationRepository> {
        WebLocationRepository(dataStore(WebLocalStorage(PreferencesSerializer, LOCATIONS_STORAGE_NAME)))
    }
}

private fun dataStore(storage: Storage<Preferences>): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(storage = storage)

/** "h23" or "h24" for the 24-hour clock, "h11" or "h12" for the 12-hour one. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun browserHourCycle(): String =
    js("new Intl.DateTimeFormat(undefined, { hour: 'numeric' }).resolvedOptions().hourCycle || 'h23'")

@OptIn(ExperimentalUuidApi::class)
actual fun randomUUID(): String = Uuid.random().toString()

actual fun getVersionCode(): String = WebAppVersion.CODE

actual fun getVersionName(): String = WebAppVersion.NAME

// Here SegmentTick is the same as SegmentFrequentTick.
actual val firmTick = HapticFeedbackType.ContextClick

// In CSS pixels. A trackpad gives fewer at a time.
actual val wheelNotch = 100f

actual val shortLineTrim = LineHeightStyle.Trim.None
