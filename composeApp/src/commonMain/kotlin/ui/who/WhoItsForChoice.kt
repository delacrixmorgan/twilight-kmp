package ui.who

import data.daylight.Schedule
import data.daylight.Stretch
import data.daylight.WhoCounts
import data.daylight.currentMinutes
import data.daylight.filter
import data.daylight.schedule
import data.daylight.sharedAwake
import data.daylight.sharedFromNow
import data.daylight.whoCounts
import data.daylight.whoCountsText
import data.location.LocationRepository
import data.location.model.Location
import data.preferences.PreferencesRepository
import data.preferences.model.LocationFormatPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Who counts, and "Who's it for?" to change it. The sheet opens over more than one screen, so the view
 * model of each has one of these.
 */
internal class WhoItsForChoice(
    private val preferences: PreferencesRepository,
    repository: LocationRepository,
    clock: Clock,
    deviceZone: () -> TimeZone,
    private val scope: CoroutineScope,
) {
    /** While the sheet is open. */
    private val choosing = MutableStateFlow<Choosing?>(null)

    /** Worked out again when people, hours, the choice or the minute change, but not while the ruler moves. */
    val everyone: Flow<Everyone> = combine(
        repository.getLocations(),
        preferences.getAwakeHours(),
        preferences.getWhoCounts(),
        choosing,
        currentMinutes(clock),
    ) { people, yourHours, choice, choosing, now ->
        val you = Schedule(deviceZone(), yourHours)
        val counted = if (choosing == null) choice.filter(people) else people.filter { it.id in choosing.ticked }
        Everyone(
            now = now,
            you = you,
            people = people,
            counted = counted,
            choice = if (choosing == null) choice else whoCounts(choosing.ticked, people.map { it.id }.toSet()),
            // On your own there's nobody to be awake with.
            shared = if (counted.isEmpty()) emptyList() else sharedAwake(counted.map { it.schedule } + you, now),
        )
    }

    /** @param shown what the sheet has on it, here and below */
    fun open(shown: WhoItsForUiState) {
        val ticked = shown.people.filter { it.isChosen }.map { it.id }.toSet()
        choosing.compareAndSet(null, Choosing(ticked, before = ticked))
    }

    fun close() {
        choosing.value = null
    }

    fun tickEveryone(shown: WhoItsForUiState) = tick(shown) { if (it == shown.ids) emptySet() else shown.ids }

    fun tick(id: String, shown: WhoItsForUiState) = tick(shown) { if (id in it) it - id else it + id }

    /** Each tick counts at once. With nobody ticked, what was chosen before stays saved for when it closes. */
    private fun tick(shown: WhoItsForUiState, change: (Set<String>) -> Set<String>) {
        val changed = choosing.value?.let { it.copy(ticked = change(it.ticked)) } ?: return
        choosing.value = changed
        val choice = whoCounts(changed.ticked.ifEmpty { changed.before }, shown.ids)
        scope.launch { preferences.saveWhoCounts(choice) }
    }

    private val WhoItsForUiState.ids get() = people.map { it.id }.toSet()

    /** @param before who was ticked when it opened, for when it closes with nobody ticked */
    private data class Choosing(val ticked: Set<String>, val before: Set<String>)
}

/** You, everybody added, and those of them who count. */
internal data class Everyone(
    val now: Instant,
    val you: Schedule,
    val people: List<Location>,
    val counted: List<Location>,
    val choice: WhoCounts,
    /** When you and everyone who counts are awake. */
    val shared: List<Stretch>,
) {
    /** The line that opens the sheet, or null when nobody has been added. */
    fun whoCountsText(format: LocationFormatPreference): String? =
        if (counted.isEmpty() && people.isNotEmpty()) "Only you" else whoCountsText(choice, people, format::label)

    fun toWhoItsFor(format: LocationFormatPreference, is24Hour: Boolean) = WhoItsForUiState(
        people = people.toRows(format, now, isChosen = { it in counted }),
        shared = sharedFromNow(shared, counted.size, now, you.zone, is24Hour),
    )
}

/** A box for each. They aren't ordered by who's awake, as on Today: boxes shouldn't move from one time to the next. */
internal fun List<Location>.toRows(
    format: LocationFormatPreference,
    now: Instant,
    isChosen: (Location) -> Boolean,
): List<WhoRow> = sortedByDescending { it.zone.offsetAt(now).totalSeconds }.map { person ->
    val label = format.label(person)
    val other = if (format.showsNames) person.regionName else person.name
    WhoRow(person.id, label, other.takeIf { it.isNotBlank() && it != label }, isChosen(person))
}

/** What someone goes by on screen. */
internal fun LocationFormatPreference.label(person: Location): String =
    if (showsNames) person.nameOrCity else person.regionName
