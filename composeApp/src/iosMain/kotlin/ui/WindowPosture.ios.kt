package ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity

/** Where the screen folds, on an iPhone that does. Swift keeps this up to date, see `FoldReader`. */
object ScreenFold {
    /** In points, from the top left of the app. */
    internal var fold by mutableStateOf<Fold?>(null)
        private set

    fun update(x: Double, y: Double, width: Double, height: Double, isBent: Boolean) {
        fold = Fold(Rect(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat()), isBent)
    }

    fun clear() {
        fold = null
    }
}

/** @param isBent whether the phone is half folded, and not open flat */
internal data class Fold(val bounds: Rect, val isBent: Boolean)

@Composable
actual fun windowPosture(): WindowPosture {
    val (bounds, isBent) = ScreenFold.fold ?: return WindowPosture()
    val density = LocalDensity.current.density
    val isVertical = bounds.height > bounds.width
    return WindowPosture(
        isTabletop = isBent && !isVertical,
        hinges = listOf(
            HingeRect(
                bounds = Rect(bounds.topLeft * density, bounds.size * density),
                isVertical = isVertical,
                isSeparating = isBent,
            )
        ),
    )
}
