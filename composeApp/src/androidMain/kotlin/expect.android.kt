import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.delacrixmorgan.twilight.TwilightDatabase
import com.delacrixmorgan.twilight.android.BuildConfig
import data.location.LocationRepository
import data.location.LocationRepositoryImpl
import data.preferences.DeviceClock
import data.utils.LocalDataStore
import di.TwilightDatabaseWrapper
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.UUID

actual val rateUsStoreLink: String by lazy { "https://play.google.com/store/apps/details?id=com.delacrixmorgan.twilight.android" }

actual fun platformModule() = module {
    single(named(LocalDataStore.Preferences.name)) { dataStore(get(), LocalDataStore.Preferences.path()) }
    single {
        val driver = AndroidSqliteDriver(TwilightDatabase.Schema, get(), "twilight.db")
        TwilightDatabaseWrapper(TwilightDatabase(driver))
    }
    single { DeviceClock { DateFormat.is24HourFormat(get()) } }
    single<LocationRepository> { LocationRepositoryImpl() }
}

fun dataStore(context: Context, path: String): DataStore<Preferences> = createDataStore(
    producePath = { context.filesDir.resolve(path).absolutePath }
)

actual fun randomUUID(): String = UUID.randomUUID().toString()

actual fun getVersionCode(): String {
    return BuildConfig.VERSION_CODE.toString()
}

actual fun getVersionName(): String {
    return BuildConfig.VERSION_NAME
}

actual val firmTick = HapticFeedbackType.SegmentTick

actual val wheelNotch = 1f

actual val shortLineTrim = LineHeightStyle.Trim.Both
