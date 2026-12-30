package nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes : NavKey {
    @Serializable
    data object Today : Routes

    @Serializable
    data object Settings : Routes

    @Serializable
    data object AppInfo : Routes

    @Serializable
    data object FormSelectZone : Routes

    @Serializable
    data object FormSetupName : Routes

    @Serializable
    data object FormSummary : Routes
}
