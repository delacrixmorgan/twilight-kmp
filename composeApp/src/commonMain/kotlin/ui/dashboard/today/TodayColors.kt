package ui.dashboard.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ui.component.TimeRulerState
import ui.theme.Faded
import ui.theme.TrailingBackground
import ui.theme.TwilightColors
import ui.theme.darkColors
import ui.theme.lightColors
import ui.theme.marigold
import ui.theme.opacity
import kotlin.time.Instant

/**
 * Today's colours, for the time on the ruler and not always now. In the light theme they can change on
 * every frame, so read them while drawing and not while composing.
 */
@Stable
class TodayColors(initial: TwilightColors) {
    var palette by mutableStateOf(initial)
        internal set

    val asleepName by derivedStateOf { Faded.AsleepName.opacity(palette.text, palette.background) }
    val asleepTime by derivedStateOf { Faded.AsleepTime.opacity(palette.text, palette.background) }
}

@Composable
fun rememberTodayColors(isDark: Boolean, zone: TimeZone, ruler: TimeRulerState): TodayColors {
    fun minuteOfDay() = ruler.shown.minuteOfDay(zone)

    val colors = remember(isDark, zone, ruler) {
        TodayColors(if (isDark) darkColors(minuteOfDay()) else lightColors(marigold(minuteOfDay())))
    }
    LaunchedEffect(colors) {
        if (isDark) {
            snapshotFlow { minuteOfDay() }.collect { colors.palette = darkColors(it) }
        } else {
            val animationsOff = currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f
            var background = withFrameMillis { TrailingBackground.at(minuteOfDay(), it) }
            while (true) {
                withFrameMillis {
                    background = background.next(minuteOfDay(), it, ruler.isMoving, animationsOff)
                    if (background.color != colors.palette.background) colors.palette = lightColors(background.color)
                }
                if (background.isSettled) {
                    // Nothing to do until the time gives another colour.
                    snapshotFlow { marigold(minuteOfDay()) }.first { it != background.color }
                }
            }
        }
    }
    return colors
}

internal fun Instant.minuteOfDay(zone: TimeZone): Int =
    toLocalDateTime(zone).time.let { it.hour * 60 + it.minute }
