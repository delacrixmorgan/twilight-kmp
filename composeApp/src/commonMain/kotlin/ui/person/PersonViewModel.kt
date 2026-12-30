package ui.person

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.daylight.AwakeHours
import data.daylight.currentMinutes
import data.kairos.City
import data.kairos.CitySearch
import data.location.LocationRepository
import data.location.RemovedPerson
import data.location.model.Location
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

private const val KEY_DRAFT = "draft"

/** @param id who to edit, or null to add someone */
class PersonViewModel(
    private val id: String?,
    private val savedState: SavedStateHandle,
    private val repository: LocationRepository,
    preferences: PreferencesRepository,
    private val citySearch: CitySearch,
    private val removedPerson: RemovedPerson,
    deviceClock: DeviceClock,
    clock: Clock = Clock.System,
    private val deviceZone: () -> TimeZone = TimeZone::currentSystemDefault,
) : ViewModel() {

    private val form = MutableStateFlow<Form?>(null)
    private val isDone = MutableStateFlow(false)

    /** Until this is over, a second tap would save or remove them twice. */
    private var isFinishing = false

    private val is24Hour = combine(preferences.getDateFormat(), deviceClock.is24Hour) { format, deviceIs24Hour ->
        format.is24Hour(deviceIs24Hour)
    }

    private val now = currentMinutes(clock)

    /** Searched again when the query or the minute changes, but not for every step of the awake hours. */
    private val cities = combine(
        form.map { form -> form?.draft?.takeIf { it.isChoosingCity }?.query }.distinctUntilChanged(),
        now,
    ) { query, now -> if (query == null) null else citySearch.search(query, now, deviceZone()) }
        .distinctUntilChanged()

    val uiState: StateFlow<PersonUiState> = combine(form, cities, now, is24Hour, isDone, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonUiState())

    init {
        viewModelScope.launch {
            val person = id?.let { id -> repository.getLocations().first().firstOrNull { it.id == id } }
            if (id != null && person == null) {
                // Such as an old link to someone who has been removed since.
                isDone.value = true
                return@launch
            }
            val start = person?.toDraft() ?: Draft()
            form.value = Form(person, start, draft = restoredDraft() ?: start)
        }
    }

    fun onAction(action: PersonAction) {
        when (action) {
            is PersonAction.OnNameChanged -> change { copy(name = action.name) }
            is PersonAction.OnQueryChanged -> change { copy(query = action.query) }
            is PersonAction.OnCityPicked -> change { copy(city = action.city, isChoosingCity = false, query = "") }
            PersonAction.OnChangeCity -> change { copy(isChoosingCity = true, query = "") }
            PersonAction.OnKeepCity -> change { copy(isChoosingCity = city == null, query = "") }
            is PersonAction.OnHoursChanged ->
                change { copy(wakeMinute = action.hours.wakeMinute, sleepMinute = action.hours.sleepMinute) }
            PersonAction.OnSave -> save()
            PersonAction.OnRemove -> remove()
        }
    }

    private fun change(change: Draft.() -> Draft) {
        val current = form.value ?: return
        val draft = current.draft.change()
        form.value = current.copy(draft = draft)
        savedState[KEY_DRAFT] = Json.encodeToString(draft)
    }

    /** What was filled in before the system closed the app in the background. */
    private fun restoredDraft(): Draft? =
        savedState.get<String>(KEY_DRAFT)?.let { runCatching { Json.decodeFromString<Draft>(it) }.getOrNull() }

    private fun save() {
        val (person, _, draft) = form.value ?: return
        val city = draft.city.takeUnless { draft.isChoosingCity } ?: return
        finish {
            val name = draft.name.trim()
            if (person == null) {
                repository.addLocation(
                    Location(name = name, regionName = city.name, zoneId = city.zoneId, awakeHours = draft.hours)
                )
            } else {
                repository.updateLocation(
                    person.copy(name = name, regionName = city.name, zoneId = city.zoneId, awakeHours = draft.hours)
                )
            }
        }
    }

    private fun remove() {
        val person = form.value?.person ?: return
        finish {
            repository.deleteLocation(person.id)
            removedPerson.keep(person)
        }
    }

    private fun finish(work: suspend () -> Unit) {
        if (isFinishing) return
        isFinishing = true
        viewModelScope.launch {
            work()
            isDone.value = true
        }
    }

    private fun toUiState(
        form: Form?,
        cities: List<City>?,
        now: Instant,
        is24Hour: Boolean,
        isDone: Boolean,
    ): PersonUiState {
        if (form == null) return PersonUiState(isDone = isDone)
        val (person, start, draft) = form
        return PersonUiState(
            isLoaded = true,
            title = person?.nameOrCity ?: "Add someone",
            name = draft.name,
            query = draft.query,
            city = draft.city.takeUnless { draft.isChoosingCity },
            cities = cities.orEmpty(),
            hasNoMatch = draft.isChoosingCity && cities?.isEmpty() == true,
            now = now,
            is24Hour = is24Hour,
            awakeHours = draft.hours,
            saveLabel = if (person == null) "Add" else "Save",
            removeLabel = person?.let { "Remove ${it.nameOrCity}" }.takeUnless { draft.isChoosingCity },
            canKeepCity = draft.isChoosingCity && draft.city != null,
            isChanged = draft.isChangedFrom(start),
            isDone = isDone,
        )
    }

    /**
     * @param person as saved, or null for someone new
     * @param start what the form had in it when it opened
     */
    private data class Form(val person: Location?, val start: Draft, val draft: Draft)
}

/** What's filled in so far. */
@Serializable
private data class Draft(
    val name: String = "",
    /** Stays while another one is being chosen, to go back to. */
    val city: City? = null,
    val isChoosingCity: Boolean = city == null,
    val query: String = "",
    val wakeMinute: Int = AwakeHours.Default.wakeMinute,
    val sleepMinute: Int = AwakeHours.Default.sleepMinute,
) {
    val hours get() = AwakeHours(wakeMinute, sleepMinute)

    fun isChangedFrom(other: Draft) = name.trim() != other.name.trim() || hours != other.hours ||
            // Saved cities come without their country.
            city?.name != other.city?.name || city?.zoneId != other.city?.zoneId
}

private fun Location.toDraft() = Draft(
    name = name,
    // The name can be one of their own, from when places could be renamed.
    city = City(regionName, country = "", zoneId = zoneId),
    wakeMinute = awakeHours.wakeMinute,
    sleepMinute = awakeHours.sleepMinute,
)

data class PersonUiState(
    val isLoaded: Boolean = false,
    val title: String = "",
    val name: String = "",
    val query: String = "",
    /** Null while it's being chosen from [cities]. */
    val city: City? = null,
    val cities: List<City> = emptyList(),
    val hasNoMatch: Boolean = false,
    /** The present, to the minute. */
    val now: Instant = Instant.fromEpochSeconds(0),
    val is24Hour: Boolean = true,
    val awakeHours: AwakeHours = AwakeHours.Default,
    val saveLabel: String = "",
    /** Null when there's nobody to remove, or no room for it. */
    val removeLabel: String? = null,
    /** They had a city before this one was being chosen. */
    val canKeepCity: Boolean = false,
    val isChanged: Boolean = false,
    /** Saved, removed or never there: there's nothing left to do on this screen. */
    val isDone: Boolean = false,
) {
    val canSave get() = city != null
}

sealed interface PersonAction {
    data class OnNameChanged(val name: String) : PersonAction
    data class OnQueryChanged(val query: String) : PersonAction
    data class OnCityPicked(val city: City) : PersonAction
    data object OnChangeCity : PersonAction

    /** Goes back to the city they had. */
    data object OnKeepCity : PersonAction
    data class OnHoursChanged(val hours: AwakeHours) : PersonAction
    data object OnSave : PersonAction
    data object OnRemove : PersonAction
}
