package nav

import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import data.daylight.at
import kotlinx.browser.window
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class BrowserHistoryTest {

    private val backStack: BackStack = NavBackStack(Routes.Today)

    @Test
    fun `Given each screen When opened in the app Then the URL follows`() = openedAt("") {
        assertShows(Routes.Today, "")
        backStack.open(Routes.Settings)
        assertShows(Routes.Settings, "#settings")
        backStack.goBack()
        assertShows(Routes.Today, "")
        backStack.open(Routes.Person("mum"))
        assertShows(Routes.Person("mum"), "#person/mum")
        backStack.goBack()
        assertShows(Routes.Today, "")
        backStack.open(Routes.Person())
        assertShows(Routes.Person(), "#person")
    }

    @Test
    fun `Given a person open When using the browser's Back and Forward Then the screen follows`() = openedAt("") {
        openPerson()

        window.history.back()
        assertShows(Routes.Today, "")
        window.history.forward()
        assertShows(Routes.Person("mum"), "#person/mum")
    }

    @Test
    fun `Given a person open When going back in the app Then the browser goes back too`() = openedAt("") {
        openPerson()
        val length = window.history.length

        backStack.goBack()
        assertShows(Routes.Today, "")
        assertEquals(length, window.history.length)

        window.history.forward()
        assertShows(Routes.Person("mum"), "#person/mum")
    }

    @Test
    fun `Given a saved person When pressing Back Then the form does not reopen`() = openedAt("") {
        openPerson()
        backStack.goBackToToday()
        assertShows(Routes.Today, "")

        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given a link to a person When opened Then Back leads to Today`() = openedAt("#person/mum") {
        assertShows(Routes.Person("mum"), "#person/mum")
        assertEquals(listOf(Routes.Today, Routes.Person("mum")), backStack.toList())
        window.history.back()
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given a link from an older version When opened Then Today shows`() = openedAt("#location/zone") {
        assertShows(Routes.Today, "")
    }

    /** The app was updated while someone was halfway through adding. */
    @Test
    fun `Given a refresh in the old form When reopened Then Today shows`() =
        openedAt("#location/name", refreshed = true) { assertShows(Routes.Today, "") }

    @Test
    fun `Given a refresh while adding When reopened Then it still shows and the history is kept`() =
        openedAt("#person", refreshed = true) {
            val length = window.history.length
            assertShows(Routes.Person(), "#person")
            assertEquals(length, window.history.length)
        }

    @Test
    fun `Given an old link to App info When opened Then Settings shows with Today behind it`() = openedAt("#app-info") {
        assertShows(Routes.Settings, "#settings")
        assertEquals(listOf(Routes.Today, Routes.Settings), backStack.toList())
        window.history.back()
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given a refresh in App info When reopened Then Settings shows`() =
        openedAt("#app-info", refreshed = true) { assertShows(Routes.Settings, "#settings") }

    @Test
    fun `Given who counts is being chosen When pressing the browser's Back Then only that closes`() = openedAt("") {
        openWhoItsFor()
        window.history.back()
        assertShows(Routes.Today, "")
        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given who counts was chosen When pressing the browser's Back Then it does not reopen`() = openedAt("") {
        openWhoItsFor()
        backStack.closeWhoItsFor()
        assertShows(Routes.Today, "")
        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given a screen opened from under the sheet When going back Then one step leads to Today`() = openedAt("") {
        openWhoItsFor()
        backStack.open(Routes.Person("mum"))
        assertShows(Routes.Person("mum"), "#person/mum")
        window.history.back()
        assertShows(Routes.Today, "")
        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given a refresh in Settings When reopened Then it still shows`() =
        openedAt("#settings", refreshed = true) { assertShows(Routes.Settings, "#settings") }

    @Test
    fun `Given an unknown link When opened Then Today shows`() = openedAt("#nowhere") {
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given a time to share When opened in the app Then the URL has it`() = openedAt("") {
        assertShows(Routes.Today, "")
        backStack.open(Routes.Share())
        assertShows(Routes.Share(), "#share")
        backStack.goBack()
        assertShows(Routes.Today, "")
        backStack.open(Routes.Share(at("2026-12-29T20:30")))
        assertShows(Routes.Share(at("2026-12-29T20:30")), "#share/2026-12-29T12:30:00Z")
    }

    @Test
    fun `Given a refresh in Share When reopened Then it still has the same time`() =
        openedAt("#share/2026-12-29T12:30:00Z", refreshed = true) {
            assertShows(Routes.Share(at("2026-12-29T20:30")), "#share/2026-12-29T12:30:00Z")
        }

    @Test
    fun `Given a link to a time that isn't one When opened Then Today shows`() = openedAt("#share/tonight") {
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given who counts is being chosen over Share When going back Then Share is next and then Today`() = openedAt("") {
        openWhoItsForOverShare()
        window.history.back()
        assertShows(Routes.Share(), "#share")
        window.history.back()
        assertShows(Routes.Today, "")
        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given who counts was chosen over Share When pressing Back Then the sheet does not reopen`() = openedAt("") {
        openWhoItsForOverShare()
        backStack.closeWhoItsFor()
        assertShows(Routes.Share(), "#share")
        window.history.back()
        assertShows(Routes.Today, "")
    }

    private suspend fun openWhoItsForOverShare() {
        assertShows(Routes.Today, "")
        backStack.open(Routes.Share())
        assertShows(Routes.Share(), "#share")
        backStack.open(Routes.WhoItsFor)
        assertShows(Routes.WhoItsFor, "#share")
    }

    private suspend fun openPerson() {
        assertShows(Routes.Today, "")
        backStack.open(Routes.Person("mum"))
        assertShows(Routes.Person("mum"), "#person/mum")
    }

    private suspend fun openWhoItsFor() {
        assertShows(Routes.Today, "")
        backStack.open(Routes.WhoItsFor)
        assertShows(Routes.WhoItsFor, "")
    }

    private suspend fun assertShows(route: Routes, fragment: String) {
        fun isShown() = backStack.last() == route && window.location.hash == fragment
        withTimeoutOrNull(1000.milliseconds) { while (!isShown()) delay(10.milliseconds) }
        delay(50.milliseconds) // It has to stay there: a late event could still move it on.
        assertTrue(
            isShown(),
            "Expected $route at '$fragment', " +
                    "but was ${backStack.last()} at '${window.location.hash}'"
        )
    }

    /** Runs on a real clock, as the browser goes through its history in its own time. */
    private fun openedAt(
        fragment: String,
        refreshed: Boolean = false,
        block: suspend () -> Unit,
    ) = runTest {
        withContext(Dispatchers.Default) {
            val page = window.location.pathname + window.location.search
            window.history.pushState(null, "", page + PAGE_BEFORE)
            window.history.pushState(if (refreshed) "twilight".toJsString() else null, "", page + fragment)
            // Compose does this on every frame in the app: without it nobody hears that the back stack changed.
            val changes = Snapshot.registerGlobalWriteObserver { launch { Snapshot.sendApplyNotifications() } }
            val binding = launch { backStack.bindToBrowserHistory() }
            try {
                block()
            } finally {
                binding.cancelAndJoin()
                changes.dispose()
            }
        }
    }

    private companion object {
        const val PAGE_BEFORE = "#page-before"
    }
}
