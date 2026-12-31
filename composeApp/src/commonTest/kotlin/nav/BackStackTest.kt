package nav

import androidx.navigation3.runtime.NavBackStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackStackTest {

    private val backStack: BackStack = NavBackStack(Routes.Today)

    @Test
    fun `Given a double tap When opening a screen Then it opens once`() {
        backStack.open(Routes.Settings)
        backStack.open(Routes.Settings)
        assertEquals(listOf(Routes.Today, Routes.Settings), backStack.toList())
    }

    @Test
    fun `Given only Today When going back Then it stays`() {
        backStack.goBack()
        assertEquals(listOf<Routes>(Routes.Today), backStack.toList())
    }

    @Test
    fun `Given screens on top of each other When going back to Today Then only Today is left`() {
        backStack.show(listOf(Routes.Today, Routes.Settings, Routes.Person("mum")))
        backStack.goBackToToday()
        assertEquals(listOf<Routes>(Routes.Today), backStack.toList())
    }

    @Test
    fun `Given another path When showing it Then it replaces what differs`() {
        backStack.show(listOf(Routes.Today, Routes.Person("mum")))
        backStack.show(listOf(Routes.Today, Routes.Settings, Routes.Person("aya")))
        assertEquals(listOf(Routes.Today, Routes.Settings, Routes.Person("aya")), backStack.toList())
    }

    @Test
    fun `Given who counts is being chosen When asked for the screens Then Today is the one showing`() {
        backStack.open(Routes.WhoItsFor)
        assertTrue(backStack.isChoosingWho)
        assertEquals(listOf<Routes>(Routes.Today), backStack.screens)
    }

    @Test
    fun `Given who counts is being chosen When going back Then only that closes`() {
        backStack.open(Routes.WhoItsFor)
        backStack.goBack()
        assertEquals(listOf<Routes>(Routes.Today), backStack.toList())
    }

    @Test
    fun `Given who counts is being chosen When another screen opens Then Today is right under it`() {
        backStack.open(Routes.WhoItsFor)
        backStack.open(Routes.Person("mum"))
        assertEquals(listOf(Routes.Today, Routes.Person("mum")), backStack.toList())
    }

    @Test
    fun `Given another screen on top When the sheet asks to close late Then the screen stays`() {
        backStack.open(Routes.WhoItsFor)
        backStack.open(Routes.Settings)
        backStack.closeWhoItsFor()
        assertEquals(listOf(Routes.Today, Routes.Settings), backStack.toList())
    }

    @Test
    fun `Given Share When choosing who counts Then the sheet is only over Share`() {
        val share = Routes.Share()
        backStack.open(share)
        backStack.open(Routes.WhoItsFor)
        assertEquals(listOf(Routes.Today, share, Routes.WhoItsFor), backStack.toList())
        assertTrue(backStack.isChoosingWhoOver(share))
        assertFalse(backStack.isChoosingWhoOver(Routes.Today))
        backStack.closeWhoItsFor()
        assertEquals(listOf(Routes.Today, share), backStack.toList())
    }
}
