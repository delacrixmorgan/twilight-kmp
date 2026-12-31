package ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowFoldTest {

    /** An open iPhone Duo at density 2, with its bar on the right left out. */
    private val duo = Rect(0f, 0f, 1734f, 1338f)

    private fun fold(left: Float, right: Float, isVertical: Boolean = true) =
        listOf(HingeRect(Rect(left, 0f, right, 1338f), isVertical, isSeparating = false))

    @Test
    fun `Given a fold that lies flat When finding it Then it still counts`() =
        assertEquals(VerticalFold(455.5.dp, 495.5.dp), verticalFold(fold(911f, 991f), duo, density = 2f))

    @Test
    fun `Given a bar on the left When finding the fold Then it is measured from after that`() =
        assertEquals(VerticalFold(400.dp, 440.dp), verticalFold(fold(911f, 991f), Rect(111f, 0f, 1902f, 1338f), density = 2f))

    @Test
    fun `Given a fold across or outside the window When finding it Then there is none`() {
        assertNull(verticalFold(fold(911f, 991f, isVertical = false), duo, density = 2f))
        assertNull(verticalFold(fold(1734f, 1800f), duo, density = 2f))
        assertNull(verticalFold(fold(911f, 991f), bounds = null, density = 2f))
        assertNull(verticalFold(emptyList(), duo, density = 2f))
    }

    @Test
    fun `Given a phone When filling something in Then it has the full width`() =
        assertEquals(PaddingValues(), formMargins(390.dp, fold = null))

    @Test
    fun `Given a wide screen When filling something in Then it stays together at the left`() =
        assertEquals(PaddingValues(start = 12.dp, end = 508.dp), formMargins(1000.dp, fold = null))

    @Test
    fun `Given a fold When filling something in Then it stops there`() =
        assertEquals(PaddingValues(start = 12.dp, end = 400.dp), formMargins(800.dp, VerticalFold(400.dp, 400.dp)))
}
