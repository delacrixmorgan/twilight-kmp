import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.delacrixmorgan.twilight.TwilightDatabase
import data.location.LocationRepository
import data.location.LocationRepositoryImpl
import data.preferences.DeviceClock
import data.utils.LocalDataStore
import di.TwilightDatabaseWrapper
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSBundle
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.currentLocale

actual val rateUsStoreLink: String by lazy { "https://github.com/delacrixmorgan/twilight-kmp" }

actual fun platformModule() = module {
    single(named(LocalDataStore.Preferences.name)) { dataStore(LocalDataStore.Preferences.path()) }
    single {
        val driver = NativeSqliteDriver(TwilightDatabase.Schema, "twilight.db")
        TwilightDatabaseWrapper(TwilightDatabase(driver))
    }
    single { DeviceClock { NSLocale.currentLocale.is24Hour() } }
    single<LocationRepository> { LocationRepositoryImpl() }
}

@OptIn(ExperimentalForeignApi::class)
fun dataStore(path: String): DataStore<Preferences> = createDataStore(
    producePath = {
        val documentDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        requireNotNull(documentDirectory).path + "/$path"
    }
)

/**
 * "j" asks for the hour as this locale writes it, which also follows the 24-Hour Time switch in
 * Settings. Looks for the 24-hour letters because 12-hour patterns don't all have an "a".
 */
internal fun NSLocale.is24Hour(): Boolean {
    val pattern = NSDateFormatter.dateFormatFromTemplate("j", options = 0u, locale = this).orEmpty()
    return pattern.replace(Regex("'[^']*'"), "").any { it == 'H' || it == 'k' }
}

actual fun randomUUID(): String = NSUUID().UUIDString()

actual fun getVersionCode(): String {
    return NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "Unknown"
}

actual fun getVersionName(): String {
    return NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "Unknown"
}

// Here SegmentTick is the same as SegmentFrequentTick.
actual val firmTick = HapticFeedbackType.GestureThresholdActivate

actual val wheelNotch = 1f

actual val shortLineTrim = LineHeightStyle.Trim.None
