package ui.dashboard.today

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import ui.HingeRect
import kotlin.test.Test
import kotlin.test.assertEquals

class TodayLayoutTest {

    private val density = 2F

    // Root covering a 1000x800dp window at density 2 (px).
    private val fullRoot = Rect(0F, 0F, 2000F, 1600F)

    private fun verticalHinge(leftPx: Float, widthPx: Float = 0F, isSeparating: Boolean = true) =
        HingeRect(Rect(leftPx, 0F, leftPx + widthPx, 1600F), isVertical = true, isSeparating = isSeparating)

    private fun horizontalHinge(topPx: Float, heightPx: Float = 0F, isSeparating: Boolean = true) =
        HingeRect(Rect(0F, topPx, 2000F, topPx + heightPx), isVertical = false, isSeparating = isSeparating)

    private fun resolve(
        widthDp: Float = 1000F,
        heightDp: Float = 800F,
        isTabletop: Boolean = false,
        hinges: List<HingeRect> = emptyList(),
        root: Rect? = fullRoot,
    ) = resolveTodayLayout(widthDp, heightDp, isTabletop, hinges, root, density)

    @Test
    fun compactPortrait_isCompact() {
        assertEquals(TodayLayout.Compact, resolve(widthDp = 411F, heightDp = 891F))
    }

    @Test
    fun landscapePhone_isWideWithCompactHeight() {
        assertEquals(TodayLayout.Wide(isHeightCompact = true), resolve(widthDp = 800F, heightDp = 360F))
    }

    @Test
    fun tablet_isWide() {
        assertEquals(TodayLayout.Wide(isHeightCompact = false), resolve(widthDp = 1000F, heightDp = 800F))
    }

    @Test
    fun verticalSeparatingHinge_isBook() {
        val layout = resolve(hinges = listOf(verticalHinge(leftPx = 1000F, widthPx = 40F)))
        assertEquals(TodayLayout.Book(startPaneWidth = 500.dp, hingeWidth = 20.dp), layout)
    }

    @Test
    fun verticalSeparatingHinge_withRailOffset_isBookRelativeToRoot() {
        // 80dp rail on the start side pushes the content root right by 160px.
        val root = Rect(160F, 0F, 2000F, 1600F)
        val layout = resolve(hinges = listOf(verticalHinge(leftPx = 1000F)), root = root)
        assertEquals(TodayLayout.Book(startPaneWidth = 420.dp, hingeWidth = 0.dp), layout)
    }

    @Test
    fun tabletopWithHorizontalHinge_isTabletop() {
        val layout = resolve(isTabletop = true, hinges = listOf(horizontalHinge(topPx = 800F, heightPx = 20F)))
        assertEquals(TodayLayout.Tabletop(topPaneHeight = 400.dp, hingeHeight = 10.dp), layout)
    }

    @Test
    fun tabletopWithHorizontalHinge_withTopInset_isRelativeToRoot() {
        val root = Rect(0F, 100F, 2000F, 1600F)
        val layout = resolve(isTabletop = true, hinges = listOf(horizontalHinge(topPx = 800F)), root = root)
        assertEquals(TodayLayout.Tabletop(topPaneHeight = 350.dp, hingeHeight = 0.dp), layout)
    }

    @Test
    fun horizontalHingeWithoutTabletopPosture_fallsBackToWidth() {
        val layout = resolve(isTabletop = false, hinges = listOf(horizontalHinge(topPx = 800F)))
        assertEquals(TodayLayout.Wide(isHeightCompact = false), layout)
    }

    @Test
    fun hingeOutsideRoot_fallsBackToWidth() {
        // Multi-window: TodayScreen only occupies the right half, hinge sits on its left edge or beyond.
        val root = Rect(1100F, 0F, 2000F, 1600F)
        val layout = resolve(widthDp = 450F, hinges = listOf(verticalHinge(leftPx = 1000F, widthPx = 40F)), root = root)
        assertEquals(TodayLayout.Compact, layout)
    }

    @Test
    fun nonSeparatingHinge_isIgnored() {
        val layout = resolve(hinges = listOf(verticalHinge(leftPx = 1000F, isSeparating = false)))
        assertEquals(TodayLayout.Wide(isHeightCompact = false), layout)
    }

    @Test
    fun unmeasuredRoot_fallsBackToWidth() {
        val layout = resolve(hinges = listOf(verticalHinge(leftPx = 1000F)), root = null)
        assertEquals(TodayLayout.Wide(isHeightCompact = false), layout)
    }

    @Test
    fun bookTakesPriorityOverTabletop() {
        val layout = resolve(
            isTabletop = true,
            hinges = listOf(horizontalHinge(topPx = 800F), verticalHinge(leftPx = 1000F)),
        )
        assertEquals(TodayLayout.Book(startPaneWidth = 500.dp, hingeWidth = 0.dp), layout)
    }
}
