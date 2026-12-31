package ui.dashboard.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.daylight.AppPresence
import data.daylight.Schedule
import data.daylight.SharedLine
import data.daylight.Stretch
import data.daylight.TimeText
import data.daylight.Wakefulness
import data.daylight.WhoCounts
import data.daylight.currentMinutes
import data.daylight.filter
import data.daylight.formatOffset
import data.daylight.formatSpan
import data.daylight.peopleInOrder
import data.daylight.schedule
import data.daylight.sharedAwake
import data.daylight.sharedFromNow
import data.daylight.sharedLine
import data.daylight.shortName
import data.daylight.shortText
import data.daylight.startOf
import data.daylight.timeState
import data.daylight.toText
import data.daylight.whoCounts
import data.daylight.whoCountsText
import data.kairos.KairosRepository
import data.location.LocationRepository
import data.location.RemovedPerson
import data.location.model.Location
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.LocationFormatPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import ui.who.WhoItsForUiState
import ui.who.WhoRow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TodayViewModel(
    private val preferences: PreferencesRepository,
    private val repository: LocationRepository,
    private val kairosRepository: KairosRepository,
    private val removedPerson: RemovedPerson,
    private val deviceClock: DeviceClock,
    private val presence: AppPresence,
    private val clock: Clock = Clock.System,
    private val deviceZone: () -> TimeZone = TimeZone::currentSystemDefault,
) : ViewModel() {

    private val place = MutableStateFlow(Place())

    /** While "Who's it for?" is open. */
    private val choosing = MutableStateFlow<Choosing?>(null)

    private val display = combine(
        preferences.getDateFormat(),
        deviceClock.is24Hour,
        preferences.getLocationFormat(),
        preferences.isHintUsed(),
    ) { dateFormat, deviceIs24Hour, locationFormat, isHintUsed ->
        Display(dateFormat.is24Hour(deviceIs24Hour), locationFormat, isHintUsed)
    }

    /** Worked out again when people, hours, the choice or the minute change, but not while the ruler moves. */
    private val everyone = combine(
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
            whoCounts = if (choosing == null) choice else whoCounts(choosing.ticked, people.ids),
            // On your own there's nobody to be awake with.
            shared = if (counted.isEmpty()) emptyList() else sharedAwake(counted.map { it.schedule } + you, now),
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(everyone, display, place, removedPerson.person, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    init {
        viewModelScope.launch {
            presence.longAbsences.drop(1).collect {
                place.value = Place()
                removedPerson.forget()
            }
        }
    }

    fun onAction(action: TodayAction) {
        when (action) {
            is TodayAction.OnTimeMoved -> {
                place.update { Place(action.moment, orderedAt = it.orderedAt ?: it.moment ?: currentMinute()) }
                removedPerson.forget()
                useHint()
            }
            is TodayAction.OnTimeSettled ->
                place.value = Place(action.moment.takeIf { it != currentMinute() })
            TodayAction.OnBackToNow -> place.value = Place()
            TodayAction.OnUndoClicked -> removedPerson.take()?.let { person ->
                viewModelScope.launch { repository.addLocation(person) }
            }
            TodayAction.OnOtherScreenOpened -> removedPerson.forget()
            TodayAction.OnWhoOpened -> {
                removedPerson.forget()
                val ticked = uiState.value.whoItsFor.people.filter { it.isChosen }.map { it.id }.toSet()
                choosing.compareAndSet(null, Choosing(ticked, before = ticked))
            }
            TodayAction.OnWhoClosed -> choosing.value = null
            TodayAction.OnEveryoneTicked -> tick { if (it == everyoneIds) emptySet() else everyoneIds }
            is TodayAction.OnPersonTicked -> tick { if (action.id in it) it - action.id else it + action.id }
        }
    }

    private val everyoneIds get() = uiState.value.whoItsFor.people.map { it.id }.toSet()

    /** Each tick counts at once. With nobody ticked, what was chosen before stays saved for when it closes. */
    private fun tick(change: (Set<String>) -> Set<String>) {
        val changed = choosing.value?.let { it.copy(ticked = change(it.ticked)) } ?: return
        choosing.value = changed
        val choice = whoCounts(changed.ticked.ifEmpty { changed.before }, everyoneIds)
        viewModelScope.launch { preferences.saveWhoCounts(choice) }
    }

    private fun currentMinute() = clock.now().startOf(1.minutes)

    /** It has done its job the first time someone moves time with a person on the list. */
    private fun useHint() {
        val state = uiState.value
        if (state.isHintUsed || state.people.isEmpty()) return
        viewModelScope.launch { if (!preferences.isHintUsed().first()) preferences.saveHintUsed() }
    }

    private fun toUiState(everyone: Everyone, display: Display, place: Place, removed: Location?): TodayUiState {
        val (now, you, people, counted, choice, shared) = everyone
        val zone = you.zone
        val shown = place.moment ?: now
        val yourTime = shown.toLocalDateTime(zone)
        val isToday = yourTime.date == now.toLocalDateTime(zone).date
        val offset = if (display.showsOffset) ", ${formatOffset(zone, shown)}" else ""

        return TodayUiState(
            isLoaded = true,
            now = now,
            shown = shown,
            isFollowingNow = place.moment == null,
            zone = zone,
            is24Hour = display.is24Hour,
            yourLabel = "You, ${if (isToday) kairosRepository.cityName(zone.id) else yourTime.date.shortText()}$offset",
            yourTime = yourTime.time.toText(display.is24Hour),
            distance = formatSpan(shown - now),
            people = peopleInOrder(people, place.orderedAt ?: shown).map { it.toRow(shown, zone, display) },
            whoCounts = if (counted.isEmpty() && people.isNotEmpty()) "Only you" else whoCountsText(choice, people, display::label),
            shared = shared,
            sharedLine = sharedLine(shared, counted.size, shown, now, zone, display.is24Hour),
            whoItsFor = WhoItsForUiState(
                // Not by who's awake, as on Today: the boxes shouldn't move from one time to the next.
                people = people.sortedByDescending { it.zone.offsetAt(now).totalSeconds }.map {
                    val label = display.label(it)
                    val other = if (display.locationFormat.showsNames) it.regionName else it.name
                    WhoRow(it.id, label, other.takeIf { it.isNotBlank() && it != label }, isChosen = it in counted)
                },
                shared = sharedFromNow(shared, counted.size, now, zone, display.is24Hour),
            ),
            isHintUsed = display.isHintUsed,
            removedName = removed?.nameOrCity,
        )
    }

    private fun Location.toRow(shown: Instant, yourZone: TimeZone, display: Display): PersonRow {
        val state = schedule.timeState(shown, yourZone)
        val words = listOfNotNull(
            when (state.wakefulness) {
                Wakefulness.Asleep -> "asleep"
                Wakefulness.JustUp -> "just up"
                Wakefulness.BedSoon -> "bed soon"
                Wakefulness.Awake -> null
            },
            state.weekday?.shortName(),
        )
        return PersonRow(
            id = id,
            name = display.label(this),
            words = words.joinToString("") { ", $it" },
            isAsleep = state.isAsleep,
            time = state.localTime.time.toText(display.is24Hour),
            offset = if (display.showsOffset) formatOffset(zone, shown) else null,
        )
    }

    /**
     * @param moment the time you've moved to, or null while following the present. It's a moment and
     * not a distance, so it stays put as minutes pass.
     * @param orderedAt while time is moving, the moment that people are still in order for
     */
    private data class Place(val moment: Instant? = null, val orderedAt: Instant? = null)

    private data class Display(val is24Hour: Boolean, val locationFormat: LocationFormatPreference, val isHintUsed: Boolean) {
        val showsOffset = locationFormat.showsOffset

        fun label(person: Location) = locationFormat.label(person)
    }

    private data class Everyone(
        val now: Instant,
        val you: Schedule,
        val people: List<Location>,
        val counted: List<Location>,
        val whoCounts: WhoCounts,
        val shared: List<Stretch>,
    )

    /** @param before who was ticked when it opened, for when it closes with nobody ticked */
    private data class Choosing(val ticked: Set<String>, val before: Set<String>)

    private val List<Location>.ids get() = map { it.id }.toSet()
}

data class TodayUiState(
    /** Until then there's only a background, so nothing shows in the wrong clock first. */
    val isLoaded: Boolean = false,
    /** The present, to the minute. */
    val now: Instant = Instant.fromEpochSeconds(0),
    /** The time on screen, which is [now] until you move away. */
    val shown: Instant = now,
    val isFollowingNow: Boolean = true,
    val zone: TimeZone = TimeZone.UTC,
    val is24Hour: Boolean = true,

    val yourLabel: String = "",
    val yourTime: TimeText = TimeText("", null),
    val distance: String = "",
    val people: List<PersonRow> = emptyList(),
    val whoCounts: String? = null,
    val shared: List<Stretch> = emptyList(),
    val sharedLine: SharedLine? = null,
    val isHintUsed: Boolean = true,
    val whoItsFor: WhoItsForUiState = WhoItsForUiState(),

    /** Who was just removed, while that can still be undone. */
    val removedName: String? = null,
) {
    val isAwayFromNow get() = shown != now

    /** With one person there's nothing to choose. */
    val canChooseWho get() = people.size > 1

    /** Its last line says "you're both awake", which is only true of two. */
    val showsHint get() = !isHintUsed && people.size == 1 && !isAwayFromNow && removedName == null
}

data class PersonRow(
    val id: String,
    /** Their name or city. It gets shorter when there's no room, and [words] don't. */
    val name: String,
    /** ", asleep, Wed", or nothing. */
    val words: String,
    val isAsleep: Boolean,
    val time: TimeText,
    val offset: String?,
) {
    /** All of it in one go, for a screen reader. It starts with the name, which is also what to say to tap it. */
    val spoken get() = listOfNotNull("$name$words", time.toString(), offset).joinToString()
}

sealed interface TodayAction {
    /** The ruler reached another minute on its way somewhere. */
    data class OnTimeMoved(val moment: Instant) : TodayAction

    /** The ruler came to rest. */
    data class OnTimeSettled(val moment: Instant) : TodayAction
    data object OnBackToNow : TodayAction

    /** Puts back who was just removed. */
    data object OnUndoClicked : TodayAction
    data object OnOtherScreenOpened : TodayAction

    /** "Who's it for?" opened, over Today. */
    data object OnWhoOpened : TodayAction
    data object OnWhoClosed : TodayAction
    data object OnEveryoneTicked : TodayAction
    data class OnPersonTicked(val id: String) : TodayAction
}

internal fun LocationFormatPreference.label(person: Location): String =
    if (showsNames) person.nameOrCity else person.regionName
