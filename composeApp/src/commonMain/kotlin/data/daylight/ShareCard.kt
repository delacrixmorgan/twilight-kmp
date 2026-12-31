package data.daylight

import data.location.model.Location
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** One moment, as you and the people it's for have it. The picture and the text you share are both made from this. */
data class ShareCard(
    /** Your own date and time. */
    val at: LocalDateTime,
    val time: TimeText,
    val city: String,
    val people: List<Person>,
    /** You too, because you always count. */
    val isEveryoneAwake: Boolean,
) {
    /** @param label "Lars, Amsterdam", or only the city for someone without a name */
    data class Person(val label: String, val time: TimeText, val weekday: String?)

    /** "Tuesday 29 December" */
    val date: String get() = at.date.longText()
    val minuteOfDay: Int get() = at.hour * 60 + at.minute
    val summary: String? get() = if (isEveryoneAwake) "Everyone\u2019s awake" else null

    /** Nobody's name is in it, because people get to see what a picture's file is called. */
    val fileName: String get() = "twilight-${at.date}-${at.hour.twoDigits()}${at.minute.twoDigits()}.png"

    /** Plain lines, for any chat app. */
    fun toText(): String = buildList {
        add("$date, $time in $city")
        people.forEach { add("${it.label}: ${listOfNotNull(it.weekday, it.time).joinToString(" ")}") }
        summary?.let(::add)
    }.joinToString("\n")
}

/** @param people only those it's for: everyone in here can be seen by whoever gets it */
fun shareCard(moment: Instant, you: Schedule, yourCity: String, people: List<Location>, is24Hour: Boolean): ShareCard {
    val at = moment.toLocalDateTime(you.zone)
    return ShareCard(
        at = at,
        time = at.time.toText(is24Hour),
        city = yourCity,
        people = peopleInOrder(people, moment).map { person ->
            val state = person.schedule.timeState(moment, you.zone)
            ShareCard.Person(
                label = listOf(person.name.trim(), person.regionName).filter { it.isNotEmpty() }.distinct().joinToString(),
                time = state.localTime.time.toText(is24Hour),
                weekday = state.weekday?.shortName(),
            )
        },
        isEveryoneAwake = people.isNotEmpty() &&
                (people.map { it.schedule } + you).none { it.timeState(moment, you.zone).isAsleep },
    )
}

private fun Int.twoDigits() = toString().padStart(2, '0')
