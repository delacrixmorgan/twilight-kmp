package data.daylight

import data.location.model.Location

/** Whose awake hours count towards the shared times. You always count. */
sealed interface WhoCounts {
    /** Includes anyone added later. */
    data object Everyone : WhoCounts

    /** Ids of people who have since been removed can stay in here: [among] skips them. */
    data class Only(val ids: Set<String>) : WhoCounts
}

/** The choice when exactly these [people] are ticked, out of [everyone]. All of them means anyone added later too. */
fun whoCounts(people: Set<String>, everyone: Set<String>): WhoCounts =
    if (people == everyone) WhoCounts.Everyone else WhoCounts.Only(people)

/** The choice as it applies to these [people]: with nobody chosen left, it goes back to everyone. */
fun WhoCounts.among(people: List<Location>): WhoCounts = when (this) {
    WhoCounts.Everyone -> this
    is WhoCounts.Only -> {
        val remaining = people.map { it.id }.filter { it in ids }.toSet()
        if (remaining.isEmpty()) WhoCounts.Everyone else WhoCounts.Only(remaining)
    }
}

/** The [people] who count, in the order given. */
fun WhoCounts.filter(people: List<Location>): List<Location> = when (val choice = among(people)) {
    WhoCounts.Everyone -> people
    is WhoCounts.Only -> people.filter { it.id in choice.ids }
}
