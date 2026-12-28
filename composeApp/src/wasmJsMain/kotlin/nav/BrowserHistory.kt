package nav

import androidx.navigation.NavHostController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import data.locationform.LocationFormRepository
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event

/** Every screen of the root NavHost, with its URL and the screen that Back leads to. */
private enum class Page(val fragment: String, val route: Routes, val parent: Page?) {
    Dashboard("", Routes.Dashboard, null),
    AppInfo("#app-info", Routes.AppInfo, Dashboard),
    SelectZone("#location/zone", Routes.FormSelectZone, Dashboard),
    SetupName("#location/name", Routes.FormSetupName, SelectZone),
    Summary("#location/summary", Routes.FormSummary, SetupName);

    /** From the dashboard down to this page, which is also the back stack when it's showing. */
    val path: List<Page> get() = parent?.path.orEmpty() + this

    companion object {
        fun fromUrl(): Page = entries.firstOrNull { it.fragment == window.location.hash } ?: Dashboard

        fun from(destination: NavDestination?): Page? =
            entries.firstOrNull { destination?.hasRoute(it.route::class) == true }
    }
}

/**
 * Keeps the browser history and the back stack in step, so that the browser's Back button, the
 * address bar and a page refresh work.
 *
 * Not navigation-runtime's bindToBrowserNavigation(): that adds a history entry when the app goes
 * back too, so after saving a location the Back button would reopen its already submitted form.
 */
suspend fun NavHostController.bindToBrowserHistory(form: LocationFormRepository) = coroutineScope {
    val navController = this@bindToBrowserHistory
    val requestedPage = Page.fromUrl()

    // The state marks the entries that are ours, which also survive a refresh. Without it the app
    // was opened by its URL, so there's no history behind this page yet.
    var browserPage = requestedPage
    if (window.history.state == null) {
        window.history.replaceState(HISTORY_STATE, "", Page.Dashboard.url())
        browserPage = Page.Dashboard
    }

    fun syncBrowser() {
        val page = Page.from(navController.currentDestination) ?: return
        if (page == browserPage) return
        if (page in browserPage.path) {
            window.history.go(page.path.size - browserPage.path.size)
        } else {
            (page.path - browserPage.path.toSet()).forEach {
                window.history.pushState(HISTORY_STATE, "", it.url())
            }
        }
        browserPage = page
    }

    launch {
        navController.show(form.firstIncompletePage(requestedPage))
        navController.currentBackStackEntryFlow.collect { syncBrowser() }
    }
    launch {
        popStateEvents().collect {
            browserPage = Page.fromUrl()
            navController.show(form.firstIncompletePage(browserPage))
            syncBrowser()
        }
    }
}

private val HISTORY_STATE = "twilight".toJsString()

private fun Page.url() = window.location.pathname + window.location.search + fragment

private fun NavHostController.show(page: Page) {
    val currentPath = Page.from(currentDestination)?.path.orEmpty()
    val sharedPath = page.path.intersect(currentPath.toSet())
    sharedPath.lastOrNull()?.let { popBackStack(it.route, inclusive = false) }
    (page.path - sharedPath).forEach { navigate(it.route) }
}

/** The later form steps can't be shown without the answers of the earlier ones. */
private suspend fun LocationFormRepository.firstIncompletePage(page: Page): Page {
    if (page != Page.SetupName && page != Page.Summary) return page
    val location = observeLocation().first()
    return when {
        location.zoneId.isNullOrBlank() -> Page.SelectZone
        page == Page.Summary && location.label.isNullOrBlank() -> Page.SetupName
        else -> page
    }
}

private fun popStateEvents() = callbackFlow {
    val listener: (Event) -> Unit = { trySend(Unit) }
    window.addEventListener("popstate", listener)
    awaitClose { window.removeEventListener("popstate", listener) }
}
