package ui.dashboard.today

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import data.daylight.SharedLine
import kotlinx.coroutines.launch
import ui.component.Edge
import ui.component.TimeRuler
import ui.component.TimeRulerState
import ui.component.TimeRulerWidth
import ui.component.TypedTime
import kotlin.time.Instant

/**
 * @param onOpenPerson with an id to edit them, or null to add someone
 * @param onDarkTextChange whether text is dark, which the system bars have to match
 */
@Composable
fun TodayScreen(
    state: TodayUiState,
    isDark: Boolean,
    onAction: (TodayAction) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPerson: (id: String?) -> Unit,
    onDarkTextChange: (Boolean) -> Unit,
) {
    if (!state.isLoaded) return

    val currentOnAction by rememberUpdatedState(onAction)
    val ruler = remember {
        TimeRulerState(
            now = state.now,
            shown = state.shown,
            onMove = { currentOnAction(TodayAction.OnTimeMoved(it)) },
            onSettle = { currentOnAction(TodayAction.OnTimeSettled(it)) },
        )
    }
    LaunchedEffect(ruler, state.now, state.isFollowingNow) { ruler.follow(state.now, state.isFollowingNow) }
    LifecycleStartEffect(ruler) {
        onStopOrDispose { ruler.stop() }
    }

    val colors = rememberTodayColors(isDark, state.zone, ruler)
    val hasDarkText by remember(colors) { derivedStateOf { colors.palette.hasDarkText } }
    val currentOnDarkTextChange by rememberUpdatedState(onDarkTextChange)
    LaunchedEffect(hasDarkText) { currentOnDarkTextChange(hasDarkText) }

    val scope = rememberCoroutineScope()
    val typedTime = remember(ruler) { TypedTime() }
    val today = Today(
        state = state,
        colors = colors,
        ruler = ruler,
        typedTime = typedTime,
        glideTo = { scope.launch { ruler.glideTo(it) } },
        backToNow = { scope.launch { if (ruler.glideTo(ruler.now)) currentOnAction(TodayAction.OnBackToNow) } },
        undo = { onAction(TodayAction.OnUndoClicked) },
        openSettings = {
            onAction(TodayAction.OnOtherScreenOpened)
            onOpenSettings()
        },
        openPerson = {
            onAction(TodayAction.OnOtherScreenOpened)
            onOpenPerson(it)
        },
    )

    var bounds by remember { mutableStateOf<Rect?>(null) }
    val focusManager = LocalFocusManager.current
    // For what happens to be drawn in it, such as the ripple of a tap.
    val contentColor = remember(colors, hasDarkText) { Snapshot.withoutReadObservation { colors.palette.text } }
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(colors.palette.background) }
                .pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } }
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .onGloballyPositioned { bounds = it.boundsInWindow() }
        ) {
            when (val layout = rememberTodayLayout(bounds)) {
                TodayLayout.Compact -> today.OnePane()
                is TodayLayout.Wide -> if (layout.isHeightCompact) today.SideBySide() else today.OnePane()
                is TodayLayout.Book -> today.Book(layout)
                is TodayLayout.Tabletop -> today.Tabletop(layout)
            }
        }
    }
}

/** The parts of Today, for each layout to put in its own places. */
private class Today(
    val state: TodayUiState,
    val colors: TodayColors,
    val ruler: TimeRulerState,
    val typedTime: TypedTime,
    val glideTo: (Instant) -> Unit,
    val backToNow: () -> Unit,
    val undo: () -> Unit,
    val openSettings: () -> Unit,
    val openPerson: (id: String?) -> Unit,
)

/** A portrait phone. Anything wider has the list in columns. */
@Composable
private fun Today.OnePane() = BottomPane { bottom, width ->
    Header(width, lineEndsBefore = TimeRulerWidth)
    Box(Modifier.weight(1f)) {
        PeopleOrFirstOpen(bottom, Modifier.padding(end = TimeRulerWidth))
        Ruler(Modifier.align(Alignment.TopEnd))
    }
}

/** A phone on its side: too short for the list under the header. */
@Composable
private fun Today.SideBySide() = Row(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f)) {
        BottomPane { _, width ->
            Header(width)
            Spacer(Modifier.weight(1f))
        }
    }
    Box(Modifier.weight(1f)) {
        PeopleOrFirstOpen(BottomLayout(isStacked = false, isHintBeside = true), Modifier.padding(end = TimeRulerWidth))
        Ruler(Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun Today.Book(layout: TodayLayout.Book) = Row(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.width(layout.startPaneWidth)) {
        val width = maxWidth
        Column {
            Header(width)
            Box(Modifier.weight(1f)) { PeopleOrFirstOpen(BottomLayout(isStacked = false, isHintBeside = true)) }
        }
    }
    Spacer(Modifier.width(layout.hingeWidth))
    Box(Modifier.weight(1f)) {
        BottomPane { _, _ ->
            Box(Modifier.weight(1f).fillMaxWidth()) { Ruler(Modifier.align(Alignment.TopEnd)) }
        }
    }
}

@Composable
private fun Today.Tabletop(layout: TodayLayout.Tabletop) = Column(Modifier.fillMaxSize()) {
    Box(Modifier.height(layout.topPaneHeight)) {
        BottomPane { _, width ->
            Header(width)
            Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(layout.hingeHeight))
    Box(Modifier.weight(1f)) {
        PeopleOrFirstOpen(BottomLayout(isStacked = false, isHintBeside = true), Modifier.padding(end = TimeRulerWidth))
        Ruler(Modifier.align(Alignment.TopEnd))
    }
}

/** A pane with the bottom lines and icons in it, under the [content]. */
@Composable
private fun Today.BottomPane(content: @Composable ColumnScope.(BottomLayout, width: Dp) -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val bottom = rememberBottomLayout(state, width)
        Column(Modifier.fillMaxSize()) {
            content(bottom, width)
            TodayBottom(
                state = state,
                colors = colors,
                layout = bottom,
                onSharedClick = { tap ->
                    when (tap) {
                        SharedLine.Tap.BackToNow -> backToNow()
                        is SharedLine.Tap.GoTo -> glideTo(tap.moment)
                    }
                },
                onBackToNow = backToNow,
                onUndo = undo,
                onOpenSettings = openSettings,
                onAdd = { openPerson(null) },
            )
        }
        TodayUnderRuler(state, colors, bottom, backToNow)
    }

@Composable
private fun Today.Header(width: Dp, lineEndsBefore: Dp = 0.dp) = TodayHeader(
    state = state,
    colors = colors,
    typedTime = typedTime,
    width = width,
    goTo = ruler::jumpTo,
    lineEndsBefore = lineEndsBefore,
)

@Composable
private fun Today.PeopleOrFirstOpen(bottom: BottomLayout, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxSize().padding(bottom = 8.dp)) {
        if (state.people.isEmpty()) {
            FirstOpen(colors, onAdd = { openPerson(null) })
        } else {
            TodayPeople(state.people, colors, onClick = openPerson)
            if (state.showsHint && !bottom.isHintBeside) {
                WideHint(colors, Modifier.align(Alignment.BottomStart).padding(start = Edge, bottom = 18.dp))
            }
        }
    }

@Composable
private fun Today.Ruler(modifier: Modifier) {
    val focusManager = LocalFocusManager.current
    TimeRuler(
        state = ruler,
        now = state.now,
        shared = state.shared,
        zone = state.zone,
        is24Hour = state.is24Hour,
        colors = { colors.palette },
        modifier = modifier.padding(top = 4.dp, bottom = 24.dp).width(TimeRulerWidth).fillMaxHeight(),
        onPress = {
            typedTime.discard()
            focusManager.clearFocus()
        },
    )
}
