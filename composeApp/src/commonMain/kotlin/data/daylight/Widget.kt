package data.daylight

import data.location.model.Location
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ui.theme.isNewWidgetColor
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

// What home screen widgets show beside the times. The system keeps those going by itself, but the rest
// is only as fresh as the last refresh.

private val ColorStep = 15.minutes

/**
 * Who's on a widget with room for [room] people, in the usual order.
 *
 * @param chosen ids of who was picked for it. People who have since been removed can stay in here. With
 * nobody left, it's for everyone again.
 */
fun peopleOnWidget(people: List<Location>, chosen: Set<String>, room: Int, moment: Instant): List<Location> =
    peopleInOrder(WhoCounts.Only(chosen).filter(people), moment).take(room)

/** Keeps "pm" on the same line as its time. */
private const val NO_BREAK_SPACE = "\u00A0"

/**
 * "Awake until 23:30" or "Asleep until 6:30", in their own time.
 *
 * @param halfLabel what the clock beside it says for "am" and "pm"
 */
fun awakeUntilText(
    schedule: Schedule,
    moment: Instant,
    is24Hour: Boolean,
    halfLabel: (HalfOfDay) -> String = { it.label },
): String {
    val change = schedule.nextAwakeChange(moment) ?: return "Always awake"
    val isAwake = schedule.awakeStretches(moment, moment).any { moment in it }
    val (digits, half) = change.toLocalDateTime(schedule.zone).time.toText(is24Hour)
    return "${if (isAwake) "Awake" else "Asleep"} until ${listOfNotNull(digits, half?.let(halfLabel)).joinToString(NO_BREAK_SPACE)}"
}

/** When they next fall asleep or wake up, or null if they're awake around the clock. */
internal fun Schedule.nextAwakeChange(moment: Instant): Instant? {
    if (awakeHours.isAroundTheClock) return null
    return awakeStretches(moment, moment + 2.days)
        .flatMap { listOf(it.start, it.end) }
        .filter { it > moment }
        .minOrNull()
}

/** The first moment after [now] when a widget would look different: someone falls asleep or wakes up, or the light changes. */
fun nextWidgetRefresh(now: Instant, yourZone: TimeZone, people: List<Location>): Instant {
    val shown = now.minuteOfDay(yourZone)
    val newColor = generateSequence(now.startOf(ColorStep) + ColorStep) { it + ColorStep }
        .first { isNewWidgetColor(shown, it.minuteOfDay(yourZone)) }
    return (people.mapNotNull { it.schedule.nextAwakeChange(now) } + newColor).min()
}

fun Instant.minuteOfDay(zone: TimeZone): Int = toLocalDateTime(zone).time.let { it.hour * 60 + it.minute }
