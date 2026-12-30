package ui.dashboard.today

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BottomLayoutTest {

    /** With the widths of "Everyone", "Back to now", the hint and "Awake Wed 19:30–20:30" in our font. */
    private fun at(textPercent: Int, width: Float = 390f, who: Float = 73f, hint: Float = 192f): BottomLayout {
        val scale = textPercent / 100f
        val iconTouchSize = (24 * scale).coerceIn(24f, 32f) + 16
        val icons = maxOf(iconTouchSize, 44f) * 3 + (48 - maxOf(iconTouchSize, 44f)) * 2 + 18
        val lines = if (180 * scale > width - 28 - 8 - icons) 2 else 1
        return bottomLayout(
            width = width,
            who = who * scale,
            button = 88 * scale.coerceAtMost(1.5f) + 36,
            hint = hint * scale,
            sharedHeight = 17 * 1.2f * scale * lines,
        )
    }

    @Test
    fun `Given normal text When arranging Then both lines are beside the icons`() {
        assertFalse(at(100).isStacked)
        assertFalse(at(100, width = 360f).isStacked, "Two lines still fit")
    }

    @Test
    fun `Given text at 130 percent When arranging Then both lines go above the icons`() = assertTrue(at(130).isStacked)

    @Test
    fun `Given text at 200 percent When arranging Then both lines go above the icons`() = assertTrue(at(200).isStacked)

    @Test
    fun `Given a long name When the button does not fit beside it Then both lines go above the icons`() =
        assertTrue(at(100, who = 220f).isStacked)

    @Test
    fun `Given who counts is short When there is room Then the hint goes under the ruler`() {
        assertTrue(at(100, who = 103f).isHintBeside)
        assertFalse(at(100, who = 170f).isHintBeside)
        assertFalse(at(200).isHintBeside)
    }
}
