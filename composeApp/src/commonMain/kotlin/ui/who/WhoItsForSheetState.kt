@file:OptIn(ExperimentalMaterial3Api::class)

package ui.who

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import ui.withSystemMotion

/** How far up the sheet is, for what's above it to keep clear. */
@Stable
class WhoItsForSheetState internal constructor(internal val material: SheetState) {
    internal var roomHeight by mutableIntStateOf(0)

    /** How much it covers from the bottom, in pixels. It changes on every frame, so read it during layout. */
    val covered: Float
        // Until it has something in it, it has nowhere to go up to.
        get() = if (material.hasExpandedState) (roomHeight - material.requireOffset()).coerceAtLeast(0f) else 0f

    /** Returns once someone has swiped it away. */
    internal suspend fun openUntilSwipedAway() {
        snapshotFlow { material.hasExpandedState }.first { it }
        try {
            withSystemMotion { material.expand() }
        } catch (_: CancellationException) {
            // Someone took hold of it on its way up, unless it has to close again.
            currentCoroutineContext().ensureActive()
        }
        snapshotFlow {
            material.currentValue == SheetValue.Hidden &&
                    material.targetValue == SheetValue.Hidden &&
                    !material.isAnimationRunning
        }.first { it }
    }

    internal suspend fun close() = withSystemMotion { material.hide() }
}

@Composable
fun rememberWhoItsForSheetState(): WhoItsForSheetState {
    // Named after the modal sheet, but all it gives is a sheet that's either open or away. It's deprecated in
    // Android's Material for a newer function, which the one for iOS and the web doesn't have yet.
    @Suppress("DEPRECATION")
    val material = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    return remember(material) { WhoItsForSheetState(material) }
}
