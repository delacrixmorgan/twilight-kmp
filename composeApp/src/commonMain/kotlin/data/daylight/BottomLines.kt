package data.daylight

import data.location.model.Location
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Who counts: "Everyone", "You and Mum", "You, Lars and Theo" or "You and 3 others".
 * Null when nobody has been added.
 */
fun whoCountsText(
    choice: WhoCounts,
    people: List<Location>,
    label: (Location) -> String = { it.nameOrCity },
): String? {
    if (people.isEmpty()) return null
    if (people.size > 1 && choice.among(people) == WhoCounts.Everyone) return "Everyone"
    val names = choice.filter(people).map(label)
    return when (names.size) {
        1 -> "You and ${names[0]}"
        2 -> "You, ${names[0]} and ${names[1]}"
        else -> "You and ${names.size} others"
    }
}

/** When everyone who counts is awake, and where tapping it goes. Without a [tap] it's plain text. */
data class SharedLine(val text: String, val tap: Tap? = null) {
    sealed interface Tap {
        data object BackToNow : Tap
        data class GoTo(val moment: Instant) : Tap
    }
}

/**
 * @param shared what [sharedAwake] gave for you and the people who count
 * @param othersCounted how many people count besides you
 * @param shown the time on screen, which is [now] until you move away
 * @return null when nobody has been added
 */
fun sharedLine(
    shared: List<Stretch>,
    othersCounted: Int,
    shown: Instant,
    now: Instant,
    yourZone: TimeZone,
    is24Hour: Boolean,
): SharedLine? {
    if (othersCounted == 0) return null

    fun until(stretch: Stretch) =
        if (stretch.isEndless) "" else " until ${stretch.end.toLocalDateTime(yourZone).time.toText(is24Hour)}"

    shared.firstOrNull { shown in it }?.let { stretch ->
        return SharedLine("${if (othersCounted == 1) "Both" else "All"} awake${until(stretch)}")
    }
    val (stretch, landing) = nextShared(shared, now) ?: return SharedLine("No shared hours")
    if (now in stretch) return SharedLine("Awake now${until(stretch)}", SharedLine.Tap.BackToNow)

    val start = stretch.start.toLocalDateTime(yourZone)
    val end = stretch.end.toLocalDateTime(yourZone)
    val isToday = start.date == now.toLocalDateTime(yourZone).date
    val day = if (isToday) "" else "${start.dayOfWeek.shortName()} "
    return SharedLine("Awake $day${formatRange(start, end, is24Hour)}", SharedLine.Tap.GoTo(landing))
}
