package ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Bounded at the top (index 0 = no offset) and effectively endless at the bottom.
 * Each tick is derived purely from its index, so a virtually unbounded item count
 * is used instead of paging, which avoids the list end being hit during fast flings.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerticalScrollWheel(
    modifier: Modifier,
    listState: LazyListState,
    onScrolled: (Int, Boolean) -> Unit,
) {
    val currentOnScrolled by rememberUpdatedState(onScrolled)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LazyColumn(
        // Lists only scroll by touch or mouse wheel. The list consumes touch drags itself,
        // so this only ever sees the mouse.
        modifier = modifier.draggable(
            state = rememberDraggableState { delta -> listState.dispatchRawDelta(-delta) },
            orientation = Orientation.Vertical,
            onDragStarted = { listState.stopScroll(MutatePriority.UserInput) },
            onDragStopped = { velocity ->
                listState.scroll { with(flingBehavior) { performFling(-velocity) } }
            },
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.End,
        state = listState,
        flingBehavior = flingBehavior
    ) {
        items(count = Int.MAX_VALUE) { index ->
            val width = if (index % 3 == 0) 32.dp else 16.dp
            HorizontalDivider(
                Modifier.width(width),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index -> currentOnScrolled(index, index == 0) }
    }
}
