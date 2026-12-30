package data.daylight

import data.location.model.Location
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

enum class Wakefulness {
    Asleep,

    /** In the first hour after waking. */
    JustUp,

    /** In the last hour before sleep. */
    BedSoon,
    Awake,
}

/** How things are for someone at one moment. */
data class TimeState(
    val localTime: LocalDateTime,
    val wakefulness: Wakefulness,
    /** Their weekday, or null if it's the same date as yours at that moment. */
    val weekday: DayOfWeek?,
) {
    val isAsleep get() = wakefulness == Wakefulness.Asleep
}

fun Schedule.timeState(moment: Instant, yourZone: TimeZone): TimeState {
    val localTime = moment.toLocalDateTime(zone)
    val yourDate = moment.toLocalDateTime(yourZone).date
    return TimeState(
        localTime = localTime,
        wakefulness = wakefulness(moment),
        weekday = localTime.dayOfWeek.takeIf { localTime.date != yourDate },
    )
}

private fun Schedule.wakefulness(moment: Instant): Wakefulness {
    val stretch = awakeStretches(moment, moment).firstOrNull { moment in it }
    return when {
        stretch == null -> Wakefulness.Asleep
        stretch.isEndless -> Wakefulness.Awake
        moment - stretch.start < 1.hours -> Wakefulness.JustUp
        stretch.end - moment <= 1.hours -> Wakefulness.BedSoon
        else -> Wakefulness.Awake
    }
}

/** Awake first, then asleep, each with the furthest ahead in time first. Ties keep the order given. */
fun peopleInOrder(people: List<Location>, moment: Instant): List<Location> =
    people
        .map { person ->
            val schedule = person.schedule
            Triple(person, schedule.wakefulness(moment), schedule.zone.offsetAt(moment).totalSeconds)
        }
        .sortedWith(
            compareBy<Triple<Location, Wakefulness, Int>> { (_, wakefulness) -> wakefulness == Wakefulness.Asleep }
                .thenByDescending { (_, _, offset) -> offset }
        )
        .map { (person) -> person }
