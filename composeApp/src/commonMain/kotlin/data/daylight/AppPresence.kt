package data.daylight

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val LongAbsence = 5.minutes

/**
 * Notices when the app comes back after 5 minutes or more out of sight. By then a time you moved to
 * could be mistaken for the current one.
 */
class AppPresence(private val clock: Clock = Clock.System) {
    private var hiddenAt: Instant? = null
    private val _longAbsences = MutableStateFlow(0)

    /** How many there have been since the app started. */
    val longAbsences: StateFlow<Int> = _longAbsences.asStateFlow()

    fun onHidden() {
        hiddenAt = clock.now()
    }

    fun onShown() {
        val since = hiddenAt ?: return
        hiddenAt = null
        if (clock.now() - since >= LongAbsence) _longAbsences.update { it + 1 }
    }
}
