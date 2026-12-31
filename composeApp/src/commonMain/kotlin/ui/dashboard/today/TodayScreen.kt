package ui.dashboard.today

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import data.daylight.SharedLine
import data.daylight.typedMoment
import kotlinx.coroutines.launch
import ui.VerticalFold
import ui.component.RESTING_SCALE
import ui.component.TimeRuler
import ui.component.TimeRulerState
import ui.component.TimeRulerWidth
import ui.component.TouchTarget
import ui.component.TypedTime
import ui.component.ZOOMED_OUT_SCALE
import ui.component.bottomEdge
import ui.verticalFold
import ui.who.WhoItsForEffects
import ui.who.WhoItsForSheet
import ui.who.WhoItsForSheetState
import ui.who.rememberWhoItsForSheetState
import ui.windowPosture
import kotlin.math.roundToInt
import kotlin.time.Instant

private val PanelWidth = 400.dp

/** The text of the second column starts at least this far after the fold. */
private val ColumnAfterFold = 24.dp

/** What the ruler has under it, before the button or the end of the screen. */
private val RulerEnd = 24.dp

/** Half folded, your time in one half may only make the times in the other larger if a few people still fit. */
private const val RoomForPeople = 240f

/** The list goes on until just behind the sheet, and the ruler ends 14 above it. */
private val SheetOverlap = 10.dp

/**
 * @param isChoosingWho whether "Who's it for?" is open over it
 * @param onOpenPerson with an id to edit them, or null to add someone
 * @param onOpenShare with the time on screen, or null while that's the present
 * @param onDarkTextChange whether text is dark, which the system bars have to match
 */
@Composable
fun TodayScreen(
    state: TodayUiState,
    isDark: Boolean,
    isChoosingWho: Boolean,
    onAction: (TodayAction) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWho: () -> Unit,
    onCloseWho: () -> Unit,
    onOpenPerson: (id: String?) -> Unit,
    onOpenShare: (moment: Instant?) -> Unit,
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

    val sheet = rememberWhoItsForSheetState()
    val whoFocus = remember { FocusRequester() }
    WhoItsForEffects(
        isOpen = isChoosingWho,
        openedFrom = whoFocus,
        onOpened = { onAction(TodayAction.OnWhoOpened) },
        onClosed = { onAction(TodayAction.OnWhoClosed) },
        onClose = onCloseWho,
    )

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
        isChoosingWho = isChoosingWho,
        whoFocus = whoFocus,
        openWho = onOpenWho,
        openSettings = {
            onAction(TodayAction.OnOtherScreenOpened)
            onOpenSettings()
        },
        openPerson = {
            onAction(TodayAction.OnOtherScreenOpened)
            onOpenPerson(it)
        },
        openShare = {
            // A time that's still being typed is the one to share.
            val typed = typedTime.finish()?.let { typedMoment(it.digits, it.half, state.shown, state.zone) }
            if (typed != null) ruler.jumpTo(typed)
            onAction(TodayAction.OnOtherScreenOpened)
            onOpenShare(if (typed != null) ruler.shown else state.shown.takeIf { !state.isFollowingNow })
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
            val layout = rememberTodayLayout(bounds)
            val fold = verticalFold(windowPosture().hinges, bounds, LocalDensity.current.density)
            val hasShortRuler = layout == TodayLayout.Compact || layout == TodayLayout.Wide(isHeightCompact = true)
            LaunchedEffect(isChoosingWho, hasShortRuler) {
                ruler.restingScale = if (isChoosingWho && hasShortRuler) ZOOMED_OUT_SCALE else RESTING_SCALE
            }
            when (layout) {
                TodayLayout.Compact -> today.OnePane(sheet)
                is TodayLayout.Wide -> if (layout.isHeightCompact) today.SideBySide() else today.Large(fold)
                is TodayLayout.Book -> today.Book(layout)
                is TodayLayout.Tabletop -> today.Tabletop(layout)
            }
            // With room beside it, the ruler can stay as tall as it is.
            val isPanel = layout != TodayLayout.Compact
            WhoItsForSheet(
                state = state.whoItsFor,
                sheet = sheet,
                isOpen = isChoosingWho,
                isPanel = isPanel,
                colors = { colors.palette },
                onEveryoneClick = { onAction(TodayAction.OnEveryoneTicked) },
                onPersonClick = { onAction(TodayAction.OnPersonTicked(it)) },
                onClose = onCloseWho,
                modifier = if (isPanel) Modifier.panelSize(layout, fold).align(Alignment.BottomStart) else Modifier,
            )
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
    val isChoosingWho: Boolean,
    val whoFocus: FocusRequester,
    val openWho: () -> Unit,
    val openSettings: () -> Unit,
    val openPerson: (id: String?) -> Unit,
    val openShare: () -> Unit,
)

/**
 * A portrait phone.
 *
 * @param sheet what to stay above, if it covers the full width
 */
@Composable
private fun Today.OnePane(sheet: WhoItsForSheetState) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val width = maxWidth
    val bottom = rememberBottomLayout(state, width)
    Column(Modifier.fillMaxSize()) {
        Header(width, lineEndsBefore = TimeRulerWidth)
        Box(Modifier.weight(1f)) {
            PeopleOrFirstOpen(hasOwnHint = !bottom.isHintBeside, modifier = Modifier.padding(end = TimeRulerWidth))
            Ruler(Modifier.align(Alignment.TopEnd))
        }
        Bottom(
            layout = bottom,
            // It's all behind the sheet when that's open, where a screen reader shouldn't find it.
            modifier = Modifier.growBehind(sheet).then(if (isChoosingWho) Modifier.clearAndSetSemantics {} else Modifier),
        )
    }
    if (!isChoosingWho) TodayUnderRuler(state, colors, bottom, backToNow)
}

/** Unfolded, a tablet or a computer: the ruler has the right side to itself, from top to bottom. */
@Composable
private fun Today.Large(fold: VerticalFold?) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val half = maxWidth / 2
    val width = maxWidth
    val sizes = rememberTodaySizes(width = fold?.start ?: half, mostTimeHeight(maxHeight), state.is24Hour)
    val rulerColumn = rulerColumn()
    // Your time and the first column of people stay before the fold, and the second starts after it.
    val middle = if (fold != null) {
        maxOf((fold.start + fold.end) / 2, fold.end - ColumnAfterFold)
    } else {
        middleWithoutFold(half, width - rulerColumn.forRuler, LocalDensity.current.fontScale.coerceAtLeast(1f))
    }
    val bottom = rememberBottomLayout(state, width, sizes.edge, rulerColumn = rulerColumn.forButton)
    Column(Modifier.fillMaxSize()) {
        Header(width - rulerColumn.forRuler, sizes, lineEndsBefore = rulerColumn.forRuler)
        PeopleOrFirstOpen(
            hasOwnHint = true,
            sizes = sizes,
            middle = middle,
            modifier = Modifier.weight(1f).padding(end = rulerColumn.forRuler),
        )
        Bottom(bottom)
    }
    Ruler(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, bottom = lastLineEdge + TouchTarget + 6.dp))
    BackToNowBesideIcons(state, colors, bottom, backToNow)
}

/** A phone on its side: too short for the list under the header. */
@Composable
private fun Today.SideBySide() = BoxWithConstraints(Modifier.fillMaxSize()) {
    val half = maxWidth / 2
    val bottom = rememberBottomLayout(state, half)
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize()) {
                Header(half)
                Spacer(Modifier.weight(1f))
                Bottom(bottom)
            }
            TodayUnderRuler(state, colors, bottom, backToNow)
        }
        PeopleBesideRuler(Modifier.weight(1f), hasOwnHint = !bottom.isHintBeside)
    }
}

/** Half folded like a book: people on the left, and what you do on the right. */
@Composable
private fun Today.Book(layout: TodayLayout.Book) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val sizes = rememberTodaySizes(layout.startPaneWidth, mostTimeHeight(maxHeight), state.is24Hour)
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(layout.startPaneWidth)) {
            Header(layout.startPaneWidth, sizes)
            PeopleOrFirstOpen(hasOwnHint = true, sizes = sizes, reachesBottom = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.width(layout.hingeWidth))
        BoxWithConstraints(Modifier.weight(1f)) {
            val bottom = rememberBottomLayout(state, maxWidth)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Ruler(Modifier.align(Alignment.TopEnd).padding(top = 12.dp))
                }
                Bottom(bottom)
            }
            // The other half already has the hint.
            if (state.isAwayFromNow) TodayUnderRuler(state, colors, bottom, backToNow)
        }
    }
}

/** Half folded on a table: your time stands up, and people and the ruler lie flat. */
@Composable
private fun Today.Tabletop(layout: TodayLayout.Tabletop) = Column(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.height(layout.topPaneHeight).fillMaxWidth()) {
        val width = maxWidth
        val bottom = rememberBottomLayout(state, width, rulerColumn = rulerColumn().forButton, isAboveFold = true)
        val sizes = rememberTodaySizes(width, layout.topPaneHeight.value - besidesTimeHeight(bottom), state.is24Hour)
        val aligned = bottom.copy(edge = sizes.edge)
        Column(Modifier.fillMaxSize()) {
            Header(width, sizes)
            Spacer(Modifier.weight(1f))
            Bottom(aligned)
        }
        BackToNowBesideIcons(state, colors, aligned, backToNow)
    }
    Spacer(Modifier.height(layout.hingeHeight))
    BoxWithConstraints(Modifier.weight(1f)) {
        // As large as in the other half, if that's what your time is there.
        val sizes = rememberTodaySizes(maxWidth, maxHeight.value - RoomForPeople, state.is24Hour)
        PeopleBesideRuler(Modifier.fillMaxSize(), hasOwnHint = true, sizes = sizes, middle = maxWidth / 2)
    }
}

/** The list and the ruler where nothing's under them, down to the bottom of the screen. */
@Composable
private fun Today.PeopleBesideRuler(
    modifier: Modifier,
    hasOwnHint: Boolean,
    sizes: TodaySizes = TodaySizes.Phone,
    middle: Dp? = null,
) = Box(modifier.fillMaxHeight()) {
    PeopleOrFirstOpen(
        // Level with "You" beside it.
        startsAt = 4.dp,
        hasOwnHint = hasOwnHint,
        sizes = sizes,
        middle = middle,
        reachesBottom = true,
        modifier = Modifier.padding(end = TimeRulerWidth),
    )
    Ruler(Modifier.align(Alignment.TopEnd).padding(bottom = (bottomEdge(RulerEnd) - RulerEnd).coerceAtLeast(0.dp)))
}

@Composable
private fun Today.Bottom(layout: BottomLayout, modifier: Modifier = Modifier) = TodayBottom(
    state = state,
    colors = colors,
    layout = layout,
    onSharedClick = { tap ->
        when (tap) {
            SharedLine.Tap.BackToNow -> backToNow()
            is SharedLine.Tap.GoTo -> glideTo(tap.moment)
        }
    },
    onBackToNow = backToNow,
    onUndo = undo,
    onOpenWho = openWho,
    onOpenSettings = openSettings,
    onOpenShare = openShare,
    onAdd = { openPerson(null) },
    whoFocus = whoFocus,
    modifier = modifier,
)

/**
 * Keeps the panel of "Who's it for?" to its own side of a fold. Where the list is beside the header, one wider than the
 * header's half would cut into people's names.
 */
internal fun Modifier.panelSize(todayLayout: TodayLayout, fold: VerticalFold?) = layout { measurable, constraints ->
    val room = when (todayLayout) {
        is TodayLayout.Book -> todayLayout.startPaneWidth.roundToPx()
        is TodayLayout.Wide if todayLayout.isHeightCompact -> constraints.maxWidth / 2
        else -> fold?.start?.roundToPx() ?: constraints.maxWidth
    }
    // Beside the list, all of the header goes behind it. A bit of a button sticking out looks broken.
    val coversHalf = todayLayout is TodayLayout.Wide && todayLayout.isHeightCompact
    val width = if (coversHalf) room else minOf(PanelWidth.roundToPx(), room)
    val height = if (todayLayout is TodayLayout.Tabletop) {
        constraints.maxHeight - (todayLayout.topPaneHeight + todayLayout.hingeHeight).roundToPx()
    } else {
        constraints.maxHeight
    }
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Grows with what the sheet covers, which leaves the list and the ruler the space above it. */
private fun Modifier.growBehind(sheet: WhoItsForSheetState) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val behindSheet = (sheet.covered - SheetOverlap.toPx()).roundToInt().coerceAtMost(constraints.maxHeight)
    val height = maxOf(placeable.height, behindSheet)
    layout(placeable.width, height) { placeable.place(0, height - placeable.height) }
}

@Composable
private fun Today.Header(width: Dp, sizes: TodaySizes = TodaySizes.Phone, lineEndsBefore: Dp = 0.dp) = TodayHeader(
    state = state,
    colors = colors,
    typedTime = typedTime,
    width = width,
    goTo = ruler::jumpTo,
    sizes = sizes,
    lineEndsBefore = lineEndsBefore,
)

/**
 * @param hasOwnHint the one-time hint goes at the end of the list, and not under the ruler
 * @param reachesBottom there's nothing under it but the edge of the screen
 */
@Composable
private fun Today.PeopleOrFirstOpen(
    hasOwnHint: Boolean,
    modifier: Modifier = Modifier,
    sizes: TodaySizes = TodaySizes.Phone,
    middle: Dp? = null,
    startsAt: Dp = if (sizes.isLarge) 20.dp else 12.dp,
    reachesBottom: Boolean = false,
) = Box(modifier.fillMaxSize().padding(bottom = 8.dp)) {
    if (state.people.isEmpty()) {
        FirstOpen(colors, sizes.edge, onAdd = { openPerson(null) })
    } else {
        TodayPeople(
            people = state.people,
            colors = colors,
            sizes = sizes,
            middle = middle,
            onClick = openPerson,
            startsAt = startsAt,
            endsAt = if (reachesBottom) bottomEdge(8.dp) else 0.dp,
            fadesOut = !isChoosingWho,
        )
        if (state.showsHint && hasOwnHint && !isChoosingWho) {
            WideHint(
                colors = colors,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = sizes.edge,
                        end = 16.dp,
                        bottom = if (reachesBottom) bottomEdge(18.dp) else 18.dp,
                    ),
            )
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
        modifier = modifier.padding(top = 4.dp, bottom = RulerEnd).width(TimeRulerWidth).fillMaxHeight(),
        onPress = {
            typedTime.discard()
            focusManager.clearFocus()
        },
    )
}
