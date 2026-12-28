package nav

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import data.locationform.LocationFormRepository
import data.locationform.model.NewLocationData
import kotlinx.browser.window
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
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
    private val navController = NavHostController().apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = Routes.Dashboard) {
            composable<Routes.Dashboard> {}
            composable<Routes.AppInfo> {}
            composable<Routes.FormSelectZone> {}
            composable<Routes.FormSetupName> {}
            composable<Routes.FormSummary> {}
        }
    }

    @Test
    fun `Given each screen When opened in the app Then the URL follows`() = openedAt("") {
        assertShows(Routes.Dashboard, "")
        navController.navigate(Routes.AppInfo)
        assertShows(Routes.AppInfo, "#app-info")
        navController.popBackStack()
        fillInForm()
    }

    @Test
    fun `Given a form When using the browser's Back and Forward Then the screen follows`() = openedAt("") {
        fillInForm()

        window.history.back()
        assertShows(Routes.FormSetupName, "#location/name")
        window.history.go(-2)
        assertShows(Routes.Dashboard, "")
        window.history.go(3)
        assertShows(Routes.FormSummary, "#location/summary")
    }

    @Test
    fun `Given a form When going back in the app Then the browser goes back too`() = openedAt("") {
        fillInForm()
        val length = window.history.length

        navController.navigateUp()
        assertShows(Routes.FormSetupName, "#location/name")
        assertEquals(length, window.history.length)

        window.history.forward()
        assertShows(Routes.FormSummary, "#location/summary")
    }

    @Test
    fun `Given a saved location When pressing Back Then the form does not reopen`() = openedAt("") {
        fillInForm()
        save()
        assertShows(Routes.Dashboard, "")

        window.history.back()
        assertShows(Routes.Dashboard, PAGE_BEFORE)
    }

    @Test
    fun `Given a saved location When pressing Forward Then an empty form opens at its first step`() = openedAt("") {
        fillInForm()
        save()
        assertShows(Routes.Dashboard, "")

        window.history.go(3)
        assertShows(Routes.FormSelectZone, "#location/zone")
    }

    @Test
    fun `Given a link to a later step When the form is empty Then its first step opens`() =
        openedAt("#location/summary") {
            assertShows(Routes.FormSelectZone, "#location/zone")
            window.history.back()
            assertShows(Routes.Dashboard, "")
        }

    @Test
    fun `Given a link to the summary When only the zone is chosen Then the name step opens`() =
        openedAt("#location/summary", draft = NewLocationData(zoneId = "Asia/Tokyo")) {
            assertShows(Routes.FormSetupName, "#location/name")
        }

    @Test
    fun `Given an unknown link When opened Then the dashboard shows`() = openedAt("#nowhere") {
        assertShows(Routes.Dashboard, "")
    }

    @Test
    fun `Given a refresh halfway the form When reopened Then the step and history are kept`() =
        openedAt("#location/name", draft = NewLocationData(zoneId = "Asia/Tokyo"), refreshed = true) {
            val length = window.history.length
            assertShows(Routes.FormSetupName, "#location/name")
            assertEquals(length, window.history.length)
        }

    private suspend fun fillInForm() {
        assertShows(Routes.Dashboard, "")
        navController.navigate(Routes.FormSelectZone)
        assertShows(Routes.FormSelectZone, "#location/zone")
        form.saveZoneId("Asia/Tokyo")
        navController.navigate(Routes.FormSetupName)
        assertShows(Routes.FormSetupName, "#location/name")
        form.saveName("Simba")
        navController.navigate(Routes.FormSummary)
        assertShows(Routes.FormSummary, "#location/summary")
    }

    private suspend fun save() {
        form.clear()
        navController.popBackStack(Routes.Dashboard, inclusive = false)
    }

    private suspend fun assertShows(route: Routes, fragment: String) {
        fun isShown() = navController.currentDestination?.hasRoute(route::class) == true &&
                window.location.hash == fragment
        withTimeoutOrNull(1000.milliseconds) { while (!isShown()) delay(10.milliseconds) }
        delay(50.milliseconds) // It has to stay there: a late event could still move it on.
        assertTrue(
            isShown(),
            "Expected $route at '$fragment', " +
                    "but was ${navController.currentDestination?.route} at '${window.location.hash}'"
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
            val binding = launch { navController.bindToBrowserHistory(form) }
            try {
                block()
            } finally {
                binding.cancelAndJoin()
            }
        }
    }

    private companion object {
        const val PAGE_BEFORE = "#page-before"
    }
}

private class FakeLocationForm : LocationFormRepository {
    val location = MutableStateFlow(NewLocationData())

    override suspend fun saveID(value: String) = location.update { it.copy(id = value) }
    override suspend fun saveName(value: String) = location.update { it.copy(label = value) }
    override suspend fun saveRegionName(value: String) = location.update { it.copy(regionName = value) }
    override suspend fun saveZoneId(value: String) = location.update { it.copy(zoneId = value) }

    override fun getID(): Flow<String?> = location.map { it.id }
    override fun getName(): Flow<String?> = location.map { it.label }
    override fun getRegionName(): Flow<String?> = location.map { it.regionName }
    override fun getZoneId(): Flow<String?> = location.map { it.zoneId }
    override fun observeLocation(): Flow<NewLocationData> = location

    override suspend fun clear() {
        location.value = NewLocationData()
    }
}
