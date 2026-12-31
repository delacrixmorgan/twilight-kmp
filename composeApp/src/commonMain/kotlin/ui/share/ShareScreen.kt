package ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.touchlab.kermit.Logger
import data.daylight.ShareCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ui.component.BackRow
import ui.component.Edge
import ui.component.FilledButton
import ui.component.OutlinedButton
import ui.component.ScreenTitle
import ui.component.TouchTarget
import ui.component.bottomEdge
import ui.component.fadeOutAbove
import ui.component.fadeOutBelow
import ui.component.wideButtonHeight
import ui.dashboard.today.TodayLayout
import ui.dashboard.today.panelSize
import ui.dashboard.today.rememberTodayLayout
import ui.theme.lightColors
import ui.theme.marigold
import ui.theme.mixChannels
import ui.theme.twilightTextStyle
import ui.verticalFold
import ui.who.WhoCountsLine
import ui.who.WhoItsForEffects
import ui.who.WhoItsForSheet
import ui.who.rememberWhoItsForSheetState
import ui.windowPosture
import kotlin.math.roundToInt

/** Midnight's, in both themes and at any time, so the card is the only thing with a colour of its own. */
internal val ShareColors = lightColors(marigold(minuteOfDay = 0))

/** At night the card is as dark as the screen around it. */
private val CardLine = mixChannels(ShareColors.background, ShareColors.text, 0.28f)

/** On a wide screen the lines start under where your time is on Today, as on the screens to fill in. */
private val WideStart = 12.dp

/** Smaller than this, the names on the card are too hard to read, and it scrolls instead. */
private const val SMALLEST_CARD = 0.7f
private const val LARGEST_CARD = 1.3f

/** Settles a time with people who may not have the app. */
@Composable
fun ShareScreen(
    state: ShareUiState,
    isChoosingWho: Boolean,
    onAction: (ShareAction) -> Unit,
    onOpenWho: () -> Unit,
    onCloseWho: () -> Unit,
    onBack: () -> Unit,
) = Box(Modifier.fillMaxSize().background(ShareColors.background)) {
    val card = state.card ?: return@Box

    val sheet = rememberWhoItsForSheetState()
    val whoFocus = remember { FocusRequester() }
    WhoItsForEffects(
        isOpen = isChoosingWho,
        openedFrom = whoFocus,
        onOpened = { onAction(ShareAction.OnWhoOpened) },
        onClosed = { onAction(ShareAction.OnWhoClosed) },
        onClose = onCloseWho,
    )

    var bounds by remember { mutableStateOf<Rect?>(null) }
    CompositionLocalProvider(LocalContentColor provides ShareColors.text) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .onGloballyPositioned { bounds = it.boundsInWindow() }
        ) {
            val layout = rememberTodayLayout(bounds)
            val fold = verticalFold(windowPosture().hinges, bounds, LocalDensity.current.density)
            val isPanel = layout != TodayLayout.Compact

            @Composable
            fun Title() = ScreenTitle("Share this time", ShareColors, minHeight = TouchTarget)

            @Composable
            fun Who() = Box(Modifier.focusRequester(whoFocus)) { WhosOnIt(state, onOpenWho) }

            // A sheet across the screen covers them, where a screen reader shouldn't find them.
            val behindSheet = if (isChoosingWho && !isPanel) Modifier.clearAndSetSemantics {} else Modifier

            if (isPanel) {
                SideBySide(
                    card = card,
                    layout = layout,
                    split = fold?.start,
                    foldWidth = fold?.let { it.end - it.start } ?: 0.dp,
                    onBack = onBack,
                    title = { Title() },
                    who = { Who() },
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    BackRow(ShareColors, onBack = onBack)
                    val scrollState = rememberScrollState()
                    Column(
                        Modifier
                            .weight(1f)
                            .fadeOutAbove { scrollState.canScrollBackward }
                            .fadeOutBelow { scrollState.canScrollForward }
                            .verticalScroll(scrollState)
                    ) {
                        Title()
                        Who()
                        CardOnScreen(card, Modifier.padding(start = Edge, top = 8.dp, end = Edge, bottom = 8.dp).then(behindSheet))
                    }
                    ShareButtons(card, behindSheet)
                }
            }
            WhoItsForSheet(
                state = state.whoItsFor,
                sheet = sheet,
                isOpen = isChoosingWho,
                isPanel = isPanel,
                colors = { ShareColors },
                onEveryoneClick = { onAction(ShareAction.OnEveryoneTicked) },
                onPersonClick = { onAction(ShareAction.OnPersonTicked(it)) },
                onClose = onCloseWho,
                modifier = if (isPanel) Modifier.panelSize(layout, fold).align(Alignment.BottomStart) else Modifier,
            )
        }
    }
}

/**
 * Wide screens, phones on their side and anything half folded: what you do on the left and the card on the
 * right, with any fold between them. On a table, the card and the title stand up and the buttons lie flat.
 *
 * @param split where the left side ends, if that isn't in the middle
 */
@Composable
private fun SideBySide(
    card: ShareCard,
    layout: TodayLayout,
    split: Dp?,
    foldWidth: Dp,
    onBack: () -> Unit,
    title: @Composable () -> Unit,
    who: @Composable () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val standing = layout as? TodayLayout.Tabletop
    val bottom = bottomEdge(28.dp)
    val height = maxHeight
    val startWidth = split ?: (maxWidth / 2)
    val cardBottom = if (standing == null) bottom else 16.dp
    val cardRoom = (standing?.topPaneHeight ?: height) - 16.dp - cardBottom
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(startWidth).fillMaxHeight().padding(start = WideStart)) {
            Column(if (standing == null) Modifier.weight(1f) else Modifier.height(standing.topPaneHeight)) {
                BackRow(ShareColors, onBack = onBack)
                val scrollState = rememberScrollState()
                Column(
                    Modifier
                        .fadeOutBelow { scrollState.canScrollForward }
                        .verticalScroll(scrollState)
                ) {
                    title()
                    who()
                }
            }
            if (standing != null) Spacer(Modifier.weight(1f))
            ShareButtons(card)
        }
        Spacer(Modifier.width(foldWidth))
        val scrollState = rememberScrollState()
        Box(
            Modifier
                .weight(1f)
                .height(standing?.topPaneHeight ?: height)
                .fadeOutAbove { scrollState.canScrollBackward }
                .fadeOutBelow { scrollState.canScrollForward }
                .verticalScroll(scrollState)
                .padding(start = Edge, top = 16.dp, end = Edge, bottom = cardBottom)
                .heightIn(min = cardRoom),
            contentAlignment = Alignment.Center,
        ) {
            CardOnScreen(card, maxHeight = cardRoom)
        }
    }
}

/** Says who's on the card, so that nobody is shared by accident. */
@Composable
private fun WhosOnIt(state: ShareUiState, onOpenWho: () -> Unit) {
    val text = state.whoCounts ?: return
    val style = twilightTextStyle(17, FontWeight.Medium)
    if (state.canChooseWho) {
        WhoCountsLine(text, { ShareColors }, style, Edge, onOpenWho)
    } else {
        Box(Modifier.heightIn(min = TouchTarget).padding(horizontal = Edge), contentAlignment = Alignment.CenterStart) {
            BasicText(text, style = style, color = { ShareColors.text })
        }
    }
}

/** @param maxHeight what it should fit in, unless that would make it too small */
@Composable
private fun CardOnScreen(card: ShareCard, modifier: Modifier = Modifier, maxHeight: Dp = Dp.Infinity) = ShareCardPicture(
    card = card,
    sizes = ShareCardSizes.OnScreen,
    modifier = modifier
        .clearAndSetSemantics { contentDescription = card.toText() }
        .scaledToFit(maxHeight)
        .border(1.dp, CardLine),
)

/** Grows and shrinks as a picture does, with everything on it. */
private fun Modifier.scaledToFit(maxHeight: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val byHeight = if (maxHeight == Dp.Infinity) LARGEST_CARD else maxHeight.toPx() / placeable.height
    val scale = minOf(
        constraints.maxWidth.toFloat() / placeable.width,
        byHeight.coerceIn(SMALLEST_CARD, LARGEST_CARD),
    )
    layout((placeable.width * scale).roundToInt(), (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun ShareButtons(card: ShareCard, modifier: Modifier = Modifier) = Column(
    modifier = modifier.fillMaxWidth().padding(start = Edge, top = 16.dp, end = Edge, bottom = bottomEdge(28.dp)),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    val scope = rememberCoroutineScope()
    val style = twilightTextStyle(17, FontWeight.SemiBold)
    val height = wideButtonHeight(style)

    val picture = rememberCardToSend(card)
    val sharer = rememberPictureSharer()
    var isSending by remember { mutableStateOf(false) }
    var buttonBounds by remember { mutableStateOf(Rect.Zero) }
    FilledButton(
        text = "Share picture",
        style = style,
        height = height,
        padding = 24.dp,
        colors = { ShareColors },
        onClick = {
            // A second tap would open a second share sheet.
            if (!isSending) scope.launch {
                isSending = true
                attempt("share the picture") { sharer.share(picture.toImageBitmap().toPng(), card.fileName, buttonBounds) }
                isSending = false
            }
        },
        modifier = Modifier.fillMaxWidth().onGloballyPositioned { buttonBounds = it.boundsInWindow() },
    )

    val clipboard = LocalClipboard.current
    val text = card.toText()
    var copied by remember { mutableStateOf<String?>(null) }
    OutlinedButton(
        // Only while that's still what was copied: the time and who's on it can change.
        text = if (copied == text) "Copied" else "Copy as text",
        style = style,
        height = height,
        padding = 24.dp,
        colors = { ShareColors },
        onClick = {
            scope.launch {
                attempt("copy the text") {
                    clipboard.setClipEntry(plainTextClip(text))
                    copied = text
                }
            }
        },
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** What the system does with it is out of our hands, and it's no reason to close the app. */
private suspend fun attempt(what: String, block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.w(e) { "Couldn't $what" }
    }
}
