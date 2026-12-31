package ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.absoluteValue
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MINUTES_IN_DAY = 24 * 60
private const val READABLE = 4.5f

private val DarkText = Color(0xFF1C1C22)
private val LightText = Color(0xFFF3EFE9)
private val DarkBackground = Color(0xFF10121B)

/** Colours at minutes of the day, mixed in a straight line between them. */
private class Stops(private vararg val stops: Pair<Int, Color>) {
    fun at(minuteOfDay: Int): Color {
        require(minuteOfDay in 0 until MINUTES_IN_DAY) { "Not a minute of the day: $minuteOfDay" }
        val index = stops.indexOfLast { (minute) -> minute <= minuteOfDay }
        val (start, from) = stops[index]
        // The night runs on from the last stop to the end of the day.
        val (end, to) = stops.getOrNull(index + 1) ?: return from
        return mixChannels(from, to, (minuteOfDay - start).toFloat() / (end - start))
    }
}

private val Marigold = Stops(
    0 to Color(0xFF1D2340),
    300 to Color(0xFF1D2340),
    360 to Color(0xFF2A2F4C),
    375 to Color(0xFFD98A72),
    435 to Color(0xFFF3B184),
    540 to Color(0xFFF8D795),
    720 to Color(0xFFF5CF5F),
    930 to Color(0xFFF5CA58),
    1050 to Color(0xFFF3A850),
    1125 to Color(0xFFEA8554),
    1245 to Color(0xFFD6705A),
    1260 to Color(0xFF2A2F4C),
    1380 to Color(0xFF1D2340),
)

private val DarkAccent = Stops(
    0 to Color(0xFF969DCC),
    360 to Color(0xFF969DCC),
    375 to Color(0xFFEFA58A),
    435 to Color(0xFFF3B184),
    540 to Color(0xFFF8D795),
    720 to Color(0xFFF5CF5F),
    930 to Color(0xFFF5CA58),
    1050 to Color(0xFFF3A850),
    1125 to Color(0xFFEF9063),
    1245 to Color(0xFFE58372),
    1260 to Color(0xFF969DCC),
)

/** The background in the light theme. */
fun marigold(minuteOfDay: Int): Color = Marigold.at(minuteOfDay)

/** The daylight colour in the dark theme, where the background never changes. */
fun darkAccent(minuteOfDay: Int): Color = DarkAccent.at(minuteOfDay)

/**
 * The minute whose colour a home screen widget has at [minuteOfDay].
 *
 * Between coral and navy lies plum. The app passes it in minutes, but a widget could be stuck on it
 * until its next refresh, so it goes from one straight to the other when the change is over.
 */
fun widgetMinute(minuteOfDay: Int): Int = QuickChanges.firstOrNull { minuteOfDay in it }?.first ?: minuteOfDay

private val QuickChanges = listOf(360..<375, 1245..<1260)

/** Whether a widget with the colours of minute [shown] needs new ones at minute [other], in either theme. */
fun isNewWidgetColor(shown: Int, other: Int): Boolean {
    val from = widgetMinute(shown)
    val to = widgetMinute(other)
    return marigold(from).isVisiblyOtherThan(marigold(to)) || darkAccent(from).isVisiblyOtherThan(darkAccent(to))
}

/** Smaller steps than this can't be seen, and aren't worth waking a widget for. */
private const val VISIBLE_STEP = 6f / 255

private fun Color.isVisiblyOtherThan(other: Color) =
    listOf(red - other.red, green - other.green, blue - other.blue).any { it.absoluteValue >= VISIBLE_STEP }

/** Mixes red, green and blue directly. Compose's `lerp` mixes in Oklab, which gives other colours. */
fun mixChannels(from: Color, to: Color, share: Float): Color = Channels(from).towards(Channels(to), share).toColor()

/** WCAG contrast, from 1 to 21. */
fun contrast(one: Color, other: Color): Float {
    val a = one.luminance() + 0.05f
    val b = other.luminance() + 0.05f
    return max(a, b) / min(a, b)
}

/** The one text colour for a background: black or white only when the usual pair is too weak on it. */
fun textColorOn(background: Color): Color {
    val usual = strongerOn(background, DarkText, LightText)
    return if (contrast(usual, background) >= READABLE) usual else strongerOn(background, Color.Black, Color.White)
}

private fun strongerOn(background: Color, one: Color, other: Color) =
    if (contrast(one, background) >= contrast(other, background)) one else other

/** Text that's fainter than the rest: where its opacity starts, and the contrast it must still reach. */
enum class Faded(val startsAt: Float, val mustReach: Float) {
    AsleepName(0.74f, READABLE),
    AsleepTime(0.55f, 3f),
    Hint(0.68f, READABLE),
    NotChosen(0.74f, READABLE),
    Country(0.80f, READABLE),
}

/** The starting opacity, or the first one above it that's still readable. */
fun Faded.opacity(text: Color, background: Color): Float {
    var percent = (startsAt * 100).roundToInt()
    while (percent < 100 && contrast(mixChannels(background, text, percent / 100f), background) < mustReach) percent++
    return percent / 100f
}

data class TwilightColors(
    val background: Color,
    val text: Color,
    /** Your own time, the ruler's marker and its thick ticks. */
    val accent: Color,
    val button: Color,
    val buttonLabel: Color,
) {
    val hasDarkText: Boolean get() = text.luminance() < 0.5f
}

/** [background] can trail behind the time in the light theme, see [TrailingBackground]. */
fun lightColors(background: Color): TwilightColors {
    val text = textColorOn(background)
    return TwilightColors(background = background, text = text, accent = text, button = text, buttonLabel = background)
}

fun darkColors(minuteOfDay: Int): TwilightColors {
    val accent = darkAccent(minuteOfDay)
    return TwilightColors(
        background = DarkBackground,
        text = LightText,
        accent = accent,
        button = accent,
        buttonLabel = DarkBackground,
    )
}

/**
 * The no-flashing rule. One flick of the ruler crosses three days, and a whole screen going yellow,
 * navy, yellow several times a second can harm people with photosensitive epilepsy. So in the light
 * theme the background follows a moment behind, and only crosses between day and night once the time
 * has stayed on the other side for a while.
 *
 * Start with [at], then call [next] on every frame until it [isSettled].
 */
class TrailingBackground private constructor(
    private val shown: Channels,
    private val goal: Color,
    private val crossedAt: Long?,
    private val frameAt: Long,
) {
    val color: Color get() = shown.toColor()

    /** With the ruler at rest, nothing changes any more until the time does. */
    val isSettled: Boolean get() = crossedAt == null && color == goal

    /**
     * @param nowMillis any clock that only goes forwards
     * @param isMoving whether the ruler is being dragged, flung or is gliding
     * @param animationsOff the colour then changes only once the ruler has stopped
     */
    fun next(minuteOfDay: Int, nowMillis: Long, isMoving: Boolean, animationsOff: Boolean = false): TrailingBackground {
        val wanted = marigold(minuteOfDay)
        val isOtherSide = isNight(wanted) != isNight(goal)
        val crossedAt = if (isOtherSide) crossedAt ?: nowMillis else null
        val mayCross = crossedAt == null || nowMillis - crossedAt >= CROSSING_WAIT_MILLIS
        val newGoal = if (mayCross && !(animationsOff && isMoving)) wanted else goal

        // A slow frame moves the colour no further than a few normal ones would.
        val elapsed = (nowMillis - frameAt).coerceIn(0, LONGEST_FRAME_MILLIS)
        val closer = shown.towards(Channels(newGoal), 1 - exp(-elapsed / TRAIL_MILLIS))
        return TrailingBackground(
            shown = if (closer.isNextTo(Channels(newGoal))) Channels(newGoal) else closer,
            goal = newGoal,
            crossedAt = crossedAt.takeIf { newGoal != wanted },
            frameAt = nowMillis,
        )
    }

    companion object {
        /** In this time the colour covers about two thirds of what's left. */
        private const val TRAIL_MILLIS = 200f
        private const val CROSSING_WAIT_MILLIS = 400L
        private const val LONGEST_FRAME_MILLIS = 64L

        fun at(minuteOfDay: Int, nowMillis: Long): TrailingBackground {
            val color = marigold(minuteOfDay)
            return TrailingBackground(Channels(color), color, crossedAt = null, frameAt = nowMillis)
        }

        private fun isNight(background: Color) = !lightColors(background).hasDarkText
    }
}

/** Red, green and blue from 0 to 1. [Color] rounds them to 256 steps, which would stall a slow change. */
private class Channels(val red: Float, val green: Float, val blue: Float) {
    constructor(color: Color) : this(color.red, color.green, color.blue)

    fun towards(other: Channels, share: Float) = Channels(
        red + (other.red - red) * share,
        green + (other.green - green) * share,
        blue + (other.blue - blue) * share,
    )

    fun isNextTo(other: Channels) = listOf(red - other.red, green - other.green, blue - other.blue)
        .all { it in -ONE_STEP..ONE_STEP }

    fun toColor() = Color(red, green, blue)

    private companion object {
        const val ONE_STEP = 1f / 255
    }
}
