package nav

import androidx.compose.runtime.snapshotFlow
import data.locationform.LocationFormRepository
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event

/** Every screen, with its URL and the screen that Back leads to. */
private enum class Page(val fragment: String, val route: Routes, val parent: Page?) {
    Today("", Routes.Today, null),
    Settings("#settings", Routes.Settings, Today),
    AppInfo("#app-info", Routes.AppInfo, Settings),
    SelectZone("#location/zone", Routes.FormSelectZone, Today),
    SetupName("#location/name", Routes.FormSetupName, SelectZone),
    Summary("#location/summary", Routes.FormSummary, SetupName);

    /** From Today down to this page, which is also the back stack when it's showing. */
    val path: List<Page> get() = parent?.path.orEmpty() + this

    companion object {
        fun fromUrl(): Page = entries.firstOrNull { it.fragment == window.location.hash } ?: Today

        fun from(route: Routes): Page = entries.first { it.route == route }
    }
}

/**
 * Keeps the browser history and the back stack in step, so that the browser's Back button, the
 * address bar and a page refresh work.
 *
 * When the app goes back, so does the browser, instead of getting a new history entry. Otherwise the
 * Back button would reopen a form that has already been saved.
 */
suspend fun BackStack.bindToBrowserHistory(form: LocationFormRepository) = coroutineScope {
    val backStack = this@bindToBrowserHistory
    val requestedPage = Page.fromUrl()

    // The state marks the entries that are ours, which also survive a refresh. Without it the app
    // was opened by its URL, so there's no history behind this page yet.
    var browserPage = requestedPage
    if (window.history.state == null) {
        window.history.replaceState(HISTORY_STATE, "", Page.Today.url())
        browserPage = Page.Today
    }

    fun syncBrowser(page: Page) {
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
        backStack.show(form.firstIncompletePage(requestedPage).routes)
        snapshotFlow { Page.from(backStack.last()) }.collect { syncBrowser(it) }
    }
    launch {
        popStateEvents().collect {
            browserPage = Page.fromUrl()
            val page = form.firstIncompletePage(browserPage)
            backStack.show(page.routes)
            syncBrowser(page)
        }
    }
}

private val HISTORY_STATE = "twilight".toJsString()

private val Page.routes get() = path.map { it.route }

private fun Page.url() = window.location.pathname + window.location.search + fragment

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
