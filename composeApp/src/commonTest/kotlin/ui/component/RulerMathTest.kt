package ui.component

import data.daylight.Stretch
import data.daylight.amsterdam
import data.daylight.at
import data.daylight.kualaLumpur
import data.daylight.now
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val HEIGHT = 520f
private const val FASTEST = 0.34f
private const val SLOWEST = 5.5f

class RulerMathTest {

    private val spans = localSpans(kualaLumpur, (now - 2.days).toEpochMinutes(), (now + 3.days).toEpochMinutes())
    private val nobody = SharedMinutes(emptyList())

    private fun labels(shown: Instant, scale: Float = RESTING_SCALE, now: Instant? = null, textScale: Float = 1f) =
        rulerLabels(shown.toEpochMinutes().toDouble(), scale, HEIGHT, spans, now?.toEpochMinutes(), textScale)

    private fun ticks(scale: Float, shared: SharedMinutes = nobody) =
        rulerTicks(now.toEpochMinutes().toDouble(), scale, HEIGHT, spans, shared)

    @Test
    fun `Given a finger speed When choosing a gear Then faster covers more time`() {
        assertEquals(SLOWEST, scaleAt(0f), 0.001f)
        assertEquals(SLOWEST, scaleAt(0.07f), 0.001f)
        assertEquals(FASTEST, scaleAt(0.62f), 0.001f)
        assertEquals(FASTEST, scaleAt(3f), 0.001f)
        // Halfway between the two speeds is halfway in how much they multiply.
        assertEquals(1.3675f, scaleAt(0.345f), 0.01f)
    }

    @Test
    fun `Given each gear When choosing steps Then ticks and labels have room`() {
        assertEquals(15, tickStep(FASTEST))
        assertEquals(180, labelStep(FASTEST))
        assertEquals(10, tickStep(RESTING_SCALE))
        assertEquals(180, labelStep(RESTING_SCALE))
        assertEquals(5, tickStep(1f))
        assertEquals(60, labelStep(1f))
        assertEquals(1, tickStep(SLOWEST))
        assertEquals(10, labelStep(SLOWEST))
    }

    @Test
    fun `Given every gear in between When drawing Then neighbours never crowd`() {
        for (step in 0..200) {
            val scale = FASTEST + (SLOWEST - FASTEST) * step / 200
            ticks(scale).zipWithNext { a, b -> assertTrue(b.y - a.y >= 4.59f, "Ticks at $scale") }
            labels(now, scale).zipWithNext { a, b -> assertTrue(b.y - a.y >= 49.9f, "Labels at $scale") }
        }
    }

    @Test
    fun `Given a time When drawing ticks Then hours are longest and shared ones thick`() {
        assertEquals(28f, tickLength(13 * 60, RESTING_SCALE, isShared = false))
        assertEquals(28f * 0.74f, tickLength(30, RESTING_SCALE, isShared = false))
        assertEquals(28f * 0.56f, tickLength(45, RESTING_SCALE, isShared = false))
        assertEquals(28f * 0.4f, tickLength(10, RESTING_SCALE, isShared = false))
        assertEquals(28f * 0.74f, tickLength(10, RESTING_SCALE, isShared = true))

        val shared = SharedMinutes(listOf(Stretch(now, now + 60.minutes)))
        val thick = ticks(RESTING_SCALE, shared).filter { it.isShared }
        // 13:10 to 14:00. The end isn't in it any more.
        assertEquals(6, thick.size)
        assertTrue(thick.all { it.y > HEIGHT / 2 })
    }

    @Test
    fun `Given both ends When fading Then nothing is left there`() {
        assertEquals(1f, edgeFade(HEIGHT / 2, HEIGHT))
        assertEquals(0f, edgeFade(0f, HEIGHT))
        assertEquals(0f, edgeFade(HEIGHT, HEIGHT))
        assertEquals(1 - 0.0625f, edgeFade(HEIGHT / 4, HEIGHT), 0.0001f)
    }

    @Test
    fun `Given either clock When writing labels Then only whole hours are short`() {
        assertEquals("6:00", labelText(360, is24Hour = true))
        assertEquals("0:00", labelText(0, is24Hour = true))
        assertEquals("6 am", labelText(360, is24Hour = false))
        assertEquals("6:15", labelText(375, is24Hour = false))
        assertEquals("12 am", labelText(0, is24Hour = false))
        assertEquals("12 pm", labelText(720, is24Hour = false))
    }

    @Test
    fun `Given the time shown is now When drawing labels Then there is no Now`() {
        assertTrue(labels(now).none { it.minuteOfDay == null })
    }

    @Test
    fun `Given a time away from now When drawing labels Then Now is where it should be`() {
        val label = labels(at("2026-12-29T16:00"), now = now).single { it.minuteOfDay == null }
        assertEquals(HEIGHT / 2 - 175 * RESTING_SCALE, label.y, 0.01f)
    }

    @Test
    fun `Given Now near another label When drawing Then only Now is left`() {
        val shown = at("2026-12-29T16:00")
        // 12:00 is 10 from 12:20 and goes; at 13:05 it's further away and stays.
        assertNull(labels(shown, now = at("2026-12-29T12:20")).firstOrNull { it.minuteOfDay == 720 })
        assertTrue(labels(shown, now = now).any { it.minuteOfDay == 720 })
    }

    @Test
    fun `Given labels near the marker When drawing Then they hide`() {
        val shown = at("2026-12-29T13:35")
        assertTrue(labels(shown, now = now).none { it.minuteOfDay == null })
        assertTrue(labels(at("2026-12-29T12:10")).none { abs(it.y - HEIGHT / 2) <= 16f })
    }

    @Test
    fun `Given the clocks go back When drawing labels Then local hours stay whole`() {
        // Amsterdam repeats 2:00 to 3:00 on 25 October 2026.
        val change = at("2026-10-25T03:00", amsterdam)
        val spans = localSpans(amsterdam, (change - 1.days).toEpochMinutes(), (change + 1.days).toEpochMinutes())
        assertEquals(listOf(120, 60), spans.map { it.offsetMinutes })
        assertEquals(change - 60.minutes, epochMinutes(spans[1].from))

        val hours = rulerLabels(change.toEpochMinutes().toDouble(), 1f, HEIGHT, spans, now = null).map { it.minuteOfDay }
        assertEquals(listOf(0, 60, 120, 120, 240, 300, 360, 420), hours.map { it!! })
    }

    @Test
    fun `Given a press When it is short and still Then it is a tap`() {
        assertTrue(isRulerTap(millis = 349, distance = 5.9f))
        assertFalse(isRulerTap(millis = 350, distance = 0f), "Held")
        assertFalse(isRulerTap(millis = 100, distance = 6f), "A short drag")
    }

    @Test
    fun `Given a move When it crosses a tick Then it can be felt`() {
        assertTrue(passesTick(9.0, 11.0, RESTING_SCALE))
        assertTrue(passesTick(11.0, 9.0, RESTING_SCALE))
        assertFalse(passesTick(11.0, 19.0, RESTING_SCALE))
    }

    @Test
    fun `Given a speed the wrong way round When letting go Then there's no fling`() {
        assertEquals(-1.5f, flingSpeed(velocity = -1.5f, lastMove = -8f))
        assertEquals(1.5f, flingSpeed(velocity = 1.5f, lastMove = 8f))
        assertEquals(0f, flingSpeed(velocity = 9f, lastMove = -50f))
        assertEquals(1f, flingSpeed(velocity = 1f, lastMove = 0f), "Nothing to go by")
    }
}
