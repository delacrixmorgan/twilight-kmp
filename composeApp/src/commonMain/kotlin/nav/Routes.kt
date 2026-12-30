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

    /** @param id who to edit, or null to add someone */
    @Serializable
    data class Person(val id: String? = null) : Routes
}
