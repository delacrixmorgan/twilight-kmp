package nav

import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import data.locationform.model.NewLocationData
import fakes.FakeLocationForm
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

    private val form = FakeLocationForm()
    private val backStack: BackStack = NavBackStack(Routes.Today)

    @Test
    fun `Given each screen When opened in the app Then the URL follows`() = openedAt("") {
        assertShows(Routes.Today, "")
        backStack.open(Routes.Settings)
        assertShows(Routes.Settings, "#settings")
        backStack.open(Routes.AppInfo)
        assertShows(Routes.AppInfo, "#app-info")
        backStack.goBack()
        assertShows(Routes.Settings, "#settings")
        backStack.goBack()
        fillInForm()
    }

    @Test
    fun `Given a form When using the browser's Back and Forward Then the screen follows`() = openedAt("") {
        fillInForm()

        window.history.back()
        assertShows(Routes.FormSetupName, "#location/name")
        window.history.go(-2)
        assertShows(Routes.Today, "")
        window.history.go(3)
        assertShows(Routes.FormSummary, "#location/summary")
    }

    @Test
    fun `Given a form When going back in the app Then the browser goes back too`() = openedAt("") {
        fillInForm()
        val length = window.history.length

        backStack.goBack()
        assertShows(Routes.FormSetupName, "#location/name")
        assertEquals(length, window.history.length)

        window.history.forward()
        assertShows(Routes.FormSummary, "#location/summary")
    }

    @Test
    fun `Given a saved location When pressing Back Then the form does not reopen`() = openedAt("") {
        fillInForm()
        save()
        assertShows(Routes.Today, "")

        window.history.back()
        assertShows(Routes.Today, PAGE_BEFORE)
    }

    @Test
    fun `Given a saved location When pressing Forward Then an empty form opens at its first step`() = openedAt("") {
        fillInForm()
        save()
        assertShows(Routes.Today, "")

        window.history.go(3)
        assertShows(Routes.FormSelectZone, "#location/zone")
    }

    @Test
    fun `Given a link to a later step When the form is empty Then its first step opens`() =
        openedAt("#location/summary") {
            assertShows(Routes.FormSelectZone, "#location/zone")
            window.history.back()
            assertShows(Routes.Today, "")
        }

    @Test
    fun `Given a link to the summary When only the zone is chosen Then the name step opens`() =
        openedAt("#location/summary", draft = NewLocationData(zoneId = "Asia/Tokyo")) {
            assertShows(Routes.FormSetupName, "#location/name")
        }

    @Test
    fun `Given a link to App info When going back Then Settings shows and then Today`() = openedAt("#app-info") {
        assertShows(Routes.AppInfo, "#app-info")
        assertEquals(listOf(Routes.Today, Routes.Settings, Routes.AppInfo), backStack.toList())
        window.history.back()
        assertShows(Routes.Settings, "#settings")
        window.history.back()
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given a refresh in Settings When reopened Then it still shows`() =
        openedAt("#settings", refreshed = true) { assertShows(Routes.Settings, "#settings") }

    @Test
    fun `Given an unknown link When opened Then Today shows`() = openedAt("#nowhere") {
        assertShows(Routes.Today, "")
    }

    @Test
    fun `Given a refresh halfway the form When reopened Then the step and history are kept`() =
        openedAt("#location/name", draft = NewLocationData(zoneId = "Asia/Tokyo"), refreshed = true) {
            val length = window.history.length
            assertShows(Routes.FormSetupName, "#location/name")
            assertEquals(length, window.history.length)
        }

    private suspend fun fillInForm() {
        assertShows(Routes.Today, "")
        backStack.open(Routes.FormSelectZone)
        assertShows(Routes.FormSelectZone, "#location/zone")
        form.saveZoneId("Asia/Tokyo")
        backStack.open(Routes.FormSetupName)
        assertShows(Routes.FormSetupName, "#location/name")
        form.saveName("Simba")
        backStack.open(Routes.FormSummary)
        assertShows(Routes.FormSummary, "#location/summary")
    }

    private suspend fun save() {
        form.clear()
        backStack.goBackToToday()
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
        draft: NewLocationData = NewLocationData(),
        refreshed: Boolean = false,
        block: suspend () -> Unit,
    ) = runTest {
        withContext(Dispatchers.Default) {
            form.location.value = draft
            val page = window.location.pathname + window.location.search
            window.history.pushState(null, "", page + PAGE_BEFORE)
            window.history.pushState(if (refreshed) "twilight".toJsString() else null, "", page + fragment)
            // Compose does this on every frame in the app: without it nobody hears that the back stack changed.
            val changes = Snapshot.registerGlobalWriteObserver { launch { Snapshot.sendApplyNotifications() } }
            val binding = launch { backStack.bindToBrowserHistory(form) }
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
