package data.daylight

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.absoluteValue
import kotlin.time.Duration
import kotlin.time.Instant

private const val MINUS = '\u2212'
private const val EN_DASH = '\u2013'

enum class HalfOfDay(val label: String) {
    Am("am"),
    Pm("pm");

    val other get() = if (this == Am) Pm else Am
}

val LocalTime.halfOfDay get() = if (hour < 12) HalfOfDay.Am else HalfOfDay.Pm

/** "15:10", or "3:10" with [half] kept apart because it's drawn smaller. No leading zero either way. */
data class TimeText(val digits: String, val half: HalfOfDay?) {
    override fun toString() = if (half == null) digits else "$digits ${half.label}"
}

fun LocalTime.toText(is24Hour: Boolean): TimeText {
    val shownHour = if (is24Hour) hour else (hour + 11) % 12 + 1
    return TimeText(
        digits = "$shownHour:${minute.toString().padStart(2, '0')}",
        half = if (is24Hour) null else halfOfDay,
    )
}

/** "19:30–20:30", "7:30–8:30 pm" or "11:30 am–1:30 pm". */
internal fun formatRange(start: LocalDateTime, end: LocalDateTime, is24Hour: Boolean): String {
    val from = start.time.toText(is24Hour)
    val to = end.time.toText(is24Hour)
    val isWithinOneHalf = start.date == end.date && from.half == to.half
    return "${if (isWithinOneHalf) from.digits else from}$EN_DASH$to"
}

/** "Tue" */
fun DayOfWeek.shortName(): String = DayOfWeekNames.ENGLISH_ABBREVIATED.names[ordinal]

/** "Wed 30 Dec" */
fun LocalDate.shortText(): String =
    "${dayOfWeek.shortName()} $day ${MonthNames.ENGLISH_ABBREVIATED.names[month.ordinal]}"

/** "Wednesday 30 December" */
fun LocalDate.longText(): String =
    "${DayOfWeekNames.ENGLISH_FULL.names[dayOfWeek.ordinal]} $day ${MonthNames.ENGLISH_FULL.names[month.ordinal]}"

/** The distance from now: "Now", "+6 h 25 min", "−45 min", and without minutes from a day: "+1 day 6 h". */
fun formatSpan(fromNow: Duration): String {
    val total = fromNow.inWholeMinutes
    if (total == 0L) return "Now"
    val size = total.absoluteValue
    val days = size / (24 * 60)
    val hours = size / 60 % 24
    val minutes = size % 60
    return (if (total < 0) "$MINUS" else "+") + listOfNotNull(
        "$days ${if (days == 1L) "day" else "days"}".takeIf { days > 0 },
        "$hours h".takeIf { hours > 0 },
        "$minutes min".takeIf { minutes > 0 && days == 0L },
    ).joinToString(" ")
}

/** "GMT+11", "GMT+5:30", "GMT−5" or "GMT", for [moment] because it changes when the clocks do. */
fun formatOffset(zone: TimeZone, moment: Instant): String {
    val totalMinutes = zone.offsetAt(moment).totalSeconds / 60
    if (totalMinutes == 0) return "GMT"
    val hours = totalMinutes.absoluteValue / 60
    val minutes = totalMinutes.absoluteValue % 60
    return buildString {
        append("GMT")
        append(if (totalMinutes < 0) MINUS else '+')
        append(hours)
        if (minutes > 0) append(":${minutes.toString().padStart(2, '0')}")
    }
}

private val TypedTime = Regex("([0-9]{1,2})[:.]?([0-9]{2})")

/**
 * Reads 15:10, 15.10 and 1510, and gives null for anything that isn't a time.
 *
 * On the 12-hour clock, pass the [half] shown beside the field. It only applies to hours that need it:
 * 15:10 is always the afternoon and 0:10 always the night.
 */
fun parseTime(text: String, half: HalfOfDay? = null): LocalTime? {
    val (hourText, minuteText) = TypedTime.matchEntire(text.trim())?.destructured ?: return null
    val typedHour = hourText.toInt()
    val minute = minuteText.toInt()
    if (typedHour > 23 || minute > 59) return null
    val hour = when {
        half == null || typedHour !in 1..12 -> typedHour
        half == HalfOfDay.Am -> typedHour % 12
        else -> typedHour % 12 + 12
    }
    return LocalTime(hour, minute)
}

/** The moment it's [time] on the day that [shown] falls on in [zone]. */
fun momentAt(time: LocalTime, shown: Instant, zone: TimeZone): Instant =
    shown.toLocalDateTime(zone).date.atTime(time).toInstant(zone)

/** Where [text], typed as your own time, goes: on the day being [shown]. Null if it isn't a time. */
fun typedMoment(text: String, half: HalfOfDay?, shown: Instant, zone: TimeZone): Instant? =
    parseTime(text, half)?.let { momentAt(it, shown, zone) }

/** The same time in the other half of the day being [shown]: 3:10 am becomes 3:10 pm. */
fun otherHalf(shown: Instant, zone: TimeZone): Instant {
    val time = shown.toLocalDateTime(zone).time
    return momentAt(LocalTime((time.hour + 12) % 24, time.minute), shown, zone)
}
