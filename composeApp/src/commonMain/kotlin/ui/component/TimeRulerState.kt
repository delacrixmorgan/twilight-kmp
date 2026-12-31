package ui.component

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import data.daylight.QuarterHour
import data.daylight.RulerAhead
import data.daylight.RulerBack
import data.daylight.nearest
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ui.withSystemMotion
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.time.Instant

private const val GLIDE_MILLIS = 900
private val EaseOut = Easing { 1 - (1 - it) * (1 - it) * (1 - it) * (1 - it) }

/** A finger that leaves the ruler faster than this, in dp per millisecond, flings it. */
private const val FLING_SPEED = 0.25f
private const val FLING_SLOWS_IN_MILLIS = 325f
private const val SCROLL_ENDS_IN_MILLIS = 120

/** A finger that has only just landed is taken to move at a middling speed. */
private const val FIRST_SPEED = 0.35f
private const val SPEED_FOLLOWS_IN_MILLIS = 58f
private const val STILL_AFTER_MILLIS = 70L
private const val SPEED_FADES_IN_MILLIS = 110f
private const val HELD_GEAR_FOLLOWS_IN_MILLIS = 214f
private const val FREE_GEAR_FOLLOWS_IN_MILLIS = 110f

/**
 * Where the ruler is, how fast it moves and which gear it's in.
 *
 * @param onMove each new minute, while someone moves the ruler. Not for [follow].
 * @param onSettle where it came to rest after that, always on a whole minute
 */
@Stable
class TimeRulerState(
    now: Instant,
    shown: Instant = now,
    private val onMove: (Instant) -> Unit = {},
    private val onSettle: (Instant) -> Unit = {},
) {
    /** Minutes since 1970 at the marker, with a fraction while it moves. */
    internal var position by mutableDoubleStateOf(shown.toEpochMinutes().toDouble())
        private set

    /** The gear: dp per minute. */
    internal var scale by mutableFloatStateOf(RESTING_SCALE)
        private set

    /** The gear it goes back to once it's let go. */
    internal var restingScale by mutableFloatStateOf(RESTING_SCALE)

    /** Whether it's being dragged, flung or is gliding. */
    var isMoving by mutableStateOf(false)
        private set

    /** Dragged or flung, so it can be felt. Gliding somewhere after a tap can't. */
    internal var isByHand by mutableStateOf(false)
        private set

    private var isHeld by mutableStateOf(false)

    /** The present, which the ruler's range depends on. */
    var now: Instant = now
        private set

    /** The moment shown, to the minute. */
    val shown: Instant get() = epochMinutes(shownMinute)
    private val shownMinute get() = position.roundToLong()

    private var lastReported = shownMinute
    private var motion: Job? = null

    private var hasMoved = false
    private var isAtNow = false

    private var speed = 0f
    private var movedAt = 0L

    // How it was when the finger landed, which is what a tap was aimed at.
    private var pressedPosition = position
    private var pressedScale = scale
    private var stoppedByPress = false

    /** Keeps up with the clock. While [isAtNow], the ruler goes along with it unless someone's moving it. */
    fun follow(now: Instant, isAtNow: Boolean) {
        this.now = now
        this.isAtNow = isAtNow
        if (isAtNow && !isMoving) goToNow()
    }

    private fun goToNow() {
        position = now.toEpochMinutes().toDouble()
        lastReported = shownMinute
    }

    fun jumpTo(moment: Instant) {
        motion?.cancel()
        moveTo(moment.toEpochMinutes().toDouble())
        settle()
    }

    /** @return false if something else moved the ruler on the way */
    suspend fun glideTo(moment: Instant): Boolean =
        animateTo(moment.toEpochMinutes().toDouble(), tween(GLIDE_MILLIS, easing = EaseOut))

    /**
     * For keys and screen readers.
     *
     * @param quarters how many quarter hours to go, where the next one on the way is the first
     */
    internal fun step(quarters: Int) {
        val quarter = QuarterHour.inWholeMinutes
        val next = if (quarters > 0) shownMinute.floorDiv(quarter) + 1 else -((-shownMinute).floorDiv(quarter) + 1)
        jumpTo(epochMinutes((next + quarters - quarters.sign) * quarter))
    }

    /** Moves along with a wheel or a trackpad, until [stopScrolling]. */
    internal fun scroll(minutes: Float) {
        if (isHeld) return
        motion?.cancel()
        isMoving = true
        isByHand = true
        moveTo(position + minutes)
    }

    /** @param isFast it then goes on to a quarter hour, as after a flick */
    internal suspend fun stopScrolling(isFast: Boolean) {
        if (isHeld || motion?.isActive == true) return
        if (isFast) animateTo(position.toQuarterHour(), tween(SCROLL_ENDS_IN_MILLIS), isByHand = true) else settle()
    }

    internal fun press(uptimeMillis: Long) {
        stoppedByPress = isByHand && motion?.isActive == true
        motion?.cancel()
        isHeld = true
        isMoving = true
        isByHand = true
        speed = FIRST_SPEED
        movedAt = uptimeMillis
        pressedPosition = position
        pressedScale = scale
    }

    /** @param distance in dp, downwards. Dragging up goes later. */
    internal fun drag(distance: Float, uptimeMillis: Long) {
        val elapsed = (uptimeMillis - movedAt).coerceAtLeast(1)
        speed += (abs(distance) / elapsed.coerceAtLeast(8) - speed) * share(elapsed, SPEED_FOLLOWS_IN_MILLIS)
        movedAt = uptimeMillis
        moveTo(position - distance / scale)
    }

    /** @param velocity in dp per millisecond, downwards */
    internal suspend fun release(velocity: Float) {
        isHeld = false
        if (abs(velocity) < FLING_SPEED) return settle()
        val goal = clamp(position - velocity * FLING_SLOWS_IN_MILLIS / scale).toQuarterHour()
        val minutes = abs(goal - position).toFloat()
        // Slows down evenly, and stops once there's less than half a minute left.
        val slowings = ln(minutes.coerceAtLeast(1f) * 2)
        animateTo(
            goal,
            tween((slowings * FLING_SLOWS_IN_MILLIS).roundToInt()) { (1 - exp(-it * slowings)) / (1 - exp(-slowings)) },
            isByHand = true,
        )
    }

    /** @param offset how far below the marker it was tapped, in dp */
    internal suspend fun tap(offset: Float) {
        isHeld = false
        // Touching a flung ruler only stops it.
        if (stoppedByPress) return settle()
        animateTo(clamp(pressedPosition + offset / pressedScale).toQuarterHour(), tween(GLIDE_MILLIS, easing = EaseOut))
    }

    internal fun cancelPress() {
        isHeld = false
        settle()
    }

    /** Comes to rest where it is, on a whole minute. */
    fun stop() {
        motion?.cancel()
        isHeld = false
        settle()
    }

    /**
     * While a finger slows down the ruler zooms in, so the same drag moves by minutes and not hours.
     * Runs until cancelled.
     */
    internal suspend fun changeGears() {
        while (true) {
            snapshotFlow { isHeld || scale != restingScale }.first { it }
            var last = withFrameMillis { it }
            var heldFor = 0L
            var knownMove = movedAt
            while (isHeld || scale != restingScale) {
                withFrameMillis { frame ->
                    val elapsed = frame - last
                    last = frame
                    if (movedAt != knownMove) {
                        knownMove = movedAt
                        heldFor = 0
                    } else {
                        heldFor += elapsed
                    }
                    changeGear(elapsed, isStill = heldFor > STILL_AFTER_MILLIS)
                }
            }
        }
    }

    internal fun changeGear(elapsed: Long, isStill: Boolean) {
        if (isHeld && isStill) speed -= speed * share(elapsed, SPEED_FADES_IN_MILLIS)
        val goal = if (isHeld) scaleAt(speed) else restingScale
        val follow = share(elapsed, if (isHeld) HELD_GEAR_FOLLOWS_IN_MILLIS else FREE_GEAR_FOLLOWS_IN_MILLIS)
        val next = scale * exp(ln(goal / scale) * follow)
        scale = if (!isHeld && abs(next / goal - 1) < 0.005f) goal else next
    }

    private suspend fun animateTo(goal: Double, spec: AnimationSpec<Float>, isByHand: Boolean = false): Boolean {
        motion?.cancel()
        val start = position
        val end = clamp(goal)
        if (start == end) {
            settle()
            return true
        }
        isMoving = true
        this.isByHand = isByHand
        val arrived = coroutineScope {
            val job = launch {
                withSystemMotion {
                    animate(0f, 1f, animationSpec = spec) { share, _ -> moveTo(start + (end - start) * share) }
                }
            }
            motion = job
            job.join()
            !job.isCancelled
        }
        if (arrived) {
            moveTo(end)
            settle()
        }
        return arrived
    }

    private fun moveTo(goal: Double) {
        position = clamp(goal)
        if (shownMinute == lastReported) return
        lastReported = shownMinute
        hasMoved = true
        isAtNow = false
        onMove(shown)
    }

    private fun settle() {
        position = shownMinute.toDouble()
        isMoving = false
        isByHand = false
        if (hasMoved) {
            hasMoved = false
            onSettle(shown)
        } else if (isAtNow) {
            // It was only held, and the minute may have changed meanwhile.
            goToNow()
        }
    }

    private fun clamp(goal: Double) = goal.coerceIn(
        (now - RulerBack).toEpochMinutes().toDouble(),
        (now + RulerAhead).toEpochMinutes().toDouble(),
    )

    private fun Double.toQuarterHour() = epochMinutes(roundToLong()).nearest(QuarterHour).toEpochMinutes().toDouble()

    /** How much of a gap closes in [elapsed], when about two thirds of it does [within] that many ms. */
    private fun share(elapsed: Long, within: Float) = 1 - exp(-elapsed / within)
}
