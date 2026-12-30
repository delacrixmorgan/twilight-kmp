package data.daylight

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How far the ruler goes back and ahead. */
val RulerBack = 1.days
val RulerAhead = 2.days

private val NextWithin = 1.days
private val LandAfter = 1.hours
internal val QuarterHour = 15.minutes

/**
 * The stretches when everyone in [schedules] is awake, from a day before [now] to three days after:
 * the ruler's range, plus a day to look for the next stretch in.
 * Include your own schedule, because you always count.
 *
 * Work this out when people, hours or the choice change, and again as [now] moves on. While the ruler
 * moves, only read the result.
 */
fun sharedAwake(schedules: List<Schedule>, now: Instant): List<Stretch> =
    schedules
        .map { it.awakeStretches(from = now - RulerBack, until = now + RulerAhead + NextWithin) }
        .reduceOrNull(::overlaps)
        .orEmpty()

/** Both lists are in order and neither overlaps itself, so one pass through each is enough. */
private fun overlaps(first: List<Stretch>, second: List<Stretch>): List<Stretch> {
    val result = mutableListOf<Stretch>()
    var i = 0
    var j = 0
    while (i < first.size && j < second.size) {
        val start = maxOf(first[i].start, second[j].start)
        val end = minOf(first[i].end, second[j].end)
        if (start < end) result += Stretch(start, end)
        if (first[i].end < second[j].end) i++ else j++
    }
    return result
}

/** A shared stretch, and the moment to go to when it's tapped. */
data class NextShared(val stretch: Stretch, val landing: Instant)

/**
 * The stretch in progress at [now], or else the next one to start within a day.
 *
 * Always pass the present, never the time on screen: after scrolling past tonight's stretch, tonight's
 * is still the one to offer.
 */
fun nextShared(shared: List<Stretch>, now: Instant): NextShared? {
    val stretch = shared.firstOrNull { it.end > now && it.start <= now + NextWithin } ?: return null
    return NextShared(stretch, landing = if (now in stretch) now else stretch.landing())
}

/**
 * An hour in, or the middle if it's shorter than two hours, on a quarter hour. The first minute would
 * be a poor time to call: somebody has just woken up.
 */
private fun Stretch.landing(): Instant {
    val length = end - start
    val ideal = start + if (length < LandAfter * 2) length / 2 else LandAfter
    val quarterHour = ideal.nearest(QuarterHour)
    // A stretch of a few minutes may not have a quarter hour in it.
    return if (quarterHour in this) quarterHour else ideal.startOf(1.minutes)
}

/** Every zone in use today is a whole number of quarter hours from UTC, so this fits all of them. */
internal fun Instant.nearest(step: Duration): Instant {
    val before = startOf(step)
    return if (this - before > step / 2) before + step else before
}

internal fun Instant.startOf(step: Duration): Instant {
    val seconds = step.inWholeSeconds
    return Instant.fromEpochSeconds(epochSeconds.floorDiv(seconds) * seconds)
}
