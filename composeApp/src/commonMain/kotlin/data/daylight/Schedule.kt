package data.daylight

import data.location.model.Location
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Where someone is and when they're usually awake there: all the time logic needs to know. */
data class Schedule(val zone: TimeZone, val awakeHours: AwakeHours)

val Location.schedule get() = Schedule(zone, awakeHours)

/** A run of time from [start] up to, but not including, [end]. */
data class Stretch(val start: Instant, val end: Instant) {
    /** Everyone in it is awake around the clock, so [start] and [end] don't mean anything. */
    val isEndless get() = end == Instant.DISTANT_FUTURE

    operator fun contains(moment: Instant) = moment >= start && moment < end

    companion object {
        val Endless = Stretch(Instant.DISTANT_PAST, Instant.DISTANT_FUTURE)
    }
}

/**
 * Every stretch awake that touches the time between [from] and [until], whole rather than cut off there.
 *
 * Each one is built from real moments in their own zone, so a night when the clocks change is as long
 * or short as it really is.
 */
internal fun Schedule.awakeStretches(from: Instant, until: Instant): List<Stretch> {
    if (awakeHours.isAroundTheClock) return listOf(Stretch.Endless)
    val wakesUp = awakeHours.wakesUp
    val goesToSleep = awakeHours.goesToSleep
    val daysUntilSleep = if (goesToSleep < wakesUp) 1 else 0

    // The day before too, as they may still be up from then.
    var day = from.toLocalDateTime(zone).date.minus(1, DateTimeUnit.DAY)
    val lastDay = until.toLocalDateTime(zone).date
    val stretches = mutableListOf<Stretch>()
    while (day <= lastDay) {
        val stretch = Stretch(
            start = day.atTime(wakesUp).toInstant(zone),
            end = day.plus(daysUntilSleep, DateTimeUnit.DAY).atTime(goesToSleep).toInstant(zone),
        )
        val previous = stretches.lastOrNull()
        when {
            // Clocks going forward can swallow a very short day or night.
            stretch.start >= stretch.end -> Unit
            previous != null && previous.end >= stretch.start ->
                stretches[stretches.lastIndex] = previous.copy(end = maxOf(previous.end, stretch.end))
            else -> stretches += stretch
        }
        day = day.plus(1, DateTimeUnit.DAY)
    }
    return stretches.filter { it.end > from && it.start <= until }
}
