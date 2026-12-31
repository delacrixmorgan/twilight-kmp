package ui.component

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import data.daylight.QuarterHour
import data.daylight.RulerAhead
import data.daylight.RulerBack
import data.daylight.Stretch
import data.daylight.formatSpan
import data.daylight.nearest
import data.daylight.toText
import firmTick
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle
import wheelNotch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TimeSource

val TimeRulerWidth = 104.dp

/** In dp, which is enough for a label above and below the marker. */
private const val SHORTEST_RULER = 64
private const val LABEL_SIZE = 13
internal const val LABELS_GROW_TO = 1.5f
private const val TAP_MILLIS = 350
private const val TAP_MOVES_LESS_THAN = 6f

private val TicksFromEnd = 28.dp
private val LabelsFromEnd = 64.dp
private val TickThickness = 1.2.dp
private val SharedTickThickness = 3.dp
private val MarkerSize = Size(46f, 3f)
private val MarkerFromEnd = 20.dp

/** A notch of a mouse wheel goes an hour. */
private const val WHEEL_MINUTES = 60f

/** On a trackpad, this far is as much as a notch. */
private val PanNotch = 100.dp

/** The time between two notches, or two movements on a trackpad. After longer, the wheel has stopped. */
private val WheelStopsAfter = 180.milliseconds
private const val FAST_SCROLL_MINUTES = 15f

private const val QUARTERS_IN_HOUR = 4

/** Faster ticks than this run together into a buzz. */
private val HapticsApart = 40.milliseconds

/**
 * Moves time. Everything that changes along the way is read while drawing, so a moving ruler is only
 * redrawn and never rebuilt.
 *
 * @param now the present, to the minute
 * @param colors read on every frame
 */
@Composable
fun TimeRuler(
    state: TimeRulerState,
    now: Instant,
    shared: List<Stretch>,
    zone: TimeZone,
    is24Hour: Boolean,
    colors: () -> TwilightColors,
    modifier: Modifier = Modifier,
    onPress: () -> Unit = {},
) {
    val currentColors by rememberUpdatedState(colors)
    val currentOnPress by rememberUpdatedState(onPress)
    val sharedMinutes = remember(shared) { SharedMinutes(shared) }
    // A day more than the ruler's range at both ends, because it shows what's around the marker too.
    val spans = remember(zone, now) {
        localSpans(zone, (now - 2.days).toEpochMinutes(), (now + 3.days).toEpochMinutes())
    }

    LaunchedEffect(state) { state.changeGears() }
    RulerHaptics(state, sharedMinutes)

    val time by remember(state) { derivedStateOf { state.shown } }
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val labelStyle = twilightTextStyle(LABEL_SIZE, FontWeight.Medium, growsTo = LABELS_GROW_TO)
    val nowStyle = twilightTextStyle(LABEL_SIZE, FontWeight.SemiBold, growsTo = LABELS_GROW_TO)

    Spacer(
        modifier
            .semantics { adjustsTime(state, time, now, sharedMinutes, zone, is24Hour) }
            .focusOutline({ currentColors().text })
            .onKeyEvent { it.type == KeyEventType.KeyDown && state.moveWith(it.key) }
            .focusable()
            .pointerInput(state) { detectRulerGestures(state) { currentOnPress() } }
            .pointerInput(state) { detectWheel(state) { currentOnPress() } }
            .drawWithCache {
                val textScale = (labelStyle.fontSize.toPx() / LABEL_SIZE.dp.toPx()).coerceAtLeast(1f)
                val height = size.height.toDp().value
                val marker = Size(MarkerSize.width.dp.toPx(), MarkerSize.height.dp.toPx())
                onDrawBehind {
                    // Above a tall sheet there may be no more left than the marker, which says nothing by itself.
                    if (height < SHORTEST_RULER) return@onDrawBehind
                    val palette = currentColors()
                    val position = state.position
                    val scale = state.scale

                    rulerTicks(position, scale, height, spans, sharedMinutes).forEach { tick ->
                        val tickSize = Size(
                            tick.length.dp.toPx(),
                            (if (tick.isShared) SharedTickThickness else TickThickness).toPx(),
                        )
                        drawRect(
                            color = if (tick.isShared) palette.accent else palette.text,
                            topLeft = Offset(
                                size.width - TicksFromEnd.toPx() - tickSize.width,
                                tick.y.dp.toPx() - tickSize.height / 2,
                            ),
                            size = tickSize,
                            alpha = tick.opacity,
                        )
                    }

                    val nowMinute = now.toEpochMinutes().takeIf { it != state.shown.toEpochMinutes() }
                    rulerLabels(position, scale, height, spans, nowMinute, textScale).forEach { label ->
                        val text = textMeasurer.measure(
                            text = label.minuteOfDay?.let { labelText(it, is24Hour) } ?: "Now",
                            style = if (label.minuteOfDay == null) nowStyle else labelStyle,
                            softWrap = false,
                            maxLines = 1,
                        )
                        drawText(
                            textLayoutResult = text,
                            color = palette.text,
                            topLeft = Offset(
                                size.width - LabelsFromEnd.toPx() - text.size.width,
                                label.y.dp.toPx() - text.size.height / 2f,
                            ),
                            alpha = label.opacity,
                        )
                    }

                    drawRect(
                        color = palette.accent,
                        topLeft = Offset(
                            size.width - MarkerFromEnd.toPx() - marker.width,
                            (size.height - marker.height) / 2,
                        ),
                        size = marker,
                    )
                }
            }
    )
}

private suspend fun PointerInputScope.detectRulerGestures(state: TimeRulerState, onPress: () -> Unit) = coroutineScope {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onPress()
        state.press(down.uptimeMillis)

        val velocity = VelocityTracker()
        velocity.addPointerInputChange(down)
        var farthest = 0f
        var lastMove = 0f
        var isLifted = false
        var last = down
        try {
            while (!isLifted) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                velocity.addPointerInputChange(change)
                farthest = maxOf(farthest, abs(change.position.y - down.position.y).toDp().value)
                isLifted = change.changedToUpIgnoreConsumed()
                if (!isLifted) {
                    val move = (change.position.y - last.position.y).toDp().value
                    if (move != 0f) lastMove = move
                    state.drag(move, change.uptimeMillis)
                }
                last = change
                change.consume()
            }
        } finally {
            if (!isLifted) state.cancelPress()
        }
        if (!isLifted) return@awaitEachGesture

        val isTap = isRulerTap(last.uptimeMillis - down.uptimeMillis, farthest)
        val offset = (down.position.y - size.height / 2f).toDp().value
        val speed = flingSpeed(velocity.calculateVelocity().y.toDp().value / 1000, lastMove)
        launch { if (isTap) state.tap(offset) else state.release(speed) }
    }
}

/** Up and right go later, as they do on any slider, and as dragging up does. */
private fun TimeRulerState.moveWith(key: Key): Boolean {
    val quarters = when (key) {
        Key.DirectionUp, Key.DirectionRight -> 1
        Key.DirectionDown, Key.DirectionLeft -> -1
        Key.PageUp -> QUARTERS_IN_HOUR
        Key.PageDown -> -QUARTERS_IN_HOUR
        else -> return false
    }
    step(quarters)
    return true
}

/** For a screen reader it's a slider, with a step for each quarter hour. */
private fun SemanticsPropertyReceiver.adjustsTime(
    state: TimeRulerState,
    time: Instant,
    now: Instant,
    shared: SharedMinutes,
    zone: TimeZone,
    is24Hour: Boolean,
) {
    contentDescription = "Move time"
    stateDescription = listOfNotNull(
        time.toLocalDateTime(zone).time.toText(is24Hour).toString(),
        formatSpan(time - now),
        "everyone awake".takeIf { time.toEpochMinutes() in shared },
    ).joinToString()

    val current = (time - now).inWholeMinutes.toFloat()
    val range = -RulerBack.inWholeMinutes.toFloat()..RulerAhead.inWholeMinutes.toFloat()
    val quarter = QuarterHour.inWholeMinutes
    progressBarRangeInfo = ProgressBarRangeInfo(
        current = current.coerceIn(range),
        range = range,
        steps = ((range.endInclusive - range.start) / quarter).toInt() - 1,
    )
    setProgress { wanted ->
        val minutes = wanted - current
        when {
            abs(minutes) < 1 -> return@setProgress false
            // One step is a bit more or less than a quarter hour, depending on the system.
            abs(minutes) < quarter * 1.5f -> state.step(minutes.sign.toInt())
            else -> state.jumpTo((now + wanted.roundToInt().minutes).nearest(QuarterHour))
        }
        true
    }
}

/** Scrolling down goes later, because what's later is further down. */
private suspend fun PointerInputScope.detectWheel(state: TimeRulerState, onPress: () -> Unit) = coroutineScope {
    var stopping: Job? = null
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val notches = event.changes.fold(0f) { total, change ->
                total + when (event.type) {
                    PointerEventType.Scroll -> change.scrollDelta.y / wheelNotch
                    // Two fingers on a trackpad, which push the ruler along like one on the screen does.
                    PointerEventType.PanMove -> -change.panOffset.y / PanNotch.toPx()
                    else -> 0f
                }
            }
            if (notches == 0f) continue
            event.changes.forEach { it.consume() }
            onPress()
            val minutes = notches * WHEEL_MINUTES
            state.scroll(minutes)
            stopping?.cancel()
            stopping = launch {
                delay(WheelStopsAfter)
                state.stopScrolling(isFast = abs(minutes) >= FAST_SCROLL_MINUTES)
            }
        }
    }
}

/**
 * A mouse can move several times within a millisecond, and the speed worked out from that is sometimes the
 * wrong way round. Then there's no fling, rather than one that goes back.
 */
internal fun flingSpeed(velocity: Float, lastMove: Float) = if (velocity * lastMove < 0) 0f else velocity

/** @param distance the farthest the finger got from where it landed, in dp */
internal fun isRulerTap(millis: Long, distance: Float) = millis < TAP_MILLIS && distance < TAP_MOVES_LESS_THAN

/** A light tick for each tick passed, and a firmer one on entering or leaving a time everyone's awake. */
@Composable
private fun RulerHaptics(state: TimeRulerState, shared: SharedMinutes) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state, shared, haptics) {
        var last = state.position
        var ticked = TimeSource.Monotonic.markNow()
        snapshotFlow { state.position }.collect { position ->
            val previous = last
            last = position
            if (!state.isByHand) return@collect
            when {
                (previous.toLong() in shared) != (position.toLong() in shared) -> {
                    haptics.performHapticFeedback(firmTick)
                    ticked = TimeSource.Monotonic.markNow()
                }
                passesTick(previous, position, state.scale) && ticked.elapsedNow() >= HapticsApart -> {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    ticked = TimeSource.Monotonic.markNow()
                }
            }
        }
    }
}

internal fun passesTick(from: Double, to: Double, scale: Float): Boolean {
    val step = tickStep(scale)
    return floor(from / step) != floor(to / step)
}
