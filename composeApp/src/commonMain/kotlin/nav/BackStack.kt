package nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer

/** The screens that are open, from [Routes.Today] at the bottom to the one that's showing. */
typealias BackStack = NavBackStack<Routes>

@Composable
fun rememberBackStack(): BackStack = rememberSerializable(serializer = NavBackStackSerializer<Routes>()) {
    NavBackStack(Routes.Today)
}

/** Without "Who's it for?", which the screen under it shows by itself. */
val BackStack.screens: List<Routes> get() = filter { it != Routes.WhoItsFor }

val BackStack.isChoosingWho: Boolean get() = last() == Routes.WhoItsFor

/** Each screen with "Who's it for?" has a sheet of its own, and only the one that's showing opens it. */
fun BackStack.isChoosingWhoOver(route: Routes): Boolean = isChoosingWho && screens.last() == route

/**
 * Does nothing if it's already showing, so a double tap can't open a screen twice. "Who's it for?"
 * closes when another screen opens.
 */
fun BackStack.open(route: Routes) {
    if (last() != route) show(screens + route)
}

/** Today always stays. */
fun BackStack.goBack() {
    if (size > 1) removeAt(lastIndex)
}

/** Does nothing if it's closed, so that asking twice can't close the screen under it. */
fun BackStack.closeWhoItsFor() {
    if (isChoosingWho) goBack()
}

fun BackStack.goBackToToday() = show(listOf(Routes.Today))

/** Makes [path] the whole back stack. Screens that both have in common stay as they are. */
fun BackStack.show(path: List<Routes>) {
    require(path.isNotEmpty()) { "There has to be a screen" }
    // In one go, because nothing may see the stack halfway.
    Snapshot.withMutableSnapshot {
        val shared = zip(path).takeWhile { (open, wanted) -> open == wanted }.size
        while (size > shared) removeAt(lastIndex)
        addAll(path.drop(shared))
    }
}
