@file:OptIn(ExperimentalCoroutinesApi::class)

package data.daylight

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MinuteClockTest {

    @Test
    fun `Given it is mid-minute When collected Then it gives this minute and then the start of each one`() = runTest {
        val start = now + 40.seconds + 250.milliseconds
        val clock = object : Clock {
            override fun now() = start + currentTime.milliseconds
        }

        val ticks = currentMinutes(clock).take(3).toList()

        assertEquals(listOf(now, now + 1.minutes, now + 2.minutes), ticks)
        assertEquals(79_750L, currentTime)
    }

    @Test
    fun `Given a wait that ends early When collected Then no minute comes twice`() = runTest {
        // Runs a little slow, so each wait ends before the minute does.
        val clock = object : Clock {
            override fun now() = now + currentTime.milliseconds * 0.99
        }

        assertEquals(listOf(now, now + 1.minutes, now + 2.minutes), currentMinutes(clock).take(3).toList())
    }
}
