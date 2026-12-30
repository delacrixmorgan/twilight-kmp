package ui.dashboard.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import data.daylight.HalfOfDay
import data.daylight.TimeText
import data.daylight.otherHalf
import data.daylight.typedMoment
import ui.ClearFocusOnKeyboardHidden
import ui.theme.twilightTextStyle
import kotlin.time.Instant

/** The big digits have some space of their own on the left, so they start a little before the rest. */
private val TimeEdge = 25.dp
private val HalfGap = 8.dp

/**
 * Your own time while you type another one. It goes there when you press Done or leave the field,
 * and nowhere if it isn't a time.
 */
@Stable
internal class TypedTime(private val goTo: (Instant) -> Unit) {
    var field by mutableStateOf<TextFieldState?>(null)
        private set
    var half by mutableStateOf<HalfOfDay?>(null)
        private set
    private var before = TimeText("", null)

    val isTyping get() = field != null

    fun start(time: TimeText) {
        before = time
        half = time.half
        field = TextFieldState(time.digits, initialSelection = TextRange(0, time.digits.length))
    }

    fun switchHalf() {
        half = if (half == HalfOfDay.Am) HalfOfDay.Pm else HalfOfDay.Am
    }

    fun finish(state: TodayUiState) {
        val typed = TimeText(field?.text?.toString() ?: return, half)
        discard()
        // Leaving it as it was isn't a wish to stay at that minute.
        if (typed != before) typedMoment(typed.digits, typed.half, state.shown, state.zone)?.let(goTo)
    }

    fun discard() {
        field = null
    }
}

/** @param lineEndsBefore how far from the right the line under it stops, to stay clear of the ruler */
@Composable
internal fun TodayHeader(
    state: TodayUiState,
    colors: TodayColors,
    typedTime: TypedTime,
    width: Dp,
    goTo: (Instant) -> Unit,
    modifier: Modifier = Modifier,
    lineEndsBefore: Dp = 0.dp,
) {
    val labelStyle = twilightTextStyle(17, FontWeight.Medium)
    val timeStyle = twilightTextStyle(72, letterSpacing = -0.045, lineHeight = 1.0)
    val halfStyle = twilightTextStyle(16, FontWeight.Medium)
    val isDistanceBeside = isDistanceBeside(state.is24Hour, width, timeStyle, halfStyle, labelStyle)

    val liftedBy = with(LocalDensity.current) { 2.dp.roundToPx() }

    @Composable
    fun Distance(modifier: Modifier) =
        BasicText(state.distance, modifier, style = labelStyle, color = { colors.palette.text }, softWrap = false)

    Column(modifier.fillMaxWidth()) {
        BasicText(
            text = state.yourLabel,
            modifier = Modifier.padding(start = Edge, top = 12.dp, end = Edge),
            style = labelStyle,
            color = { colors.palette.text },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth().padding(start = TimeEdge, end = Edge)) {
            YourTime(state, colors, typedTime, timeStyle)
            Half(state, colors, typedTime, halfStyle, goTo)
            if (isDistanceBeside) {
                Spacer(Modifier.weight(1f))
                Distance(Modifier.alignBy { it[LastBaseline] + liftedBy })
            }
        }
        if (isDistanceBeside) {
            Spacer(Modifier.height(18.dp))
        } else {
            Distance(Modifier.padding(start = Edge, top = 4.dp))
            Spacer(Modifier.height(8.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(end = lineEndsBefore)
                .height(1.dp)
                .drawBehind { drawRect(colors.palette.text, alpha = 0.7f) }
        )
    }
}

@Composable
private fun RowScope.YourTime(state: TodayUiState, colors: TodayColors, typedTime: TypedTime, style: TextStyle) {
    val field = typedTime.field
    if (field == null) {
        BasicText(
            text = state.yourTime.digits,
            modifier = Modifier
                .alignBy(LastBaseline)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = "Type a time to go there",
                ) { typedTime.start(state.yourTime) },
            style = style,
            color = { colors.palette.accent },
            softWrap = false,
        )
        return
    }

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(false) }
    ClearFocusOnKeyboardHidden()
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    BasicTextField(
        state = field,
        modifier = Modifier
            .alignBy(LastBaseline)
            .defaultMinSize(minWidth = 110.dp)
            .width(IntrinsicSize.Min)
            .drawBehind {
                val thickness = 2.dp.toPx()
                drawRect(colors.palette.accent, Offset(0f, size.height), Size(size.width, thickness))
            }
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (wasFocused && !it.isFocused) typedTime.finish(state)
                wasFocused = it.isFocused
            }
            .semantics { contentDescription = "Your time" },
        textStyle = style.copy(color = colors.palette.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        // Leaving the field is what finishes it.
        onKeyboardAction = { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.palette.accent),
    )
}

@Composable
private fun Half(
    state: TodayUiState,
    colors: TodayColors,
    typedTime: TypedTime,
    style: TextStyle,
    goTo: (Instant) -> Unit,
) {
    val half = (if (typedTime.isTyping) typedTime.half else state.yourTime.half) ?: return
    Box(
        Modifier
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClickLabel = "Switch between am and pm",
            ) {
                if (typedTime.isTyping) typedTime.switchHalf() else goTo(otherHalf(state.shown, state.zone))
            }
            .defaultMinSize(minHeight = TouchTarget)
            .padding(start = HalfGap, top = 11.dp, end = 8.dp),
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
        TimeEdge + widthOf("00:00", timeStyle) + half + distance + Edge <= width
    }
}
