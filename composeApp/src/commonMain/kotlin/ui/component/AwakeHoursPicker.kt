package ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import data.daylight.AwakeHours
import data.daylight.HalfOfDay
import data.daylight.TimeText
import data.daylight.parseTime
import data.daylight.toText
import kotlinx.datetime.LocalTime
import ui.keepAboveKeyboard
import ui.theme.TwilightColors
import ui.theme.marigold
import ui.theme.twilightTextStyle

private val BarHeight = 40.dp
private val HandleWidth = 3.dp

/** How much taller a handle is than the bar, at the top and at the bottom. */
private val HandleOvershoot = 8.dp
private val TimeWidth = 116.dp
private val TimeHeight = 50.dp
private val HalfGap = 6.dp
private val BetweenTimes = 24.dp

/** The day's colours, from 3:00 to 3:00. */
private val DayColors = (0..96).map { step ->
    val share = step / 96f
    share to marigold(minuteOfDayAt(share))
}

/** The two times under the bar while one is being typed. Hold on to it to [finish] typing before saving. */
@Stable
class TypedAwakeHours {
    private val times = AwakeEnd.entries.associateWith { TypedTime() }

    internal operator fun get(end: AwakeEnd) = times.getValue(end)

    /** Stops typing, and gives [hours] with what was typed. What isn't a time is dropped. */
    fun finish(hours: AwakeHours): AwakeHours = AwakeEnd.entries.fold(hours, ::finish)

    internal fun finish(hours: AwakeHours, end: AwakeEnd): AwakeHours {
        val time = this[end].finish()?.let { parseTime(it.digits, it.half) } ?: return hours
        return hours.with(end, time.minuteOfDay)
    }
}

private val LocalTime.minuteOfDay get() = hour * 60 + minute

/** What the parts are called: "Wakes up" for someone else is "Wake up" for you. */
data class AwakeHoursLabels(val title: String, val wakesUp: String, val goesToSleep: String) {
    internal operator fun get(end: AwakeEnd) = if (end == AwakeEnd.WakesUp) wakesUp else goesToSleep
}

/** When someone is awake: a bar to drag either end of, and the two times to type them. */
@Composable
fun AwakeHoursPicker(
    hours: AwakeHours,
    typed: TypedAwakeHours,
    is24Hour: Boolean,
    labels: AwakeHoursLabels,
    colors: TwilightColors,
    onChange: (AwakeHours) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelStyle = fieldLabelStyle
    Column(modifier.fillMaxWidth()) {
        BasicText(labels.title, Modifier.padding(horizontal = Edge), style = labelStyle, color = { colors.text })
        Spacer(Modifier.height(10.dp))
        AwakeBar(hours, typed, is24Hour, labels, colors, onChange)
        Spacer(Modifier.height(14.dp))
        Times(hours, typed, is24Hour, labels, colors, onChange, labelStyle)
    }
}

/** It reaches the sides of the screen, so that a handle at the end of the bar has its whole touch area. */
@Composable
private fun AwakeBar(
    hours: AwakeHours,
    typed: TypedAwakeHours,
    is24Hour: Boolean,
    labels: AwakeHoursLabels,
    colors: TwilightColors,
    onChange: (AwakeHours) -> Unit,
) {
    val currentHours by rememberUpdatedState(hours)
    val currentOnChange by rememberUpdatedState(onChange)
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(BarHeight + HandleOvershoot * 2)
            .pointerInput(typed, haptics, focusManager) {
                val edge = Edge.toPx()
                awaitEachGesture {
                    val width = size.width - edge * 2
                    val down = awaitFirstDown()
                    val end = currentHours.endNear(
                        share = (down.position.x - edge) / width,
                        reach = TouchTarget.toPx() / 2 / width,
                    ) ?: return@awaitEachGesture

                    // Up and down is for scrolling the screen.
                    var moved = 0f
                    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                        change.consume()
                        moved = overSlop
                    } ?: return@awaitEachGesture

                    // A time that's being typed counts, and dragging goes on from there.
                    var dragged = typed.finish(currentHours)
                    val from = dragged.share(end)
                    focusManager.clearFocus()

                    fun moveTo(share: Float) {
                        val next = dragged.dragged(end, share)
                        if (next == dragged) return
                        dragged = next
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        currentOnChange(next)
                    }
                    if (dragged != currentHours) currentOnChange(dragged)
                    moveTo(from + moved / width)
                    horizontalDrag(start.id) { change ->
                        moved += change.positionChange().x
                        change.consume()
                        moveTo(from + moved / width)
                    }
                }
            }
            .drawBehind { drawBar(hours, colors) }
    ) {
        val barWidth = maxWidth - Edge * 2
        AwakeEnd.entries.forEach { end ->
            Box(
                Modifier
                    .offset(x = Edge + barWidth * hours.share(end) - TouchTarget / 2)
                    .width(TouchTarget)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = labels[end]
                        stateDescription = hours.time(end).toText(is24Hour).toString()
                        progressBarRangeInfo = ProgressBarRangeInfo(hours.share(end), 0f..1f, steps = 95)
                        setProgress { share ->
                            val next = hours.dragged(end, share)
                            if (next != hours) onChange(next)
                            next != hours
                        }
                    }
            )
        }
    }
}

private fun DrawScope.drawBar(hours: AwakeHours, colors: TwilightColors) {
    val left = Edge.toPx()
    val width = size.width - left * 2
    val top = HandleOvershoot.toPx()
    val height = BarHeight.toPx()
    val line = 1.dp.toPx()
    val lineColor = colors.text.copy(alpha = 0.7f)
    fun x(share: Float) = left + width * share

    fun line(from: Float, to: Float, y: Float) = drawRect(lineColor, Offset(from, y), Size(to - from, line))

    val awake = hours.awakeShares()
    var asleepFrom = 0f
    (awake.map { it.start to it.endInclusive } + (1f to 1f)).forEach { (wakes, sleeps) ->
        if (wakes > asleepFrom) line(x(asleepFrom), x(wakes), top + (height - line) / 2)
        asleepFrom = sleeps
    }

    val day = Brush.horizontalGradient(*DayColors.toTypedArray(), startX = left, endX = left + width)
    awake.forEach {
        val from = x(it.start)
        val to = x(it.endInclusive)
        drawRect(day, Offset(from, top), Size(to - from, height))
        line(from, to, top)
        line(from, to, top + height - line)
    }
    AwakeEnd.entries.forEach {
        val handle = HandleWidth.toPx()
        drawRect(colors.text, Offset(x(hours.share(it)) - handle / 2, 0f), Size(handle, size.height))
    }
}

/** Beside each other, or one above the other when they don't fit. */
@Composable
private fun Times(
    hours: AwakeHours,
    typed: TypedAwakeHours,
    is24Hour: Boolean,
    labels: AwakeHoursLabels,
    colors: TwilightColors,
    onChange: (AwakeHours) -> Unit,
    labelStyle: TextStyle,
) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Edge)) {
    val timeStyle = twilightTextStyle(40, letterSpacing = -0.04, lineHeight = 1.1)
    val halfStyle = twilightTextStyle(16, FontWeight.Medium)
    val (fieldWidth, isBeside) = rememberTimesLayout(maxWidth, is24Hour, labels, labelStyle, timeStyle, halfStyle)

    @Composable
    fun Time(end: AwakeEnd) = AwakeTime(
        label = labels[end],
        time = hours.time(end).toText(is24Hour),
        typed = typed[end],
        width = fieldWidth,
        isAtEnd = isBeside && end == AwakeEnd.GoesToSleep,
        colors = colors,
        labelStyle = labelStyle,
        timeStyle = timeStyle,
        halfStyle = halfStyle,
        onLeave = {
            // The field is also left when it goes away because typing was finished from outside. These hours
            // are the old ones by then, and would undo that.
            val finished = typed.finish(hours, end)
            if (finished != hours) onChange(finished)
        },
        onSwitchHalf = { onChange(hours.with(end, (hours.time(end).minuteOfDay + 12 * 60) % (24 * 60))) },
    )

    if (isBeside) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            AwakeEnd.entries.forEach { Time(it) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AwakeEnd.entries.forEach { Time(it) }
        }
    }
}

@Composable
private fun AwakeTime(
    label: String,
    time: TimeText,
    typed: TypedTime,
    width: Dp,
    isAtEnd: Boolean,
    colors: TwilightColors,
    labelStyle: TextStyle,
    timeStyle: TextStyle,
    halfStyle: TextStyle,
    onLeave: () -> Unit,
    onSwitchHalf: () -> Unit,
) = Column(horizontalAlignment = if (isAtEnd) Alignment.End else Alignment.Start) {
    BasicText(label, style = labelStyle, color = { colors.text }, softWrap = false)
    val half = if (typed.isTyping) typed.half else time.half
    Row(
        modifier = Modifier
            .width(width)
            .height(TimeHeight)
            .keepAboveKeyboard(typed.isTyping)
            .fieldLine(colors, isTyping = typed.isTyping),
        horizontalArrangement = if (isAtEnd) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val field = typed.field
        if (field == null) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    // All of the line can be tapped, apart from "am" or "pm".
                    .then(if (half == null) Modifier.weight(1f) else Modifier)
                    .focusOutline({ colors.text })
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Type a time",
                    ) { typed.start(time) }
                    .clearAndSetSemantics { contentDescription = "$label, $time" },
                contentAlignment = if (isAtEnd) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                BasicText(time.digits, style = timeStyle, color = { colors.text }, softWrap = false)
            }
        } else {
            TypedTimeField(
                field = field,
                description = label,
                style = timeStyle.copy(textAlign = if (isAtEnd) TextAlign.End else TextAlign.Start),
                color = colors.text,
                onLeave = onLeave,
                modifier = Modifier.weight(1f),
            )
        }
        half?.let {
            Half(it, halfStyle, colors, onClick = { if (typed.isTyping) typed.switchHalf() else onSwitchHalf() })
        }
    }
}

@Composable
private fun Half(half: HalfOfDay, style: TextStyle, colors: TwilightColors, onClick: () -> Unit) = Box(
    modifier = Modifier
        .fillMaxHeight()
        .focusOutline({ colors.text })
        .clickable(
            interactionSource = null,
            indication = null,
            role = Role.Button,
            onClickLabel = "Switch between am and pm",
            onClick = onClick,
        )
        .defaultMinSize(minWidth = 32.dp)
        .padding(start = HalfGap, top = 7.dp),
    contentAlignment = Alignment.TopEnd,
) {
    BasicText(half.label, style = style, color = { colors.text }, softWrap = false)
}

private data class TimesLayout(val fieldWidth: Dp, val isBeside: Boolean)

/** Goes by the widest times, so that nothing jumps while they change. */
@Composable
private fun rememberTimesLayout(
    width: Dp,
    is24Hour: Boolean,
    labels: AwakeHoursLabels,
    labelStyle: TextStyle,
    timeStyle: TextStyle,
    halfStyle: TextStyle,
): TimesLayout {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(width, is24Hour, labels, labelStyle, timeStyle, halfStyle, density) {
        fun widthOf(text: String, style: TextStyle) =
            with(density) { textMeasurer.measure(text, style, softWrap = false).size.width.toDp() }

        val half = if (is24Hour) 0.dp else HalfGap + widthOf(HalfOfDay.Pm.label, halfStyle)
        // With room for the cursor after it.
        val fieldWidth = maxOf(TimeWidth, widthOf("00:00", timeStyle) + 3.dp + half)
        val widest = maxOf(fieldWidth, widthOf(labels.wakesUp, labelStyle), widthOf(labels.goesToSleep, labelStyle))
        TimesLayout(fieldWidth, isBeside = widest * 2 + BetweenTimes <= width)
    }
}
