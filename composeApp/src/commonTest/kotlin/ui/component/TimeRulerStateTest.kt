package ui.component

import androidx.compose.runtime.MonotonicFrameClock
import data.daylight.at
import data.daylight.now
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TimeRulerStateTest {

    private val moved = mutableListOf<Instant>()
    private val settled = mutableListOf<Instant>()
    private val ruler = TimeRulerState(now, onMove = { moved += it }, onSettle = { settled += it })

    /** Animations get a frame every 16 ms of the test's own time. */
    private fun rulerTest(block: suspend TestScope.(animations: CoroutineScope) -> Unit) = runTest {
        var time = 0L
        val frames = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16)
                time += 16_000_000
                return onFrame(time)
            }
        }
        val test = this
        withContext(frames) { test.block(this) }
    }

    @Test
    fun `Given a drag upwards When it moves Then time goes later by the minute`() = rulerTest {
        ruler.press(0)
        ruler.drag(-10f, 16)
        assertTrue(ruler.isMoving)
        assertEquals(now + 20.minutes, ruler.shown)
        assertEquals(listOf(now + 20.minutes), moved)
        ruler.drag(-0.1f, 32)
        assertEquals(1, moved.size, "Not a minute further")
        assertTrue(settled.isEmpty())
    }

    @Test
    fun `Given a slow release When it stops Then it stays on the exact minute`() = rulerTest {
        ruler.press(0)
        ruler.drag(-3.6f, 16)
        ruler.release(-0.1f)
        assertEquals(listOf(now + 7.minutes), settled)
        assertFalse(ruler.isMoving)
    }

    @Test
    fun `Given a flick When it runs out Then it settles on a quarter hour further on`() = rulerTest {
        ruler.press(0)
        ruler.drag(-10f, 16)
        ruler.release(-1f)
        val end = settled.single()
        assertEquals(0, end.toEpochMinutes().mod(15))
        // 1 dp per ms carries on for 325 dp, which is 650 minutes at rest.
        assertTrue(end - now in 660.minutes..680.minutes, "$end")
        assertEquals(moved.sorted(), moved)
    }

    @Test
    fun `Given any flick When it runs out Then it stays within a day back and two ahead`() = rulerTest {
        ruler.press(0)
        ruler.release(-20f)
        assertEquals(at("2026-12-31T13:00"), ruler.shown)
        ruler.press(0)
        ruler.release(20f)
        assertEquals(at("2026-12-28T13:05"), ruler.shown, "13:00 would be over a day back")
    }

    @Test
    fun `Given a drag past the end When it goes on Then the ruler stops there`() = rulerTest {
        ruler.press(0)
        ruler.drag(5000f, 16)
        assertEquals(now - 1.days, ruler.shown)
        ruler.drag(-5f, 32)
        assertEquals(now - 1.days + 10.minutes, ruler.shown, "It turns round at once")
    }

    @Test
    fun `Given a tap When it gets there Then it is on the nearest quarter hour`() = rulerTest {
        ruler.press(0)
        ruler.tap(offset = 100f) // 200 minutes on, at 16:25
        assertEquals(listOf(at("2026-12-29T16:30")), settled)
    }

    @Test
    fun `Given a flung ruler When tapped Then it only stops`() = rulerTest { animations ->
        ruler.press(0)
        val fling = animations.launch { ruler.release(-1f) }
        advanceTimeBy(200)
        val stoppedAt = ruler.shown
        ruler.press(300)
        ruler.tap(offset = 100f)
        fling.join()
        assertTrue(ruler.shown - stoppedAt <= 1.minutes)
        assertEquals(ruler.shown, settled.single())
    }

    @Test
    fun `Given a glide When someone touches the ruler Then it does not arrive`() = rulerTest { animations ->
        var arrived: Boolean? = null
        val glide = animations.launch { arrived = ruler.glideTo(now + 300.minutes) }
        advanceTimeBy(100)
        ruler.press(100)
        glide.join()
        assertEquals(false, arrived)
        assertTrue(ruler.isMoving, "It's held now")
        assertTrue(ruler.glideTo(now))
        assertEquals(now, settled.last())
    }

    @Test
    fun `Given a typed time When jumping Then it is there at once`() = rulerTest {
        ruler.jumpTo(at("2026-12-29T15:10"))
        assertEquals(listOf(at("2026-12-29T15:10")), moved)
        assertEquals(moved, settled)
    }

    @Test
    fun `Given it is at now When the minute changes Then it goes along`() = rulerTest {
        ruler.follow(now + 1.minutes, isAtNow = true)
        assertEquals(now + 1.minutes, ruler.shown)
        assertTrue(moved.isEmpty(), "Nobody moved it")
    }

    @Test
    fun `Given it was moved away When the minute changes Then it stays`() = rulerTest {
        ruler.jumpTo(now + 60.minutes)
        ruler.follow(now + 1.minutes, isAtNow = false)
        assertEquals(now + 60.minutes, ruler.shown)
    }

    @Test
    fun `Given it is held at now When the minute changes Then it catches up once let go`() = rulerTest {
        ruler.press(0)
        ruler.follow(now + 1.minutes, isAtNow = true)
        assertEquals(now, ruler.shown)
        ruler.release(0f)
        assertEquals(now + 1.minutes, ruler.shown)
        assertTrue(settled.isEmpty())
    }

    @Test
    fun `Given a finger that slows down When held still Then the ruler zooms in and back out`() {
        ruler.press(0)
        repeat(100) { ruler.changeGear(16, isStill = true) }
        assertTrue(ruler.scale > 5f, "${ruler.scale}")
        ruler.stop()
        repeat(100) { ruler.changeGear(16, isStill = true) }
        assertEquals(RESTING_SCALE, ruler.scale)
    }

    @Test
    fun `Given a fast drag When it goes on Then the ruler zooms out`() {
        ruler.press(0)
        repeat(60) {
            ruler.drag(-16f, 16L * (it + 1))
            ruler.changeGear(16, isStill = false)
        }
        assertEquals(0.34f, ruler.scale, 0.01f)
    }

    @Test
    fun `Given a short ruler When held and let go Then it zooms in and goes back to being zoomed out`() {
        ruler.restingScale = ZOOMED_OUT_SCALE
        repeat(100) { ruler.changeGear(16, isStill = true) }
        assertEquals(ZOOMED_OUT_SCALE, ruler.scale)
        ruler.press(0)
        repeat(100) { ruler.changeGear(16, isStill = true) }
        assertTrue(ruler.scale > 5f, "${ruler.scale}")
        ruler.stop()
        repeat(100) { ruler.changeGear(16, isStill = true) }
        assertEquals(ZOOMED_OUT_SCALE, ruler.scale)
    }
}
