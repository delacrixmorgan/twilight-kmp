package ui.dashboard.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import data.daylight.SharedLine
import org.jetbrains.compose.resources.painterResource
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_add
import twilight.composeapp.generated.resources.ic_choose
import twilight.composeapp.generated.resources.ic_settings
import ui.component.Edge
import ui.component.FilledButton
import ui.component.IconAction
import ui.component.TouchTarget
import ui.component.UnderlinedText
import ui.component.bottomEdge
import ui.component.focusOutline
import ui.component.iconSize
import ui.component.iconTouchSize
import ui.theme.twilightTextStyle

private const val BACK_TO_NOW = "Back to now"
private val HintLines = listOf(
    "Drag or tap to move time,",
    "or tap your own time to type it.",
    "Thick lines: you\u2019re both awake.",
)

/** With Share, which arrives in phase 7, so the arrangement won't change then. */
private const val ICONS = 3
private val IconGap = 4.dp

/** Each icon has space of its own around it, so the last one ends closer to the side than text does. */
private val IconsEdge = 18.dp
private val TextGap = 8.dp

private val whoStyle @Composable get() = twilightTextStyle(17, FontWeight.Medium)
private val buttonStyle @Composable get() = twilightTextStyle(16, FontWeight.SemiBold, growsTo = 1.5f)
private val hintStyle @Composable get() = twilightTextStyle(14, FontWeight.Medium, lineHeight = 20.0 / 14)

private fun buttonPadding(isStacked: Boolean) = if (isStacked) 16.dp else 18.dp

/**
 * How the bottom of Today is arranged.
 *
 * @param isStacked both lines go above the icons, with "Back to now" at the left end of the icon row.
 * Otherwise they're beside the icons and the button.
 * @param isHintBeside the hint fits where "Back to now" will appear
 */
internal data class BottomLayout(
    val isStacked: Boolean,
    val isHintBeside: Boolean,
    /** Where the lines start, from the left. */
    val edge: Dp = Edge,
    /** What's to the right of the icons. */
    val iconsEdge: Dp = IconsEdge,
    /** "Back to now" has a place of its own, at the right of the icons. */
    val isButtonApart: Boolean = false,
    /** It ends at a fold, and not at the bottom of the screen. */
    val isAboveFold: Boolean = false,
)

/**
 * All in dp, and for the longest wording possible, so the arrangement never changes while time moves.
 *
 * @param who how wide the line saying who counts is
 * @param sharedHeight how tall the line about shared hours gets, wrapped beside the icons
 */
internal fun bottomLayout(width: Float, who: Float, button: Float, hint: Float, sharedHeight: Float): BottomLayout {
    val besideWho = width - Edge.value * 2 - TextGap.value - who
    val isStacked = button > besideWho || sharedHeight > TouchTarget.value
    return BottomLayout(isStacked, isHintBeside = !isStacked && hint <= besideWho)
}

/** @param rulerColumn what "Back to now" takes up at the right, where there's room for it beside the icons */
@Composable
internal fun rememberBottomLayout(
    state: TodayUiState,
    width: Dp,
    edge: Dp = Edge,
    rulerColumn: Dp? = null,
    isAboveFold: Boolean = false,
): BottomLayout {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val who = whoStyle
    val button = buttonStyle
    val hint = hintStyle
    val iconsEdge = rulerColumn ?: IconsEdge
    val icons = iconsWidth(ICONS) + iconsEdge
    val arrow = if (state.canChooseWho) ChooseIconGap + chooseIconSize else 0.dp
    return remember(state.whoCounts, state.is24Hour, width, density, who, button, hint, icons, arrow, edge, isAboveFold) {
        with(density) {
            fun widthOf(text: String, style: TextStyle) =
                textMeasurer.measure(text, style, softWrap = false).size.width.toDp()

            val beside = (width - edge - TextGap - icons).coerceAtLeast(0.dp)
            val longest = if (state.is24Hour) "Awake Wed 00:00\u201300:00" else "Awake Wed 11:30 am\u201312:30 pm"
            val sharedHeight = textMeasurer
                .measure(longest, who, constraints = Constraints(maxWidth = beside.roundToPx()))
                .size.height.toDp()
            if (rulerColumn != null) {
                return@remember BottomLayout(
                    isStacked = sharedHeight > TouchTarget,
                    isHintBeside = false,
                    edge = edge,
                    iconsEdge = iconsEdge,
                    isButtonApart = true,
                    isAboveFold = isAboveFold,
                )
            }
            bottomLayout(
                width = width.value,
                who = state.whoCounts?.let { widthOf(it, who) + arrow }?.value ?: 0f,
                button = (widthOf(BACK_TO_NOW, button) + buttonPadding(isStacked = false) * 2).value,
                hint = HintLines.maxOf { widthOf(it, hint) }.value,
                sharedHeight = sharedHeight.value,
            ).copy(edge = edge, isAboveFold = isAboveFold)
        }
    }
}

@Composable
private fun iconsWidth(count: Int): Dp = iconTouchSize * count + iconGap * (count - 1)

/** Icons keep the same distance as they grow, until they touch. */
private val iconGap: Dp
    @Composable get() = (TouchTarget + IconGap - iconTouchSize).coerceAtLeast(0.dp)

/** How far the bottom of the last line is from the bottom of the window. */
internal val lastLineEdge: Dp
    @Composable get() = bottomEdge(LastLineEdge)
private val LastLineEdge = 26.dp

private val BottomLayout.lastLine: Dp
    @Composable get() = if (isAboveFold) LastLineEdge else lastLineEdge

/** How much of a pane with your time at its top and these lines at its bottom isn't for the time itself, in dp. */
@Composable
internal fun besidesTimeHeight(layout: BottomLayout): Float {
    val line = with(LocalDensity.current) { (whoStyle.fontSize * 1.2).toDp() }
    val sharedAndIcons = if (layout.isStacked) maxOf(line, TouchTarget) + IconGap + iconTouchSize else TouchTarget
    val lines = maxOf(line, TouchTarget) + sharedAndIcons + LastLineEdge
    val header = 24.dp + line + 4.dp + 12.dp + line + 31.dp
    return (header + 8.dp + lines).value
}

/** On a large screen the ruler and "Back to now" have a column of their own at the right. */
internal data class RulerColumn(val forRuler: Dp, val forButton: Dp)

@Composable
internal fun rulerColumn() = RulerColumn(forRuler = 120.dp, forButton = maxOf(160.dp, Edge + backToNowWidth() + 6.dp))

/** The arrow is drawn at 20 where other icons are 24, and grows along with them. */
private val chooseIconSize: Dp
    @Composable get() = iconSize * (20f / 24)
private val ChooseIconGap = 2.dp

@Composable
internal fun TodayBottom(
    state: TodayUiState,
    colors: TodayColors,
    layout: BottomLayout,
    onSharedClick: (SharedLine.Tap) -> Unit,
    onBackToNow: () -> Unit,
    onUndo: () -> Unit,
    onOpenWho: () -> Unit,
    onOpenSettings: () -> Unit,
    onAdd: () -> Unit,
    whoFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val style = whoStyle
    val hasButtonBeside = state.isAwayFromNow && !layout.isStacked && !layout.isButtonApart

    @Composable
    fun Who() = Box(
        Modifier.focusRequester(whoFocus).heightIn(min = TouchTarget),
        contentAlignment = if (layout.isStacked) Alignment.CenterStart else Alignment.BottomStart,
    ) {
        val padding = Modifier.padding(start = layout.edge, end = Edge, bottom = if (layout.isStacked) 0.dp else 5.dp)
        when {
            state.removedName != null -> Box(padding) {
                Removed(state.removedName, colors, style, endsBefore = if (hasButtonBeside) TextGap + backToNowWidth() else 0.dp)
            }
            state.whoCounts == null -> {}
            state.canChooseWho -> WhoCounts(state.whoCounts, colors, style, layout, onOpenWho)
            else -> BasicText(state.whoCounts, padding, style = style, color = { colors.palette.text })
        }
    }

    @Composable
    fun Shared(modifier: Modifier) {
        val tap = state.sharedLine?.tap
        if (state.removedName != null) {
            BottomLine("Undo", colors, style, layout.edge, modifier, onUndo)
        } else {
            BottomLine(state.sharedLine?.text, colors, style, layout.edge, modifier, onClick = tap?.let { { onSharedClick(it) } })
        }
    }

    @Composable
    fun Icons() = Row(Modifier.padding(end = layout.iconsEdge), Arrangement.spacedBy(iconGap)) {
        IconAction(Res.drawable.ic_settings, "Settings", { colors.palette }, onOpenSettings)
        IconAction(Res.drawable.ic_add, "Add someone", { colors.palette }, onAdd)
    }

    Column(modifier.fillMaxWidth().padding(bottom = layout.lastLine)) {
        Who()
        if (layout.isStacked) {
            Shared(Modifier.padding(end = Edge))
            Row(Modifier.fillMaxWidth().padding(top = IconGap), verticalAlignment = Alignment.CenterVertically) {
                if (state.isAwayFromNow && !layout.isButtonApart) {
                    BackToNow(colors, isStacked = true, onBackToNow, Modifier.padding(start = layout.edge))
                }
                Spacer(Modifier.weight(1f))
                Icons()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Shared(Modifier.weight(1f).padding(end = TextGap))
                Icons()
            }
        }
    }
}

/** What sits under the ruler when the lines are beside the icons: the button, or the hint about it. */
@Composable
internal fun BoxScope.TodayUnderRuler(
    state: TodayUiState,
    colors: TodayColors,
    layout: BottomLayout,
    onBackToNow: () -> Unit,
) {
    if (layout.isStacked) return
    val modifier = Modifier.align(Alignment.BottomEnd).padding(end = Edge, bottom = layout.lastLine + 56.dp)
    when {
        state.isAwayFromNow -> BackToNow(colors, isStacked = false, onBackToNow, modifier)
        state.showsHint && layout.isHintBeside -> BasicText(
            text = HintLines.joinToString("\n"),
            modifier = modifier,
            style = hintStyle.copy(textAlign = TextAlign.End),
            color = { colors.palette.text },
        )
    }
}

/** For a screen wide enough to have it on the last line, at the right of the icons. */
@Composable
internal fun BoxScope.BackToNowBesideIcons(
    state: TodayUiState,
    colors: TodayColors,
    layout: BottomLayout,
    onClick: () -> Unit,
) {
    if (!state.isAwayFromNow) return
    val modifier = Modifier.align(Alignment.BottomEnd).padding(end = Edge, bottom = layout.lastLine)
    BackToNow(colors, isStacked = false, onClick, modifier)
}

/** For when it doesn't fit under the ruler: at the end of the list, which has one person in it. */
@Composable
internal fun WideHint(colors: TodayColors, modifier: Modifier = Modifier) =
    BasicText(HintLines.joinToString(" "), modifier, style = hintStyle, color = { colors.palette.text })

@Composable
private fun BackToNow(colors: TodayColors, isStacked: Boolean, onClick: () -> Unit, modifier: Modifier) = FilledButton(
    text = BACK_TO_NOW,
    style = buttonStyle,
    height = TouchTarget,
    padding = buttonPadding(isStacked),
    colors = { colors.palette },
    onClick = onClick,
    modifier = modifier,
)

@Composable
private fun backToNowWidth(): Dp {
    val textMeasurer = rememberTextMeasurer()
    val label = textMeasurer.measure(BACK_TO_NOW, buttonStyle, softWrap = false).size.width
    return with(LocalDensity.current) { label.toDp() } + buttonPadding(isStacked = false) * 2
}

/** Opens "Who's it for?", and gets the focus back when that closes. */
@Composable
private fun WhoCounts(text: String, colors: TodayColors, style: TextStyle, layout: BottomLayout, onClick: () -> Unit) {
    val inputMode = LocalInputModeManager.current
    val arrow = painterResource(Res.drawable.ic_choose)
    Row(
        modifier = Modifier
            // While touching, buttons can't be focused, and a screen reader would start again from the top.
            .focusProperties { canFocus = inputMode.inputMode == InputMode.Touch }
            .focusable()
            .focusOutline({ colors.palette.text }, inset = 4.dp)
            .clickable(role = Role.Button, onClickLabel = "Choose who it\u2019s for", onClick = onClick)
            .heightIn(min = TouchTarget)
            .padding(start = layout.edge, end = 8.dp, bottom = if (layout.isStacked) 0.dp else 5.dp),
        verticalAlignment = if (layout.isStacked) Alignment.CenterVertically else Alignment.Bottom,
    ) {
        BasicText(text, Modifier.weight(1f, fill = false), style = style, color = { colors.palette.text })
        Spacer(
            Modifier.padding(start = ChooseIconGap).size(chooseIconSize).drawBehind {
                with(arrow) { draw(size, colorFilter = ColorFilter.tint(colors.palette.text)) }
            }
        )
    }
}

/** "Mum removed", where only a long name gets shorter. */
@Composable
private fun Removed(name: String, colors: TodayColors, style: TextStyle, endsBefore: Dp) =
    Row(Modifier.padding(end = endsBefore).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        BasicText(
            text = name,
            modifier = Modifier.weight(1f, fill = false),
            style = style,
            color = { colors.palette.text },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BasicText(" removed", style = style, color = { colors.palette.text }, softWrap = false)
    }

/** @param onClick what tapping it does, which underlines it */
@Composable
private fun BottomLine(
    text: String?,
    colors: TodayColors,
    style: TextStyle,
    edge: Dp,
    modifier: Modifier,
    onClick: (() -> Unit)?,
) = Box(modifier.heightIn(min = TouchTarget), contentAlignment = Alignment.CenterStart) {
    if (text == null) return@Box
    Box(
        Modifier
            .then(if (onClick == null) Modifier else Modifier.focusOutline({ colors.palette.text }, inset = 4.dp).clickable(role = Role.Button, onClick = onClick))
            .heightIn(min = TouchTarget)
            .padding(start = edge, end = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (onClick == null) {
            BasicText(text, style = style, color = { colors.palette.text })
        } else {
            UnderlinedText(text, style, { colors.palette }, thickness = 1.dp)
        }
    }
}
