package ui.component

import data.daylight.HalfOfDay
import data.daylight.Stretch
import data.daylight.halfOfDay
import data.daylight.toText
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.time.Instant

// How the ruler looks at any position and speed. Lengths are in dp, moments in minutes since 1970,
// and minutes of the day in local time.

internal const val RESTING_SCALE = 0.5f

/** For a short ruler: about ten hours each way in the space above "Who's it for?". */
internal const val ZOOMED_OUT_SCALE = 0.155f
private const val FASTEST_SCALE = 0.34f
private const val SLOWEST_SCALE = 5.5f
private const val FAST = 0.62f
private const val SLOW = 0.07f

private val TickSteps = intArrayOf(1, 5, 10, 15, 30, 60)
private const val TICKS_APART = 4.6f
private val LabelSteps = intArrayOf(5, 10, 15, 60, 180, 360)
private const val LABELS_APART = 50f

private const val HOUR = 60
private const val DAY = 24 * HOUR
private const val LONGEST_TICK = 28f
private const val HALF_HOUR_SHARE = 0.74f
private const val QUARTER_HOUR_SHARE = 0.56f
private const val OTHER_SHARE = 0.4f
private const val MINUTES_SHOW_FROM_SCALE = 2f
private const val TICK_OPACITY = 0.72f

/** Labels stay this far from the marker, so its line never runs through one. */
private const val CLEAR_OF_MARKER = 16f
private const val CLEAR_OF_NOW = 15f
private const val NOW_FROM_EDGE = 8f

internal fun Instant.toEpochMinutes(): Long = epochSeconds.floorDiv(60)
internal fun epochMinutes(minutes: Long): Instant = Instant.fromEpochSeconds(minutes * 60)

/** The gears: how many dp a minute takes at a finger [speed] in dp per millisecond. */
internal fun scaleAt(speed: Float): Float {
    val share = ((speed - SLOW) / (FAST - SLOW)).coerceIn(0f, 1f)
    return exp(ln(SLOWEST_SCALE) + (ln(FASTEST_SCALE) - ln(SLOWEST_SCALE)) * share)
}

internal fun tickStep(scale: Float): Int = TickSteps.firstOrNull { it * scale >= TICKS_APART } ?: TickSteps.last()

internal fun labelStep(scale: Float): Int = LabelSteps.firstOrNull { it * scale >= LABELS_APART } ?: LabelSteps.last()

/** Ticks and labels fade towards both ends of a ruler this [height]. */
internal fun edgeFade(y: Float, height: Float): Float {
    // There may be nothing left of it above "Who's it for?".
    if (height <= 0f) return 0f
    val share = (abs(y - height / 2) / (height / 2)).coerceAtMost(1f)
    return 1 - share * share * share * share
}

internal fun tickLength(minuteOfDay: Int, scale: Float, isShared: Boolean): Float {
    val share = when {
        minuteOfDay % HOUR == 0 -> 1f
        minuteOfDay % 30 == 0 -> HALF_HOUR_SHARE
        minuteOfDay % 15 == 0 -> QUARTER_HOUR_SHARE
        // With every minute drawn, fives need to stand out too.
        scale > MINUTES_SHOW_FROM_SCALE && minuteOfDay % 5 == 0 -> QUARTER_HOUR_SHARE
        else -> OTHER_SHARE
    }
    return LONGEST_TICK * if (isShared) share.coerceAtLeast(HALF_HOUR_SHARE) else share
}

/** "6:00" and "6:15", or "6 am" and "6:15" on the 12-hour clock. */
internal fun labelText(minuteOfDay: Int, is24Hour: Boolean): String {
    val time = LocalTime(minuteOfDay / HOUR, minuteOfDay % HOUR)
    val text = time.toText(is24Hour)
    return when {
        is24Hour || time.minute != 0 -> text.digits
        else -> "${text.digits.substringBefore(':')} ${time.halfOfDay.label}"
    }
}

/** The widest a label gets at rest. */
internal fun widestLabel(is24Hour: Boolean) = if (is24Hour) "00:00" else "12 ${HalfOfDay.Pm.label}"

/** Local time over a part of the ruler. A new one starts wherever the clocks change. */
internal data class LocalSpan(val from: Long, val until: Long, val offsetMinutes: Int)

internal fun localSpans(zone: TimeZone, from: Long, until: Long): List<LocalSpan> {
    fun offsetAt(minute: Long) = zone.offsetAt(epochMinutes(minute)).totalSeconds / 60

    val spans = mutableListOf<LocalSpan>()
    var start = from
    while (start < until) {
        val offset = offsetAt(start)
        // Hour by hour is enough to notice a change, and then minute by minute to place it.
        var end = start
        while (end < until && offsetAt(end) == offset) end += HOUR
        if (end >= until && offsetAt(until) == offset) {
            end = until
        } else {
            end = (end - HOUR + 1..minOf(end, until)).first { offsetAt(it) != offset }
        }
        spans += LocalSpan(start, end, offset)
        start = end
    }
    return spans
}

/** When everyone who counts is awake, as whole minutes: quick enough to ask for each tick. */
internal class SharedMinutes(stretches: List<Stretch>) {
    private val ranges = stretches.map { stretch ->
        if (stretch.isEndless) LongRange(Long.MIN_VALUE, Long.MAX_VALUE)
        else stretch.start.toEpochMinutes()..<stretch.end.toEpochMinutes()
    }

    operator fun contains(minute: Long) = ranges.any { minute in it }
}

internal data class RulerTick(val y: Float, val length: Float, val isShared: Boolean, val opacity: Float)

/** @param minuteOfDay null for "Now" */
internal data class RulerLabel(val y: Float, val minuteOfDay: Int?, val opacity: Float)

/** @param position the moment at the marker, halfway down */
internal fun rulerTicks(
    position: Double,
    scale: Float,
    height: Float,
    spans: List<LocalSpan>,
    shared: SharedMinutes,
): List<RulerTick> = buildList {
    val step = tickStep(scale)
    forEachStep(position, scale, height, spans, step) { minute, minuteOfDay, y ->
        val isShared = minute in shared
        val fade = edgeFade(y, height)
        add(RulerTick(y, tickLength(minuteOfDay, scale, isShared), isShared, if (isShared) fade else fade * TICK_OPACITY))
    }
}

/**
 * @param now null while the ruler is at the present, when the marker already shows it
 * @param textScale makes room for larger labels
 */
internal fun rulerLabels(
    position: Double,
    scale: Float,
    height: Float,
    spans: List<LocalSpan>,
    now: Long?,
    textScale: Float = 1f,
): List<RulerLabel> = buildList {
    val middle = height / 2
    val fromMarker = CLEAR_OF_MARKER * textScale
    val nowY = now?.let { middle + ((it - position) * scale).toFloat() }
        ?.takeIf { abs(it - middle) > fromMarker && abs(it - middle) < middle - NOW_FROM_EDGE }

    forEachStep(position, scale, height, spans, labelStep(scale)) { _, minuteOfDay, y ->
        val isClear = abs(y - middle) > fromMarker && (nowY == null || abs(y - nowY) >= CLEAR_OF_NOW * textScale)
        if (isClear) add(RulerLabel(y, minuteOfDay, edgeFade(y, height)))
    }
    if (nowY != null) add(RulerLabel(nowY, minuteOfDay = null, opacity = 1f))
}

/** Every moment on the ruler whose local time is a multiple of [step]. */
private inline fun forEachStep(
    position: Double,
    scale: Float,
    height: Float,
    spans: List<LocalSpan>,
    step: Int,
    action: (minute: Long, minuteOfDay: Int, y: Float) -> Unit,
) {
    val reach = height / 2 / scale
    val first = ceil(position - reach).toLong()
    val last = floor(position + reach).toLong()
    for (span in spans) {
        val end = minOf(last + 1, span.until)
        var local = maxOf(first, span.from) + span.offsetMinutes
        local += (-local).mod(step)
        while (local - span.offsetMinutes < end) {
            val minute = local - span.offsetMinutes
            action(minute, local.mod(DAY), height / 2 + ((minute - position) * scale).toFloat())
            local += step
        }
    }
}
