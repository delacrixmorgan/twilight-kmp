package ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class TypeTest {

    @Test
    fun `Given larger text When the size is under 40 Then it grows with the system and stops at 40`() {
        assertEquals(22.1f, grownSize(17f, systemSize = 22.1f))
        assertEquals(34f, grownSize(17f, systemSize = 34f))
        assertEquals(40f, grownSize(26f, systemSize = 52f))
    }

    @Test
    fun `Given larger text When the size is 40 or more Then it stays as it is`() {
        assertEquals(40f, grownSize(40f, systemSize = 80f))
        assertEquals(72f, grownSize(72f, systemSize = 144f))
    }

    @Test
    fun `Given smaller text When the size is under 40 Then it shrinks with the system`() {
        assertEquals(14.45f, grownSize(17f, systemSize = 14.45f))
    }
}
