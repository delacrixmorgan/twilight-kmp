package ui.dashboard.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import data.daylight.HalfOfDay
import data.daylight.otherHalf
import data.daylight.typedMoment
import kotlin.time.Instant
import ui.component.Edge
import ui.component.TouchTarget
import ui.component.TypedTime
import ui.component.TypedTimeField
import ui.component.focusOutline
import ui.theme.twilightTextStyle

internal val HalfGap = 8.dp

// On iPhone and the web, exactly 1 counts as none and gives the font's own, a third taller.
@Composable
internal fun yourTimeStyle(size: Int) = twilightTextStyle(size, letterSpacing = -0.045, lineHeight = 1.01)

/** @param lineEndsBefore how far from the right the line under it stops, to stay clear of the ruler */
@Composable
internal fun TodayHeader(
    state: TodayUiState,
    colors: TodayColors,
    typedTime: TypedTime,
    width: Dp,
    goTo: (Instant) -> Unit,
    modifier: Modifier = Modifier,
    sizes: TodaySizes = TodaySizes.Phone,
    lineEndsBefore: Dp = 0.dp,
) {
    val labelStyle = twilightTextStyle(17, FontWeight.Medium)
    val timeStyle = yourTimeStyle(sizes.time)
    val halfStyle = twilightTextStyle(16, FontWeight.Medium)
    val isDistanceBeside = !sizes.isLarge && isDistanceBeside(state.is24Hour, width, timeStyle, halfStyle, labelStyle)

    val liftedBy = with(LocalDensity.current) { 2.dp.roundToPx() }

    @Composable
    fun Distance(modifier: Modifier) =
        BasicText(state.distance, modifier, style = labelStyle, color = { colors.palette.text }, softWrap = false)

    Column(modifier.fillMaxWidth()) {
        BasicText(
            text = state.yourLabel,
            modifier = Modifier.padding(start = sizes.edge, top = if (sizes.isLarge) 24.dp else 12.dp, end = Edge),
            style = labelStyle,
            color = { colors.palette.text },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(if (sizes.isLarge) 4.dp else 2.dp))
        Row(Modifier.fillMaxWidth().padding(start = sizes.timeEdge, end = Edge)) {
            YourTime(state, colors, typedTime, timeStyle, goTo)
            Half(state, colors, typedTime, halfStyle, sizes, goTo)
            if (isDistanceBeside) {
                Spacer(Modifier.weight(1f))
                Distance(Modifier.alignBy { it[LastBaseline] + liftedBy })
            }
        }
        if (isDistanceBeside) {
            Spacer(Modifier.height(18.dp))
        } else {
            Distance(Modifier.padding(start = sizes.edge, top = if (sizes.isLarge) 12.dp else 4.dp))
            Spacer(Modifier.height(if (sizes.isLarge) 31.dp else 8.dp))
        }
        // From the edge of the screen, even if a camera keeps everything else away from there.
        val besideScreen = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .getLeft(LocalDensity.current, LayoutDirection.Ltr).toFloat()
        Box(
            Modifier
                .fillMaxWidth()
                .padding(end = lineEndsBefore)
                .height(1.dp)
                .drawBehind {
                    drawRect(colors.palette.text, Offset(-besideScreen, 0f), Size(size.width + besideScreen, size.height), alpha = 0.7f)
                }
        )
    }
}

@Composable
private fun RowScope.YourTime(
    state: TodayUiState,
    colors: TodayColors,
    typedTime: TypedTime,
    style: TextStyle,
    goTo: (Instant) -> Unit,
) {
    val field = typedTime.field
    if (field == null) {
        BasicText(
            text = state.yourTime.digits,
            modifier = Modifier
                .alignBy(LastBaseline)
                .focusOutline({ colors.palette.text })
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Type a time to go there",
                ) { typedTime.start(state.yourTime) }
                .clearAndSetSemantics { contentDescription = "Your time, ${state.yourTime}" },
            style = style,
            color = { colors.palette.accent },
            softWrap = false,
        )
        return
    }

    TypedTimeField(
        field = field,
        description = "Your time",
        style = style,
        color = colors.palette.accent,
        // Leaving it as it was isn't a wish to stay at that minute.
        onLeave = {
            typedTime.finish()?.let { typedMoment(it.digits, it.half, state.shown, state.zone) }?.let(goTo)
        },
        modifier = Modifier
            .alignBy(LastBaseline)
            .defaultMinSize(minWidth = with(LocalDensity.current) { style.fontSize.toDp() } * 1.5f)
            .width(IntrinsicSize.Min)
            .drawBehind {
                val thickness = 2.dp.toPx()
                drawRect(colors.palette.accent, Offset(0f, size.height), Size(size.width, thickness))
            },
    )
}

@Composable
private fun Half(
    state: TodayUiState,
    colors: TodayColors,
    typedTime: TypedTime,
    style: TextStyle,
    sizes: TodaySizes,
    goTo: (Instant) -> Unit,
) {
    val half = (if (typedTime.isTyping) typedTime.half else state.yourTime.half) ?: return
    Box(
        Modifier
            .focusOutline({ colors.palette.text })
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClickLabel = "Switch between am and pm",
            ) {
                if (typedTime.isTyping) typedTime.switchHalf() else goTo(otherHalf(state.shown, state.zone))
            }
            .defaultMinSize(minHeight = TouchTarget)
            .padding(start = HalfGap, top = sizes.halfTop, end = 8.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        BasicText(half.label, style = style, color = { colors.palette.accent }, softWrap = false)
    }
}

/** Goes by the widest time and distance, so that nothing jumps while time moves. */
@Composable
private fun isDistanceBeside(
    is24Hour: Boolean,
    width: Dp,
    timeStyle: TextStyle,
    halfStyle: TextStyle,
    distanceStyle: TextStyle,
): Boolean {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(is24Hour, width, timeStyle, halfStyle, distanceStyle, density) {
        fun widthOf(text: String, style: TextStyle) =
            with(density) { textMeasurer.measure(text, style, softWrap = false).size.width.toDp() }

        val half = if (is24Hour) 0.dp else HalfGap + widthOf(HalfOfDay.Pm.label, halfStyle)
        val distance = maxOf(widthOf("+23 h 55 min", distanceStyle), widthOf("+1 day 23 h", distanceStyle))
        TodaySizes.Phone.timeEdge + widthOf("00:00", timeStyle) + half + distance + Edge <= width
    }
}
