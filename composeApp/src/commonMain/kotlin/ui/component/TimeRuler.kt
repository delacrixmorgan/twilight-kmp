package ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import data.daylight.Stretch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle
import kotlin.math.abs
import kotlin.math.floor
import kotlin.time.Duration.Companion.days
import kotlin.time.TimeSource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

val TimeRulerWidth = 104.dp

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

    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val labelStyle = twilightTextStyle(LABEL_SIZE, FontWeight.Medium, growsTo = LABELS_GROW_TO)
    val nowStyle = twilightTextStyle(LABEL_SIZE, FontWeight.SemiBold, growsTo = LABELS_GROW_TO)

    Spacer(
        modifier
            .pointerInput(state) { detectRulerGestures(state) { currentOnPress() } }
            .drawWithCache {
                val textScale = (labelStyle.fontSize.toPx() / LABEL_SIZE.dp.toPx()).coerceAtLeast(1f)
                val height = size.height.toDp().value
                val marker = Size(MarkerSize.width.dp.toPx(), MarkerSize.height.dp.toPx())
                onDrawBehind {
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
        var isLifted = false
        var last = down
        try {
            while (!isLifted) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                velocity.addPointerInputChange(change)
                farthest = maxOf(farthest, abs(change.position.y - down.position.y).toDp().value)
                isLifted = change.changedToUpIgnoreConsumed()
                if (!isLifted) {
                    state.drag((change.position.y - last.position.y).toDp().value, change.uptimeMillis)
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
        val speed = velocity.calculateVelocity().y.toDp().value / 1000
        launch { if (isTap) state.tap(offset) else state.release(speed) }
    }
}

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
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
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
