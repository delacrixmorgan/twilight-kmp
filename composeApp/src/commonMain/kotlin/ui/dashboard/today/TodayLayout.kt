package ui.dashboard.today

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

sealed interface TodayLayout {
    /** Narrow window: locations and wheel side by side, as on a portrait phone. */
    data object Compact : TodayLayout

    /** Medium/expanded width. [isHeightCompact] is true for landscape phones. */
    data class Wide(val isHeightCompact: Boolean) : TodayLayout

    /** Half-opened foldable with a vertical hinge. Panes are split exactly at the hinge. */
    data class Book(val startPaneWidth: Dp, val hingeWidth: Dp) : TodayLayout

    /** Half-opened foldable with a horizontal hinge. Panes are split exactly at the hinge. */
    data class Tabletop(val topPaneHeight: Dp, val hingeHeight: Dp) : TodayLayout
}

/** Platform-independent hinge description, in window pixels. */
data class HingeRect(
    val bounds: Rect,
    val isVertical: Boolean,
    val isSeparating: Boolean,
)

internal const val WIDE_MIN_WIDTH_DP = 600F
internal const val NON_COMPACT_MIN_HEIGHT_DP = 480F

/**
 * Pure layout resolution so it can be unit tested without the Compose runtime.
 *
 * @param widthDp window width in dp.
 * @param heightDp window height in dp.
 * @param isTabletop whether the device reports a tabletop posture.
 * @param hinges hinges reported for the window, bounds in window pixels.
 * @param rootBoundsInWindow bounds of the TodayScreen content in window pixels, or null if not measured yet.
 * @param density pixels per dp.
 *
 * Priority: Book > Tabletop > Wide > Compact. Hinges that don't split the TodayScreen
 * content (e.g. multi-window or non-separating) are ignored.
 * Assumes LTR layout (the app declares supportsRtl=false).
 */
fun resolveTodayLayout(
    widthDp: Float,
    heightDp: Float,
    isTabletop: Boolean,
    hinges: List<HingeRect>,
    rootBoundsInWindow: Rect?,
    density: Float,
): TodayLayout {
    if (rootBoundsInWindow != null && density > 0F) {
        val separating = hinges.filter { it.isSeparating }

        separating.firstOrNull { it.isVertical }?.let { hinge ->
            val hingeStart = hinge.bounds.left.coerceAtLeast(rootBoundsInWindow.left)
            val hingeEnd = hinge.bounds.right.coerceAtMost(rootBoundsInWindow.right)
            if (hingeStart > rootBoundsInWindow.left && hingeEnd < rootBoundsInWindow.right && hingeEnd >= hingeStart) {
                return TodayLayout.Book(
                    startPaneWidth = ((hingeStart - rootBoundsInWindow.left) / density).dp,
                    hingeWidth = ((hingeEnd - hingeStart) / density).dp,
                )
            }
        }

        if (isTabletop) {
            separating.firstOrNull { !it.isVertical }?.let { hinge ->
                val hingeTop = hinge.bounds.top.coerceAtLeast(rootBoundsInWindow.top)
                val hingeBottom = hinge.bounds.bottom.coerceAtMost(rootBoundsInWindow.bottom)
                if (hingeTop > rootBoundsInWindow.top && hingeBottom < rootBoundsInWindow.bottom && hingeBottom >= hingeTop) {
                    return TodayLayout.Tabletop(
                        topPaneHeight = ((hingeTop - rootBoundsInWindow.top) / density).dp,
                        hingeHeight = ((hingeBottom - hingeTop) / density).dp,
                    )
                }
            }
        }
    }

    return if (widthDp >= WIDE_MIN_WIDTH_DP) {
        TodayLayout.Wide(isHeightCompact = heightDp < NON_COMPACT_MIN_HEIGHT_DP)
    } else {
        TodayLayout.Compact
    }
}

@Composable
fun rememberTodayLayout(rootBoundsInWindow: Rect?): TodayLayout {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val density = LocalDensity.current.density
    val windowSizeClass = adaptiveInfo.windowSizeClass
    val posture = adaptiveInfo.windowPosture

    // Size classes only expose breakpoint buckets, which are exactly the thresholds used here.
    val widthDp = if (windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) WIDE_MIN_WIDTH_DP else 0F
    val heightDp = if (windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)) NON_COMPACT_MIN_HEIGHT_DP else 0F
    val hinges = posture.hingeList.map { HingeRect(bounds = it.bounds, isVertical = it.isVertical, isSeparating = it.isSeparating) }

    return remember(widthDp, heightDp, posture.isTabletop, hinges, rootBoundsInWindow, density) {
        resolveTodayLayout(
            widthDp = widthDp,
            heightDp = heightDp,
            isTabletop = posture.isTabletop,
            hinges = hinges,
            rootBoundsInWindow = rootBoundsInWindow,
            density = density,
        )
    }
}
