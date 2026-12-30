package nav

import androidx.navigation3.runtime.NavBackStack
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `Given the end of the form When it is saved Then only Today is left`() {
        backStack.show(listOf(Routes.Today, Routes.FormSelectZone, Routes.FormSetupName, Routes.FormSummary))
        backStack.goBackToToday()
        assertEquals(listOf<Routes>(Routes.Today), backStack.toList())
    }

    @Test
    fun `Given another path When showing it Then it replaces what differs`() {
        backStack.show(listOf(Routes.Today, Routes.FormSelectZone))
        backStack.show(listOf(Routes.Today, Routes.Settings, Routes.AppInfo))
        assertEquals(listOf(Routes.Today, Routes.Settings, Routes.AppInfo), backStack.toList())
    }
}
