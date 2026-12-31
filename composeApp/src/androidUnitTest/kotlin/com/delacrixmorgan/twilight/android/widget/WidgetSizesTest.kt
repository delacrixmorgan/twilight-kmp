package com.delacrixmorgan.twilight.android.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** About what Roboto has. */
private const val WIDTH_24 = 2.3f
private const val WIDTH_12 = 3f

class WidgetSizesTest {

    private fun sizes(kind: WidgetKind, width: Float, height: Float, timeWidth: Float = WIDTH_24, textScale: Float = 1f) =
        widgetSizes(kind, width, height, timeWidth, textScale)

    private fun WidgetSizes.contentWidth(kind: WidgetKind) = (time * WIDTH_24 + WIDGET_GAP) * kind.columns - WIDGET_GAP

    @Test
    fun `Given the drawn sizes When measured Then they are as drawn`() {
        assertEquals(WidgetSizes(top = 20f, side = 22f, name = 15f, time = 34f), sizes(WidgetKind.Large, 376f, 176f))
        assertEquals(34f, sizes(WidgetKind.Wide, 376f, 100f).time, absoluteTolerance = 2f)
        assertEquals(56f, sizes(WidgetKind.Small, 176f, 176f).time, absoluteTolerance = 1.5f)
    }

    @Test
    fun `Given any size and text size When measured Then no time is cut off`() {
        for (kind in WidgetKind.entries) for (width in 220..700 step 20) for (height in 60..420 step 20) {
            for (timeWidth in listOf(WIDTH_24, WIDTH_12)) for (textScale in listOf(0.85f, 1f, 1.3f, 2f)) {
                val sizes = sizes(kind, width.toFloat(), height.toFloat(), timeWidth, textScale)
                val room = width - sizes.side * 2
                val needed = (sizes.time * timeWidth + WIDGET_GAP) * kind.columns - WIDGET_GAP
                assertTrue(needed <= room + 0.1f, "$kind $width x $height at $textScale: $needed in $room")
            }
        }
    }

    @Test
    fun `Given the smallest each can be resized to When measured Then a time is still easy to read`() {
        assertTrue(sizes(WidgetKind.Large, 250f, 110f, WIDTH_12).time >= 14f)
        assertTrue(sizes(WidgetKind.Wide, 250f, 56f, WIDTH_12).time >= 14f)
        assertTrue(sizes(WidgetKind.Small, 110f, 110f, WIDTH_12).time >= 24f)
    }

    @Test
    fun `Given larger text When measured Then names grow while there is room for them and asleep`() {
        assertEquals(21.6f, sizes(WidgetKind.Small, 176f, 176f, textScale = 2f).name, absoluteTolerance = 0.5f)
        assertEquals(16.5f, sizes(WidgetKind.Small, 133f, 240f, textScale = 2f).name, absoluteTolerance = 0.5f)
        assertEquals(15f * 1.3f, sizes(WidgetKind.Large, 460f, 176f, textScale = 2f).name)
        val narrow = sizes(WidgetKind.Large, 272f, 230f)
        assertEquals(narrow.name, sizes(WidgetKind.Large, 272f, 230f, textScale = 2f).name, absoluteTolerance = 0.5f)
        assertTrue(sizes(WidgetKind.Large, 376f, 200f, textScale = 0.85f).name < 15f)
    }

    @Test
    fun `Given the 12-hour clock When measured Then times are smaller to leave room for the half`() {
        assertTrue(sizes(WidgetKind.Large, 376f, 176f, WIDTH_12).time < sizes(WidgetKind.Large, 376f, 176f).time + 0.1f)
        assertTrue(sizes(WidgetKind.Large, 376f, 176f).contentWidth(WidgetKind.Large) <= 332f)
    }
}
