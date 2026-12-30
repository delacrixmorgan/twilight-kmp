package nav

import androidx.compose.runtime.snapshotFlow
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event

private const val PERSON = "#person"

private val Routes.fragment: String
    get() = when (this) {
        // The sheet has no address, so a refresh or a shared link opens Today without it.
        Routes.Today, Routes.WhoItsFor -> ""
        Routes.Settings -> "#settings"
        is Routes.Person -> if (id == null) PERSON else "$PERSON/$id"
    }

/** The screens from Today down to this one, which are also the back stack when it's showing. */
private val Routes.path: List<Routes>
    get() = when (this) {
        Routes.Today -> listOf(this)
        Routes.WhoItsFor, Routes.Settings, is Routes.Person -> listOf(Routes.Today, this)
    }

/** Today for anything unknown, such as the "#location/zone" of older versions. */
private fun routeFromUrl(): Routes {
    val fragment = window.location.hash
    return when {
        fragment.startsWith("$PERSON/") -> Routes.Person(fragment.removePrefix("$PERSON/"))
        // App info was a screen of its own in older versions.
        fragment == Routes.Settings.fragment || fragment == "#app-info" -> Routes.Settings
        fragment == PERSON -> Routes.Person()
        else -> Routes.Today
    }
}

/**
 * Keeps the browser history and the back stack in step, so that the browser's Back button, the
 * address bar and a page refresh work.
 *
 * When the app goes back, so does the browser, instead of getting a new history entry. Otherwise the
 * Back button would reopen a form that has already been saved.
 */
suspend fun BackStack.bindToBrowserHistory() = coroutineScope {
    val backStack = this@bindToBrowserHistory
    val requested = routeFromUrl()

    // The state marks the entries that are ours, which also survive a refresh. Without it the app
    // was opened by its URL, so there's no history behind this screen yet.
    var inBrowser = if (window.history.state == null) Routes.Today else requested
    window.history.replaceState(HISTORY_STATE, "", inBrowser.url())

    fun syncBrowser(route: Routes) {
        if (route == inBrowser) return
        if (route in inBrowser.path) {
            window.history.go(route.path.size - inBrowser.path.size)
        } else if (inBrowser == Routes.WhoItsFor) {
            // Another screen opened from under the sheet, and going back shouldn't take two steps.
            window.history.replaceState(HISTORY_STATE, "", route.url())
        } else {
            (route.path - inBrowser.path.toSet()).forEach {
                window.history.pushState(HISTORY_STATE, "", it.url())
            }
        }
        inBrowser = route
    }

    launch {
        backStack.show(requested.path)
        snapshotFlow { backStack.last() }.collect { syncBrowser(it) }
    }
    launch {
        popStateEvents().collect {
            inBrowser = routeFromUrl()
            backStack.show(inBrowser.path)
        }
    }
}

private val HISTORY_STATE = "twilight".toJsString()

private fun Routes.url() = window.location.pathname + window.location.search + fragment

private fun popStateEvents() = callbackFlow {
    val listener: (Event) -> Unit = { trySend(Unit) }
    window.addEventListener("popstate", listener)
    awaitClose { window.removeEventListener("popstate", listener) }
}
