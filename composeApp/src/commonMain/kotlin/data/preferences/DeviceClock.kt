package data.preferences

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the phone or browser itself uses the 24-hour clock.
 *
 * Nothing announces a change on every platform, so [refresh] when the app comes back to the front.
 */
class DeviceClock(private val readIs24Hour: () -> Boolean) {
    private val _is24Hour = MutableStateFlow(readIs24Hour())
    val is24Hour: StateFlow<Boolean> = _is24Hour.asStateFlow()

    fun refresh() {
        _is24Hour.value = readIs24Hour()
    }
}
