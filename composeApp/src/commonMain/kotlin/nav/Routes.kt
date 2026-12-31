package nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
sealed interface Routes : NavKey {
    @Serializable
    data object Today : Routes

    @Serializable
    data object Settings : Routes

    /** A sheet over the screen before it, and not a screen of its own. It has no web address either. */
    @Serializable
    data object WhoItsFor : Routes

    /** @param id who to edit, or null to add someone */
    @Serializable
    data class Person(val id: String? = null) : Routes

    /** @param moment the time to share, or null for the present, which goes on while it's open */
    @Serializable
    data class Share(val moment: Instant? = null) : Routes
}
