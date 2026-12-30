package ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FRAME_MILLIS = 16L
private const val NOON = 720
private const val NIGHTFALL = 1252

class TrailingBackgroundTest {

    @Test
    fun `Given the time jumps within the day When 200 ms pass Then the colour covers about two thirds`() {
        val from = marigold(NOON)
        val to = marigold(1200)

        val after = follow(from = NOON, millis = 200) { 1200 }.last()

        val covered = (from.green - after.green) / (from.green - to.green)
        assertTrue(covered in 0.6f..0.7f, "Covered $covered")
    }

    @Test
    fun `Given the time crosses into night When under 400 ms have passed Then the colour stays on its own side`() {
        val colors = follow(from = 1240, millis = 390) { 1400 }

        assertTrue(colors.all { it == marigold(1240) })
    }

    @Test
    fun `Given the time crosses into night When it stays there Then the colour follows and settles`() {
        var background = TrailingBackground.at(NOON, nowMillis = 0)
        for (now in FRAME_MILLIS..3_000 step FRAME_MILLIS) background = background.next(1400, now, isMoving = false)

        assertEquals(marigold(1400), background.color)
        assertTrue(background.isSettled)
    }

    @Test
    fun `Given a short visit to the night When the time comes back Then the wait starts again`() {
        val colors = follow(from = 1240, millis = 1_200) { now -> if (now % 600 < 350) 1400 else 1240 }

        assertTrue(colors.all { it == marigold(1240) })
    }

    @Test
    fun `Given the time is waiting to cross When asked Then it is not settled`() {
        val start = TrailingBackground.at(1240, nowMillis = 0)

        assertTrue(start.isSettled)
        assertFalse(start.next(1400, nowMillis = 16, isMoving = false).isSettled)
    }

    @Test
    fun `Given animations are off When the ruler moves Then the colour waits until it stops`() {
        var background = TrailingBackground.at(NOON, nowMillis = 0)
        for (now in FRAME_MILLIS..2_000 step FRAME_MILLIS) {
            background = background.next(1400, now, isMoving = true, animationsOff = true)
            assertEquals(marigold(NOON), background.color)
        }
        for (now in 2_016L..5_000 step FRAME_MILLIS) {
            background = background.next(1400, now, isMoving = false, animationsOff = true)
        }

        assertEquals(marigold(1400), background.color)
    }

    @Test
    fun `Given the colour is anywhere on its way When text sits on it Then it is readable`() {
        val colors = follow(from = NOON, millis = 3_000) { now -> if (now < 1_500) 1400 else NOON }

        colors.forEach { assertTrue(contrast(textColorOn(it), it) >= 4.5f, "$it") }
    }

    @Test
    fun `Given flings and shakes across nightfall When the colour follows Then it flashes at most 3 times a second`() {
        val unruly = mutableListOf<Int>()
        for ((name, minuteAt) in gestures()) {
            // Without the rule, to be sure that these gestures would flash and that the count sees it.
            unruly += flashesInWorstSecond((0..5_000L step FRAME_MILLIS).map { marigold(minuteAt(it)) })

            val worst = flashesInWorstSecond(follow(minuteAt(0), millis = 5_000, minuteAt))
            assertTrue(worst <= 3, "$worst flashes a second: $name")
        }
        assertTrue(unruly.max() > 6, "The gestures are too tame: ${unruly.max()}")
    }

    /** The time shown, by milliseconds since the start. */
    private fun gestures(): List<Pair<String, (Long) -> Int>> = buildList {
        for (daysPerSecond in listOf(0.5, 1.0, 1.5, 2.0, 3.0, 5.0, 8.0)) for (start in listOf(0, NOON, NIGHTFALL)) {
            add("fling at $daysPerSecond days a second from $start" to { now ->
                wrap(start + daysPerSecond * 1440 * now / 1000)
            })
        }
        for (perSecond in listOf(0.5, 1.0, 1.25, 1.5, 2.0, 2.5, 3.0, 4.0, 6.0, 10.0)) {
            for (reach in listOf(10, 60, 240, 720, 1440)) for (middle in listOf(NIGHTFALL, 368, 1000)) {
                add("shake of $reach minutes around $middle, $perSecond times a second" to { now ->
                    wrap(middle + reach * sin(2 * PI * perSecond * now / 1000))
                })
            }
        }
        // Jumps back and forth, at the pace the rule finds hardest: a little longer than its wait.
        for (stay in listOf(100, 200, 300, 400, 416, 450, 500, 600)) {
            add("jump every $stay ms" to { now -> if (now / stay % 2 == 0L) NOON else 1400 })
        }
        repeat(50) { seed ->
            val random = Random(seed)
            var minute = NIGHTFALL.toDouble()
            var speed = 0.0
            val path = List(400) { frame ->
                if (frame % 12 == 0) speed = random.nextDouble(-110.0, 110.0)
                minute += speed
                wrap(minute)
            }
            add("random shake $seed" to { now -> path[(now / FRAME_MILLIS).toInt()] })
        }
    }

    private fun wrap(minutes: Double) = minutes.roundToInt().mod(1440)

    private fun follow(from: Int, millis: Long, minuteAt: (Long) -> Int): List<Color> {
        var background = TrailingBackground.at(from, nowMillis = 0)
        return (FRAME_MILLIS..millis step FRAME_MILLIS).map { now ->
            background = background.next(minuteAt(now), now, isMoving = true)
            background.color
        }
    }

    /** A flash is a pair of opposite changes in brightness, each of 10% or more. */
    private fun flashesInWorstSecond(colors: List<Color>): Int {
        val changes = mutableListOf<Int>() // The frames in which a change reached 10%.
        var turningPoint = colors.first().luminance()
        var direction = 0
        colors.forEachIndexed { frame, color ->
            val brightness = color.luminance()
            val change = brightness - turningPoint
            when {
                direction == 0 && abs(change) < 0.1f -> Unit
                direction == 0 || change * direction < 0 && abs(change) >= 0.1f -> {
                    direction = if (change > 0) 1 else -1
                    turningPoint = brightness
                    changes += frame
                }
                change * direction > 0 -> turningPoint = brightness
            }
        }
        val second = 1000 / FRAME_MILLIS
        return changes.maxOfOrNull { start -> changes.count { it in start..start + second } / 2 } ?: 0
    }
}
