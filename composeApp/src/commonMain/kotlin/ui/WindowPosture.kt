package ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect

/** How a device that folds is held. Everything else has no [hinges]. */
data class WindowPosture(
    /** Half folded, with one half flat on the table. */
    val isTabletop: Boolean = false,
    val hinges: List<HingeRect> = emptyList(),
)

/** Platform-independent hinge description, in window pixels. */
data class HingeRect(
    val bounds: Rect,
    val isVertical: Boolean,
    /** Half folded. Open flat, it's only a crease. */
    val isSeparating: Boolean,
)

@Composable
expect fun windowPosture(): WindowPosture
