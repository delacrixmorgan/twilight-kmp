package ui.dashboard.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import data.location.model.Location
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.utils.DateFormat
import data.utils.now
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.offsetIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ui.component.VerticalScrollWheel
import ui.dashboard.today.TodayViewModel.Companion.SCROLL_WHEEL_PAGE_SIZE
import ui.dashboard.today.TodayViewModel.Companion.SMOOTH_SCROLL_IN_MINUTES_THRESHOLD
import kotlin.time.ExperimentalTime

private val WheelWidth = 96.dp
private val GridMinCellSize = 280.dp
private val FabClearance = 88.dp

@Composable
fun TodayScreen(
    modifier: Modifier,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    state: TodayUiState,
    onAction: (TodayAction) -> Unit,
) {
    // Hoisted so the time offset survives layout switches (rotation, fold/unfold).
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var rootBounds by remember { mutableStateOf<Rect?>(null) }
    val layout = rememberTodayLayout(rootBounds)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBounds = it.boundsInWindow() }
    ) {
        when (layout) {
            TodayLayout.Compact -> CompactLayout(state, listState, onAction)
            is TodayLayout.Wide -> WideLayout(layout, state, listState, onAction)
            is TodayLayout.Book -> BookLayout(layout, state, listState, onAction)
            is TodayLayout.Tabletop -> TabletopLayout(layout, state, listState, onAction)
        }
    }

    EditLocationDialog(
        isVisible = state.openEditLocationDialog,
        location = state.selectedLocation,
        locationFormatPreference = state.locationFormatPreference,
        onDelete = { onAction(TodayAction.OnItemDeleteClicked) },
        onEdit = { onAction(TodayAction.OnItemEditClicked) },
        onDismiss = { onAction(TodayAction.CloseEditLocationDialog) }
    )

    LaunchedEffect(state, lifecycleOwner) {
        if (state.scrollToTop) {
            coroutineScope.launch {
                if (state.offsetInMinutes > SMOOTH_SCROLL_IN_MINUTES_THRESHOLD) {
                    listState.scrollToItem(SCROLL_WHEEL_PAGE_SIZE)
                    listState.animateScrollToItem(0)
                } else {
                    listState.animateScrollToItem(0)
                }
                onAction(TodayAction.OnScrollToTopClicked(scroll = false))
            }
        }
    }
}

@Composable
private fun BoxScope.CompactLayout(
    state: TodayUiState,
    listState: LazyListState,
    onAction: (TodayAction) -> Unit,
) {
    Row {
        Column(Modifier.weight(2F).padding(top = 16.dp)) {
            LocalLocationHeader(state)
            LocationList(state, onAction)
            Spacer(Modifier.height(32.dp))
        }

        Wheel(
            modifier = Modifier.weight(1F).fillMaxSize().defaultMinSize(minHeight = 0.dp).padding(horizontal = 24.dp),
            listState = listState,
            onAction = onAction,
        )
    }

    AddFab(Modifier.align(Alignment.BottomEnd), onAction)
    ScrollToTopPill(Modifier.align(Alignment.BottomCenter), state, onAction)
}

@Composable
private fun BoxScope.WideLayout(
    layout: TodayLayout.Wide,
    state: TodayUiState,
    listState: LazyListState,
    onAction: (TodayAction) -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1F).fillMaxHeight().padding(top = 16.dp)) {
            // On short windows (landscape phone) the header scrolls away with the grid.
            if (!layout.isHeightCompact) LocalLocationHeader(state)
            LocationGrid(
                modifier = Modifier.weight(1F),
                state = state,
                includeHeader = layout.isHeightCompact,
                onAction = onAction,
            )
        }

        Wheel(
            modifier = Modifier.width(WheelWidth).fillMaxHeight().padding(horizontal = 24.dp),
            listState = listState,
            onAction = onAction,
        )
    }

    AddFab(Modifier.align(Alignment.BottomEnd), onAction)
    ScrollToTopPill(Modifier.align(Alignment.BottomCenter), state, onAction)
}

@Composable
private fun BookLayout(
    layout: TodayLayout.Book,
    state: TodayUiState,
    listState: LazyListState,
    onAction: (TodayAction) -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(layout.startPaneWidth).fillMaxHeight().padding(top = 16.dp)) {
            LocalLocationHeader(state)
            LocationGrid(
                modifier = Modifier.weight(1F),
                state = state,
                includeHeader = false,
                onAction = onAction,
            )
        }

        Spacer(Modifier.width(layout.hingeWidth))

        Box(Modifier.weight(1F).fillMaxHeight()) {
            Wheel(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                listState = listState,
                onAction = onAction,
            )
            AddFab(Modifier.align(Alignment.BottomEnd), onAction)
            ScrollToTopPill(Modifier.align(Alignment.BottomCenter), state, onAction)
        }
    }
}

@Composable
private fun TabletopLayout(
    layout: TodayLayout.Tabletop,
    state: TodayUiState,
    listState: LazyListState,
    onAction: (TodayAction) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(layout.topPaneHeight),
            contentAlignment = Alignment.Center,
        ) {
            LocalLocationHeader(state, showDivider = false)
            ScrollToTopPill(Modifier.align(Alignment.BottomCenter), state, onAction)
        }

        Spacer(Modifier.height(layout.hingeHeight))

        Box(Modifier.weight(1F).fillMaxWidth()) {
            Row(Modifier.fillMaxSize()) {
                LocationGrid(
                    modifier = Modifier.weight(1F).fillMaxHeight(),
                    state = state,
                    includeHeader = false,
                    onAction = onAction,
                )
                Wheel(
                    modifier = Modifier.width(WheelWidth).fillMaxHeight().padding(horizontal = 24.dp),
                    listState = listState,
                    onAction = onAction,
                )
            }
            AddFab(Modifier.align(Alignment.BottomEnd), onAction)
        }
    }
}

@Composable
private fun LocalLocationHeader(
    state: TodayUiState,
    showDivider: Boolean = true,
) {
    val location = state.localLocation ?: return
    Column {
        NameTimeView(
            locationFormatPreference = state.locationFormatPreference,
            dateFormatPreference = state.dateFormatPreference,
            offsetInMinutes = state.offsetInMinutes,
            location = location
        )
        if (showDivider) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun LocationList(
    state: TodayUiState,
    onAction: (TodayAction) -> Unit,
) {
    LazyColumn(state = rememberLazyListState()) {
        items(count = state.locations.size, key = { state.locations[it].id }) { index ->
            EditableNameTimeView(
                locationFormatPreference = state.locationFormatPreference,
                dateFormatPreference = state.dateFormatPreference,
                offsetInMinutes = state.offsetInMinutes,
                location = state.locations[index],
                onClick = { onAction(TodayAction.OnSelectedLocation(it)) },
            )
        }
    }
}

@Composable
private fun LocationGrid(
    modifier: Modifier,
    state: TodayUiState,
    includeHeader: Boolean,
    onAction: (TodayAction) -> Unit,
) {
    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Adaptive(minSize = GridMinCellSize),
        contentPadding = PaddingValues(bottom = FabClearance),
    ) {
        if (includeHeader && state.localLocation != null) {
            item(key = LOCAL_LOCATION_KEY, span = { GridItemSpan(maxLineSpan) }) {
                LocalLocationHeader(state)
            }
        }
        items(count = state.locations.size, key = { state.locations[it].id }) { index ->
            EditableNameTimeView(
                locationFormatPreference = state.locationFormatPreference,
                dateFormatPreference = state.dateFormatPreference,
                offsetInMinutes = state.offsetInMinutes,
                location = state.locations[index],
                onClick = { onAction(TodayAction.OnSelectedLocation(it)) },
            )
        }
    }
}

@Composable
private fun Wheel(
    modifier: Modifier,
    listState: LazyListState,
    onAction: (TodayAction) -> Unit,
) {
    VerticalScrollWheel(
        modifier = modifier,
        listState = listState,
        onScrolled = { offsetInMinutes, isFirstItemVisible ->
            onAction(TodayAction.OnTimeWheelScrolled(offsetInMinutes, isFirstItemVisible))
        }
    )
}

@Composable
private fun AddFab(
    modifier: Modifier,
    onAction: (TodayAction) -> Unit,
) {
    Box(modifier = modifier.padding(16.dp)) {
        FloatingActionButton(onClick = { onAction(TodayAction.OpenCreateLocation) }) {
            Icon(Icons.Rounded.Add, "Add")
        }
    }
}

@Composable
private fun ScrollToTopPill(
    modifier: Modifier,
    state: TodayUiState,
    onAction: (TodayAction) -> Unit,
) {
    Box(modifier = modifier.padding(bottom = 16.dp)) {
        AnimatedVisibility(
            visible = !state.isFirstItemVisible && state.offsetInMinutes != 0,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
            ),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
            ),
        ) {
            Button(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 4.dp,
                    end = 12.dp,
                    bottom = 4.dp,
                ),
                onClick = { onAction(TodayAction.OnScrollToTopClicked(scroll = true)) }
            ) {
                Text(state.formattedOffSetInMinutes)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.ArrowUpward, "Up")
            }
        }
    }
}

private const val LOCAL_LOCATION_KEY = "today_local_location"

@Composable
internal fun EditLocationDialog(
    isVisible: Boolean,
    location: Location?,
    locationFormatPreference: LocationFormatPreference,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!isVisible) return
    val label = when (locationFormatPreference) {
        LocationFormatPreference.Place,
        LocationFormatPreference.PlaceWithGMT -> location?.regionName
        LocationFormatPreference.Person,
        LocationFormatPreference.PersonWithGMT -> location?.name
    }
    AlertDialog(
        icon = { Icon(Icons.Rounded.Edit, contentDescription = "Edit") },
        title = { Text(text = "Change Location") },
        text = { Text(text = "What would you like to do to location \"$label\"?") },
        confirmButton = {
            TextButton(onClick = { onDelete() }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = { onEdit() }) { Text("Edit") }
        },
        onDismissRequest = { onDismiss() },
    )
}

@Composable
private fun EditableNameTimeView(
    locationFormatPreference: LocationFormatPreference,
    dateFormatPreference: DateFormatPreference,
    offsetInMinutes: Int,
    location: Location,
    onClick: ((Location) -> Unit)
) {
    NameTimeView(
        locationFormatPreference = locationFormatPreference,
        dateFormatPreference = dateFormatPreference,
        offsetInMinutes = offsetInMinutes,
        location = location,
        onClick = onClick
    )
}

@OptIn(ExperimentalTime::class)
@Composable
private fun NameTimeView(
    locationFormatPreference: LocationFormatPreference,
    dateFormatPreference: DateFormatPreference,
    offsetInMinutes: Int,
    location: Location,
    onClick: ((Location) -> Unit)? = null,
) {
    val offsetMinutes = DateTimePeriod(minutes = offsetInMinutes)
    val adjustedTime = LocalDateTime.now(location.zone).toInstant(location.zone).plus(offsetMinutes, TimeZone.UTC).toLocalDateTime(location.zone)
    val hourMinuteTime = adjustedTime.format(
        when (dateFormatPreference) {
            DateFormatPreference.Twelve -> DateFormat.twelveHour
            DateFormatPreference.TwentyFour -> DateFormat.twentyFourHour
        }
    )
    val dateMonthTime = adjustedTime.format(DateFormat.dayOfWeekDayMonth)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .then(if (onClick != null) Modifier.clickable { onClick(location) } else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (locationFormatPreference) {
                    LocationFormatPreference.Place,
                    LocationFormatPreference.PlaceWithGMT -> location.regionName
                    LocationFormatPreference.Person,
                    LocationFormatPreference.PersonWithGMT -> location.name
                },
                style = MaterialTheme.typography.titleLarge
            )
            if (locationFormatPreference == LocationFormatPreference.PlaceWithGMT || locationFormatPreference == LocationFormatPreference.PersonWithGMT) {
                val gmtOffset = adjustedTime.toInstant(location.zone).offsetIn(location.zone).toString()
                Text(
                    modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)).padding(6.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    text = "GMT $gmtOffset",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Text(
            text = dateMonthTime,
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            text = hourMinuteTime,
            style = MaterialTheme.typography.displayMedium
        )
    }
}