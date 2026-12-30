package data.daylight

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The current minute, straight away and then at the start of each new one, always as a whole minute.
 *
 * Collect it only while the app is in front: the wait stands still while a phone sleeps, and starting
 * again gives the right time at once.
 */
fun currentMinutes(clock: Clock = Clock.System): Flow<Instant> = flow {
    while (true) {
        val now = clock.now()
        val minute = now.startOf(1.minutes)
        emit(minute)
        delay(minute + 1.minutes - now)
    }
}.distinctUntilChanged() // A wait can end a moment early.
