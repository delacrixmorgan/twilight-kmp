package ui.dashboard.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import data.daylight.SharedLine
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_add
import twilight.composeapp.generated.resources.ic_settings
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
internal data class BottomLayout(val isStacked: Boolean, val isHintBeside: Boolean)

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

@Composable
internal fun rememberBottomLayout(state: TodayUiState, width: Dp): BottomLayout {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val who = whoStyle
    val button = buttonStyle
    val hint = hintStyle
    val icons = iconsWidth(ICONS)
    return remember(state.whoCounts, state.is24Hour, width, density, who, button, hint, icons) {
        with(density) {
            fun widthOf(text: String, style: TextStyle) =
                textMeasurer.measure(text, style, softWrap = false).size.width.toDp()

            val beside = (width - Edge - TextGap - icons).coerceAtLeast(0.dp)
            val longest = if (state.is24Hour) "Awake Wed 00:00\u201300:00" else "Awake Wed 11:30 am\u201312:30 pm"
            bottomLayout(
                width = width.value,
                who = state.whoCounts?.let { widthOf(it, who) }?.value ?: 0f,
                button = (widthOf(BACK_TO_NOW, button) + buttonPadding(isStacked = false) * 2).value,
                hint = HintLines.maxOf { widthOf(it, hint) }.value,
                sharedHeight = textMeasurer
                    .measure(longest, who, constraints = Constraints(maxWidth = beside.roundToPx()))
                    .size.height.toDp().value,
            )
        }
    }
}

@Composable
private fun iconsWidth(count: Int): Dp = iconTouchSize * count + iconGap * (count - 1) + IconsEdge

/** Icons keep the same distance as they grow, until they touch. */
private val iconGap: Dp
    @Composable get() = (TouchTarget + IconGap - iconTouchSize).coerceAtLeast(0.dp)

/** How far the bottom of the last line is from the bottom of the window. */
private val bottomEdge: Dp
    @Composable get() =
        (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp).coerceAtLeast(26.dp)

@Composable
internal fun TodayBottom(
    state: TodayUiState,
    colors: TodayColors,
    layout: BottomLayout,
    onSharedClick: (SharedLine.Tap) -> Unit,
    onBackToNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = whoStyle

    @Composable
    fun Who() = Box(
        Modifier.heightIn(min = TouchTarget).padding(start = Edge, end = Edge, bottom = if (layout.isStacked) 0.dp else 5.dp),
        contentAlignment = if (layout.isStacked) Alignment.CenterStart else Alignment.BottomStart,
    ) {
        state.whoCounts?.let { BasicText(it, style = style, color = { colors.palette.text }) }
    }

    @Composable
    fun Icons() = Row(Modifier.padding(end = IconsEdge), Arrangement.spacedBy(iconGap)) {
        IconAction(Res.drawable.ic_settings, "Settings", colors, onOpenSettings)
        IconAction(Res.drawable.ic_add, "Add someone", colors, onAdd)
    }

    Column(modifier.fillMaxWidth().padding(bottom = bottomEdge)) {
        Who()
        if (layout.isStacked) {
            Shared(state.sharedLine, colors, style, onSharedClick, Modifier.padding(end = Edge))
            Row(Modifier.fillMaxWidth().padding(top = IconGap), verticalAlignment = Alignment.CenterVertically) {
                if (state.isAwayFromNow) BackToNow(colors, isStacked = true, onBackToNow, Modifier.padding(start = Edge))
                Spacer(Modifier.weight(1f))
                Icons()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Shared(state.sharedLine, colors, style, onSharedClick, Modifier.weight(1f).padding(end = TextGap))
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
    val modifier = Modifier.align(Alignment.BottomEnd).padding(end = Edge, bottom = bottomEdge + 56.dp)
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
    colors = colors,
    onClick = onClick,
    modifier = modifier,
)

@Composable
private fun Shared(
    line: SharedLine?,
    colors: TodayColors,
    style: TextStyle,
    onClick: (SharedLine.Tap) -> Unit,
    modifier: Modifier,
) {
    val tap = line?.tap
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier.heightIn(min = TouchTarget), contentAlignment = Alignment.CenterStart) {
        if (line == null) return@Box
        Box(
            Modifier
                .then(if (tap == null) Modifier else Modifier.clickable(role = Role.Button) { onClick(tap) })
                .heightIn(min = TouchTarget)
                .padding(start = Edge),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(
                text = line.text,
                modifier = Modifier.drawBehind {
                    val lines = textLayout.takeIf { tap != null } ?: return@drawBehind
                    // Lower than the font's own underline, and thinner.
                    for (index in 0 until lines.lineCount) {
                        val left = lines.getLineLeft(index)
                        drawRect(
                            color = colors.palette.text,
                            topLeft = Offset(left, lines.getLineBaseline(index) + 4.dp.toPx()),
                            size = Size(lines.getLineRight(index) - left, 1.dp.toPx()),
                        )
                    }
                },
                style = style,
                color = { colors.palette.text },
                onTextLayout = { textLayout = it },
            )
        }
    }
}
