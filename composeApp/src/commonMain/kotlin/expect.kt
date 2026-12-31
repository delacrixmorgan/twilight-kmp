import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath
import org.koin.core.module.Module

expect val rateUsStoreLink: String

fun createDataStore(
    producePath: () -> String,
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    corruptionHandler = null,
    migrations = emptyList(),
    produceFile = { producePath().toPath() },
)

expect fun platformModule(): Module

expect fun randomUUID(): String

expect fun getVersionCode(): String

expect fun getVersionName(): String

/** Firmer than [HapticFeedbackType.SegmentFrequentTick], so the two can be told apart. */
expect val firmTick: HapticFeedbackType

/** What one notch of a mouse wheel scrolls by. */
expect val wheelNotch: Float

/** What makes a line shorter than the font's own height: Android only does that while trimming, and Skia only while not. */
expect val shortLineTrim: LineHeightStyle.Trim
