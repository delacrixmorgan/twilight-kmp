package ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ui.component.Edge

/** A fold from top to bottom, open flat or not, measured from the left of what it runs through. */
data class VerticalFold(val start: Dp, val end: Dp)

/** @param bounds what it should run through, in window pixels. Null if it isn't measured yet. */
fun verticalFold(hinges: List<HingeRect>, bounds: Rect?, density: Float): VerticalFold? {
    if (bounds == null || density <= 0f) return null
    val fold = hinges.firstOrNull { it.isVertical }?.bounds ?: return null
    if (fold.left <= bounds.left || fold.right >= bounds.right) return null
    return VerticalFold(((fold.left - bounds.left) / density).dp, ((fold.right - bounds.left) / density).dp)
}

private val WidestForm = 480.dp
private val WideFrom = 600.dp
private val WideEdge = 40.dp

/**
 * What a screen to fill in leaves free at the sides. On a wide one it stays together at the left, under
 * where your time is on Today, and doesn't reach the fold.
 *
 * @param width of the screen, inside the system bars
 */
internal fun formMargins(width: Dp, fold: VerticalFold?): PaddingValues {
    if (width < WideFrom) return PaddingValues()
    val start = WideEdge - Edge
    val formWidth = minOf(WidestForm, width - start, (fold?.start ?: width) - start)
    return PaddingValues(start = start, end = width - start - formWidth)
}

/** @see formMargins */
@Composable
internal fun formMargins(width: Dp): PaddingValues {
    val density = LocalDensity.current
    // The screen starts after whatever the system has on the left.
    val left = WindowInsets.systemBars.union(WindowInsets.displayCutout).getLeft(density, LayoutDirection.Ltr).toFloat()
    val hinges = windowPosture().hinges
    val bounds = Rect(left, 0f, left + with(density) { width.toPx() }, Float.MAX_VALUE)
    return formMargins(width, verticalFold(hinges, bounds, density.density))
}
