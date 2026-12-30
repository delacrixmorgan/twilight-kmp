package ui.component

import data.daylight.AwakeHours
import kotlinx.datetime.LocalTime

private const val MINUTES_IN_DAY = 24 * 60

/** The bar runs from 3:00 to 3:00, when the fewest people wake up or go to sleep. */
private const val STARTS_AT = 3 * 60
internal const val STEP_MINUTES = 15

enum class AwakeEnd { WakesUp, GoesToSleep }

internal fun AwakeHours.time(end: AwakeEnd): LocalTime = if (end == AwakeEnd.WakesUp) wakesUp else goesToSleep

internal fun AwakeHours.with(end: AwakeEnd, minuteOfDay: Int): AwakeHours = when (end) {
    AwakeEnd.WakesUp -> copy(wakeMinute = minuteOfDay)
    AwakeEnd.GoesToSleep -> copy(sleepMinute = minuteOfDay)
}

/** How far along the bar [minuteOfDay] is, in minutes from its start. */
private fun position(minuteOfDay: Int) = (minuteOfDay - STARTS_AT).mod(MINUTES_IN_DAY)

private fun minuteAt(position: Int) = (position + STARTS_AT).mod(MINUTES_IN_DAY)

private fun AwakeHours.position(end: AwakeEnd): Int = when (end) {
    AwakeEnd.WakesUp -> position(wakeMinute)
    // Someone who goes to sleep at 3:00 does so at the end of the bar, not at its start.
    AwakeEnd.GoesToSleep -> position(sleepMinute).let { if (it == 0) MINUTES_IN_DAY else it }
}

/** From 0 at the left to 1 at the right. */
internal fun AwakeHours.share(end: AwakeEnd): Float = position(end).toFloat() / MINUTES_IN_DAY

/** The parts of the bar they're awake in. There are two when they're still up at 3:00. */
internal fun AwakeHours.awakeShares(): List<ClosedFloatingPointRange<Float>> {
    val wakes = share(AwakeEnd.WakesUp)
    val sleeps = share(AwakeEnd.GoesToSleep)
    return when {
        isAroundTheClock -> listOf(0f..1f)
        wakes < sleeps -> listOf(wakes..sleeps)
        else -> listOf(0f..sleeps, wakes..1f)
    }
}

/** The minute of the day that is [share] along the bar. */
internal fun minuteOfDayAt(share: Float): Int = minuteAt((share * MINUTES_IN_DAY).toInt())

/**
 * The hours after dragging one [end] to [share], to the nearest step. The ends stop a step before each
 * other, and before the edge of the bar if they would come out at the other side.
 */
internal fun AwakeHours.dragged(end: AwakeEnd, share: Float): AwakeHours {
    val other = position(if (end == AwakeEnd.WakesUp) AwakeEnd.GoesToSleep else AwakeEnd.WakesUp)
    val moving = position(end)
    val sleepsPastTheEdge = position(AwakeEnd.WakesUp) > position(AwakeEnd.GoesToSleep)
    val range = when {
        isAroundTheClock -> 0..MINUTES_IN_DAY
        moving < other -> (if (sleepsPastTheEdge) STEP_MINUTES else 0)..other - STEP_MINUTES
        else -> other + STEP_MINUTES..(if (sleepsPastTheEdge) MINUTES_IN_DAY - STEP_MINUTES else MINUTES_IN_DAY)
    }
    // Only whole steps, although a typed time can be in between.
    val steps = (range.first + STEP_MINUTES - 1) / STEP_MINUTES..range.last / STEP_MINUTES
    if (steps.isEmpty()) return this
    val step = (share * MINUTES_IN_DAY / STEP_MINUTES + 0.5f).toInt().coerceIn(steps)
    val minute = minuteAt(step * STEP_MINUTES)
    return with(end, minute)
}

/** The end that's meant by a touch at [share], or null if it isn't within [reach] of either. */
internal fun AwakeHours.endNear(share: Float, reach: Float): AwakeEnd? {
    fun distance(end: AwakeEnd) = (share(end) - share).let { if (it < 0) -it else it }
    return AwakeEnd.entries.minBy(::distance).takeIf { distance(it) <= reach }
}
