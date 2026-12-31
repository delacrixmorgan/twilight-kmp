package nav

import androidx.compose.runtime.snapshotFlow
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event
import kotlin.time.Instant

private const val PERSON = "#person"
private const val SHARE = "#share"

private val Routes.fragment: String
    get() = when (this) {
        Routes.Today, Routes.WhoItsFor -> ""
        Routes.Settings -> "#settings"
        is Routes.Person -> if (id == null) PERSON else "$PERSON/$id"
        is Routes.Share -> if (moment == null) SHARE else "$SHARE/$moment"
    }

/** The screens from Today down to this one, which are also the back stack when it's showing. */
private val Routes.path: List<Routes>
    get() = if (this == Routes.Today) listOf(this) else listOf(Routes.Today, this)

/** Today for anything unknown, such as the "#location/zone" of older versions. */
private fun pathFromUrl(): List<Routes> {
    val fragment = window.location.hash
    return when {
        fragment.startsWith("$PERSON/") -> Routes.Person(fragment.removePrefix("$PERSON/"))
        // App info was a screen of its own in older versions.
        fragment == Routes.Settings.fragment || fragment == "#app-info" -> Routes.Settings
        fragment == PERSON -> Routes.Person()
        fragment == SHARE -> Routes.Share()
        fragment.startsWith("$SHARE/") ->
            Instant.parseOrNull(fragment.removePrefix("$SHARE/"))?.let(Routes::Share) ?: Routes.Today
        else -> Routes.Today
    }.path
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
    val requested = pathFromUrl()

    // The state marks the entries that are ours, which also survive a refresh. Without it the app
    // was opened by its URL, so there's no history behind this screen yet.
    var inBrowser = if (window.history.state == null) Routes.Today.path else requested
    window.history.replaceState(HISTORY_STATE, "", inBrowser.url())

    fun syncBrowser(path: List<Routes>) {
        if (path == inBrowser) return
        val shared = inBrowser.zip(path).takeWhile { (open, wanted) -> open == wanted }.size
        if (shared == path.size) {
            window.history.go(path.size - inBrowser.size)
        } else if (inBrowser.last() == Routes.WhoItsFor && shared == inBrowser.lastIndex && shared == path.lastIndex) {
            // Another screen opened from under the sheet, and going back shouldn't take two steps.
            window.history.replaceState(HISTORY_STATE, "", path.url())
        } else {
            for (size in shared + 1..path.size) window.history.pushState(HISTORY_STATE, "", path.take(size).url())
        }
        inBrowser = path
    }

    launch {
        backStack.show(requested)
        snapshotFlow { backStack.toList() }.collect { syncBrowser(it) }
    }
    launch {
        popStateEvents().collect {
            inBrowser = pathFromUrl()
            backStack.show(inBrowser)
        }
    }
}

private val HISTORY_STATE = "twilight".toJsString()

/** "Who's it for?" has no address of its own, so a refresh or a shared link opens the screen under it. */
private fun List<Routes>.url() =
    window.location.pathname + window.location.search + last { it != Routes.WhoItsFor }.fragment

private fun popStateEvents() = callbackFlow {
    val listener: (Event) -> Unit = { trySend(Unit) }
    window.addEventListener("popstate", listener)
    awaitClose { window.removeEventListener("popstate", listener) }
}
