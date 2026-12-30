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
import data.daylight.sharedLine
import data.daylight.shortName
import data.daylight.shortText
import data.daylight.startOf
import data.daylight.timeState
import data.daylight.toText
import data.daylight.whoCountsText
import data.kairos.KairosRepository
import data.location.LocationRepository
import data.location.model.Location
import data.locationform.LocationFormRepository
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
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TodayViewModel(
    private val preferences: PreferencesRepository,
    private val repository: LocationRepository,
    private val kairosRepository: KairosRepository,
    private val locationFormRepository: LocationFormRepository,
    private val deviceClock: DeviceClock,
    private val presence: AppPresence,
    private val clock: Clock = Clock.System,
    private val deviceZone: () -> TimeZone = TimeZone::currentSystemDefault,
) : ViewModel() {

    private val place = MutableStateFlow(Place())
    private val dialog = MutableStateFlow(Dialog())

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
        currentMinutes(clock),
    ) { people, yourHours, choice, now ->
        val you = Schedule(deviceZone(), yourHours)
        val counted = choice.filter(people)
        Everyone(
            now = now,
            you = you,
            people = people,
            choice = choice,
            countedCount = counted.size,
            // On your own there's nobody to be awake with.
            shared = if (counted.isEmpty()) emptyList() else sharedAwake(counted.map { it.schedule } + you, now),
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(everyone, display, place, dialog, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    init {
        viewModelScope.launch {
            presence.longAbsences.drop(1).collect { place.value = Place() }
        }
    }

    fun onAction(action: TodayAction) {
        when (action) {
            is TodayAction.OnTimeMoved -> {
                place.update { Place(action.moment, orderedAt = it.orderedAt ?: it.moment ?: currentMinute()) }
                useHint()
            }
            is TodayAction.OnTimeSettled ->
                place.value = Place(action.moment.takeIf { it != currentMinute() })
            TodayAction.OnBackToNow -> place.value = Place()
            TodayAction.OnAddClicked -> viewModelScope.launch {
                locationFormRepository.clear()
                dialog.value = Dialog(isFormReady = true)
            }
            is TodayAction.OnPersonClicked -> dialog.update { it.copy(personId = action.id) }
            TodayAction.OnDialogDismissed -> dialog.update { it.copy(personId = null) }
            is TodayAction.OnEditClicked -> viewModelScope.launch {
                val person = action.person
                locationFormRepository.saveID(person.id)
                locationFormRepository.saveName(person.name)
                locationFormRepository.saveRegionName(person.regionName)
                locationFormRepository.saveZoneId(person.zoneId)
                dialog.value = Dialog(isFormReady = true)
            }
            is TodayAction.OnDeleteClicked -> viewModelScope.launch {
                dialog.update { it.copy(personId = null) }
                repository.deleteLocation(action.person.id)
            }
            TodayAction.OnFormOpened -> dialog.update { it.copy(isFormReady = false) }
        }
    }

    private fun currentMinute() = clock.now().startOf(1.minutes)

    /** It has done its job the first time someone moves time with a person on the list. */
    private fun useHint() {
        val state = uiState.value
        if (state.isHintUsed || state.people.isEmpty()) return
        viewModelScope.launch { if (!preferences.isHintUsed().first()) preferences.saveHintUsed() }
    }

    private fun toUiState(everyone: Everyone, display: Display, place: Place, dialog: Dialog): TodayUiState {
        val (now, you, people, choice) = everyone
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
            whoCounts = whoCountsText(choice, people, display::label),
            shared = everyone.shared,
            sharedLine = sharedLine(everyone.shared, everyone.countedCount, shown, now, zone, display.is24Hour),
            isHintUsed = display.isHintUsed,
            selectedPerson = people.firstOrNull { it.id == dialog.personId },
            isFormReady = dialog.isFormReady,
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

    private data class Dialog(val personId: String? = null, val isFormReady: Boolean = false)

    private data class Display(val is24Hour: Boolean, val locationFormat: LocationFormatPreference, val isHintUsed: Boolean) {
        val showsOffset = locationFormat == LocationFormatPreference.PlaceWithGMT ||
                locationFormat == LocationFormatPreference.PersonWithGMT

        fun label(person: Location) = locationFormat.label(person)
    }

    private data class Everyone(
        val now: Instant,
        val you: Schedule,
        val people: List<Location>,
        val choice: WhoCounts,
        val countedCount: Int,
        val shared: List<Stretch>,
    )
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

    val selectedPerson: Location? = null,
    val isFormReady: Boolean = false,
) {
    val isAwayFromNow get() = shown != now

    /** Its last line says "you're both awake", which is only true of two. */
    val showsHint get() = !isHintUsed && people.size == 1 && !isAwayFromNow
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
)

sealed interface TodayAction {
    /** The ruler reached another minute on its way somewhere. */
    data class OnTimeMoved(val moment: Instant) : TodayAction

    /** The ruler came to rest. */
    data class OnTimeSettled(val moment: Instant) : TodayAction
    data object OnBackToNow : TodayAction

    data object OnAddClicked : TodayAction
    data class OnPersonClicked(val id: String) : TodayAction
    data object OnDialogDismissed : TodayAction
    data class OnEditClicked(val person: Location) : TodayAction
    data class OnDeleteClicked(val person: Location) : TodayAction

    /** The form is showing, so coming back here shouldn't open it again. */
    data object OnFormOpened : TodayAction
}

internal fun LocationFormatPreference.label(person: Location): String = when (this) {
    LocationFormatPreference.Place,
    LocationFormatPreference.PlaceWithGMT -> person.regionName
    LocationFormatPreference.Person,
    LocationFormatPreference.PersonWithGMT -> person.nameOrCity
}
