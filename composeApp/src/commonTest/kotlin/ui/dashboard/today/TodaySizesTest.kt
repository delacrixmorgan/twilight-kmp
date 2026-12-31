package ui.dashboard.today

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TodaySizesTest {

    /** "00:00" in our font, for each sp. */
    private val timeWidth = 2.4f

    private fun at(width: Float, height: Float) = todaySizes(width / 2, mostTimeHeight(height.dp), timeWidth)

    @Test
    fun `Given a screen as in the design When sizing Then it is as drawn`() {
        val sizes = at(800f, 720f)
        assertEquals(132, sizes.time)
        assertEquals(60, sizes.people)
        assertEquals(112.dp, sizes.rowHeight)
        assertEquals(40.dp, sizes.edge)
    }

    @Test
    fun `Given a huge screen When sizing Then your time stops growing`() = assertEquals(132, at(2000f, 1400f).time)

    @Test
    fun `Given a narrow half When sizing Then your time stays before the fold`() {
        val sizes = at(620f, 900f)
        assertTrue(sizes.isLarge)
        assertTrue(sizes.edge.value + sizes.time * timeWidth <= 310)
    }

    @Test
    fun `Given little height When sizing Then the list gets it`() {
        val sizes = at(1000f, 500f)
        assertTrue(sizes.time in 84..95)
        assertEquals(TodaySizes.Phone.people, sizes.people)
    }

    @Test
    fun `Given no room to speak of When sizing Then it is as on a phone`() =
        assertEquals(TodaySizes.Phone, at(1000f, 400f))

    @Test
    fun `Given the design's screen When making columns Then there is one on each side of the fold`() =
        assertEquals(listOf(400, 280), columnWidths(680, middle = 400))

    @Test
    fun `Given a fold that is not in the middle When making columns Then they keep to their own side`() =
        assertEquals(listOf(475, 272), columnWidths(747, middle = 475))

    @Test
    fun `Given a wide window When making columns Then each half has as many`() {
        val columns = columnWidths(1320, middle = 720)
        assertEquals(4, columns.size)
        assertEquals(720, columns[0] + columns[1])
    }

    @Test
    fun `Given no fold When there's room for three columns Then they don't have to start in the middle`() {
        assertEquals(400.dp, middleWithoutFold(half = 400.dp, listWidth = 680.dp, textScale = 1f))
        assertEquals(null, middleWithoutFold(half = 720.dp, listWidth = 1320.dp, textScale = 1f))
        assertEquals(500.dp, middleWithoutFold(half = 500.dp, listWidth = 880.dp, textScale = 1.3f))
    }

    @Test
    fun `Given no room for a column after the fold When making columns Then there is one`() {
        assertEquals(listOf(480), columnWidths(480, middle = 310))
        assertEquals(1, columnWidths(680, middle = 400, textScale = 2f).size, "Larger text needs more")
        assertEquals(1, columnWidths(1360, middle = 1100, dp = 2f).size, "In pixels too")
    }

    @Test
    fun `Given nothing to keep clear When making columns Then there are as many as fit`() {
        assertEquals(listOf(286), columnWidths(286, middle = null))
        assertEquals(listOf(300, 300), columnWidths(600, middle = null))
        assertEquals(listOf(100), columnWidths(100, middle = null))
    }
}
