package ui.dashboard.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import data.daylight.HalfOfDay
import ui.component.Edge
import ui.theme.twilightTextStyle

private const val PHONE_TIME = 72
private const val LARGEST_TIME = 132

/** Hardly bigger than on a phone isn't worth the larger header. */
private const val SMALLEST_LARGE_TIME = 84

/** From here on, your time leaves other people's enough height to be larger too. */
private const val PEOPLE_GROW_FROM = 108

/** With your time at 132 on a screen 720 high, the list still has more than half of what's left. */
private const val TIME_SHARE_OF_HEIGHT = LARGEST_TIME / 720f

/** A column narrower than this can't hold "6:05 pm" with a GMT offset. Larger text needs more. */
private const val NARROWEST_COLUMN = 180
private const val ROOMY_COLUMN = 280

/** How big things are on Today, in sp for text. [Phone] everywhere it's drawn for, and larger where there's room. */
internal data class TodaySizes(
    val time: Int,
    val people: Int,
    val rowHeight: Dp,
    /** Where text starts, from the left. */
    val edge: Dp,
    /** Between the start of a column and its text. */
    val columnEdge: Dp,
) {
    val isLarge get() = time > PHONE_TIME

    /** The big digits have some space of their own on the left, so they start a little before the rest. */
    val timeEdge: Dp get() = edge - 3.dp * (time.toFloat() / PHONE_TIME)

    /** What puts "am" or "pm" level with the top of the digits. */
    val halfTop: Dp get() = 11.dp + 18.dp * ((time - PHONE_TIME).toFloat() / (LARGEST_TIME - PHONE_TIME))

    companion object {
        val Phone = TodaySizes(time = PHONE_TIME, people = 50, rowHeight = 92.dp, edge = Edge, columnEdge = Edge)
    }
}

/**
 * @param width what your time has to stay within, in dp
 * @param mostHeight how tall your time may be, in dp
 * @param timeWidth how wide the widest time gets for each sp, with "pm" on the 12-hour clock
 */
internal fun todaySizes(width: Float, mostHeight: Float, timeWidth: Float): TodaySizes {
    val edge = 40.dp
    val time = minOf(LARGEST_TIME.toFloat(), mostHeight, (width - edge.value) / timeWidth).toInt()
    if (time < SMALLEST_LARGE_TIME) return TodaySizes.Phone
    val isPeopleLarge = time >= PEOPLE_GROW_FROM
    return TodaySizes(
        time = time,
        people = if (isPeopleLarge) 60 else TodaySizes.Phone.people,
        rowHeight = if (isPeopleLarge) 112.dp else TodaySizes.Phone.rowHeight,
        edge = edge,
        columnEdge = 24.dp,
    )
}

/** For a header with the list under it, on a screen or half of one this [height]. */
internal fun mostTimeHeight(height: Dp): Float = height.value * TIME_SHARE_OF_HEIGHT

/** @see todaySizes */
@Composable
internal fun rememberTodaySizes(width: Dp, mostHeight: Float, is24Hour: Boolean): TodaySizes {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val timeStyle = yourTimeStyle(LARGEST_TIME)
    val halfStyle = twilightTextStyle(16, FontWeight.Medium)
    return remember(width, mostHeight, is24Hour, timeStyle, halfStyle, density) {
        with(density) {
            val digits = textMeasurer.measure("00:00", timeStyle, softWrap = false).size.width.toDp()
            val half = if (is24Hour) 0.dp else {
                HalfGap + textMeasurer.measure(HalfOfDay.Pm.label, halfStyle, softWrap = false).size.width.toDp()
            }
            todaySizes((width - half).value, mostHeight, timeWidth = digits.value / LARGEST_TIME)
        }
    }
}

/**
 * Where the second half of the list starts without a fold to keep clear, or null for a list so wide that equal
 * columns look better. Two columns start where they would with a fold in the middle.
 */
internal fun middleWithoutFold(half: Dp, listWidth: Dp, textScale: Float): Dp? =
    half.takeIf { listWidth < (ROOMY_COLUMN * textScale * 3).dp }

/**
 * How wide each column of people is, all in the same unit.
 *
 * @param middle where the right half starts. There are as many columns before it as after it, so nobody's
 * time is on the fold. Null if there's nothing to keep clear.
 * @param dp how much one dp is
 * @param textScale how much larger than normal names are
 */
internal fun columnWidths(width: Int, middle: Int?, dp: Float = 1f, textScale: Float = 1f): List<Int> {
    fun split(width: Int, count: Int) = List(count) { width / count }

    val roomy = ROOMY_COLUMN * dp * textScale
    if (middle == null) return split(width, (width / roomy).toInt().coerceAtLeast(1))
    val narrowest = minOf(middle, width - middle)
    if (narrowest < NARROWEST_COLUMN * dp * textScale) return listOf(width)
    val inEachHalf = (narrowest / roomy).toInt().coerceAtLeast(1)
    return split(middle, inEachHalf) + split(width - middle, inEachHalf)
}
