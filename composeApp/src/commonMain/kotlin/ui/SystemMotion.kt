package ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext

/** Whether someone asked for less movement. Null where Compose already passes that on to every animation. */
internal expect val browserMotionScale: MotionDurationScale?

/** Runs animations that end at once when they're turned off. */
internal suspend fun <T> withSystemMotion(animations: suspend () -> T): T {
    val scale = browserMotionScale ?: return animations()
    return withContext(scale) { animations() }
}

/** For what isn't an animation but should hold still along with them. */
internal suspend fun areAnimationsOff(): Boolean =
    (browserMotionScale ?: currentCoroutineContext()[MotionDurationScale])?.scaleFactor == 0f

@Composable
internal fun rememberAnimationsOff(): Boolean {
    val scope = rememberCoroutineScope()
    return (browserMotionScale ?: scope.coroutineContext[MotionDurationScale])?.scaleFactor == 0f
}
