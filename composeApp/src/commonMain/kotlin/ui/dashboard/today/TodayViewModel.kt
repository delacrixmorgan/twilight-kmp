package ui.dashboard.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import data.kairos.KairosRepository
import data.location.LocationRepository
import data.location.model.Location
import data.locationform.LocationFormRepository
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.LocationFormatPreference
import data.utils.now
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import nav.Routes
import org.koin.core.component.KoinComponent
import kotlin.time.ExperimentalTime

class TodayViewModel(
    private val preferences: PreferencesRepository,
    private val repository: LocationRepository,
    private val kairosRepository: KairosRepository,
    private val locationFormRepository: LocationFormRepository,
    private val deviceClock: DeviceClock,
) : ViewModel(), KoinComponent {
    companion object {
        const val SCROLL_WHEEL_PAGE_SIZE = 300
        const val SMOOTH_SCROLL_IN_MINUTES_THRESHOLD = 5 * 60
    }

    private var _state = MutableStateFlow(TodayUiState(is24Hour = deviceClock.is24Hour.value))
    val state: StateFlow<TodayUiState> = _state.asStateFlow()

    init {
        loadPreferences()
        loadLocations()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            launch {
                combine(preferences.getDateFormat(), deviceClock.is24Hour) { choice, deviceIs24Hour ->
                    choice.is24Hour(deviceIs24Hour)
                }.collect { is24Hour ->
                    _state.update { it.copy(is24Hour = is24Hour) }
                }
            }
            launch {
                preferences.getLocationFormat().collect { locationFormat ->
                    _state.update { it.copy(locationFormatPreference = locationFormat) }
                }
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun loadLocations() {
        val zoneId = TimeZone.currentSystemDefault().id
        val city = kairosRepository.cityName(zoneId)
        _state.update {
            it.copy(localLocation = Location(name = city, regionName = city, zoneId = zoneId))
        }
        viewModelScope.launch {
            repository.getLocations().collect { locations ->
                _state.update {
                    it.copy(
                        locations = locations.sortedBy { location ->
                            LocalDateTime.now(location.zone).toInstant(TimeZone.UTC).epochSeconds
                        }
                    )
                }
            }
        }
    }

    fun onAction(navHostController: NavHostController, action: TodayAction) {
        when (action) {
            TodayAction.OpenCreateLocation -> {
                viewModelScope.launch {
                    locationFormRepository.clear()
                    navHostController.navigate(Routes.FormSelectZone)
                }
            }
            TodayAction.CloseEditLocationDialog -> {
                _state.update { it.copy(openEditLocationDialog = false) }

            }
            TodayAction.OnItemEditClicked -> {
                viewModelScope.launch {
                    state.value.selectedLocation?.let {
                        locationFormRepository.saveID(it.id)
                        locationFormRepository.saveName(it.name)
                        locationFormRepository.saveRegionName(it.regionName)
                        locationFormRepository.saveZoneId(it.zoneId)
                    }
                    _state.update {
                        it.copy(
                            openEditLocation = true,
                            openEditLocationDialog = false
                        )
                    }
                    navHostController.navigate(Routes.FormSelectZone)
                }
            }
            TodayAction.OnItemDeleteClicked -> {
                viewModelScope.launch {
                    state.value.selectedLocation?.id?.let { locationId ->
                        repository.deleteLocation(locationId)
                        _state.update {
                            it.copy(
                                selectedLocation = null,
                                openEditLocationDialog = false
                            )
                        }
                    }
                }
            }
            is TodayAction.OnSelectedLocation -> {
                _state.update {
                    it.copy(
                        selectedLocation = action.location,
                        openEditLocationDialog = true
                    )
                }
            }
            is TodayAction.OnScrollToTopClicked -> {
                _state.update { it.copy(scrollToTop = action.scroll) }
            }
            is TodayAction.OnTimeWheelScrolled -> {
                _state.update {
                    it.copy(
                        offsetInMinutes = action.offsetInMinutes,
                        formattedOffSetInMinutes = "+ ${formatOffSetInMinutes(action.offsetInMinutes)}",
                        isFirstItemVisible = action.isFirstItemVisible,
                    )
                }
            }
        }
    }

    private fun formatOffSetInMinutes(offSetMinutes: Int): String {
        val days = offSetMinutes / (24 * 60)
        val hours = (offSetMinutes % (24 * 60)) / 60
        val minutes = offSetMinutes % 60

        return buildString {
            if (days != 0) append("${days}d ")
            if (hours != 0) append("${hours}h ")
            append("${minutes}m")
        }
    }
}

data class TodayUiState(
    val localLocation: Location? = null,
    val locations: List<Location> = emptyList(),
    val selectedLocation: Location? = null,

    val offsetInMinutes: Int = 0,
    val formattedOffSetInMinutes: String = "",
    val isFirstItemVisible: Boolean = false,
    val is24Hour: Boolean = true,
    val locationFormatPreference: LocationFormatPreference = LocationFormatPreference.Default,

    val openAddLocation: Boolean = false,
    val openEditLocation: Boolean = false,
    val openEditLocationDialog: Boolean = false,

    val scrollToTop: Boolean = false
)

sealed interface TodayAction {
    data object OpenCreateLocation : TodayAction
    data object CloseEditLocationDialog : TodayAction

    data object OnItemEditClicked : TodayAction
    data object OnItemDeleteClicked : TodayAction
    data class OnSelectedLocation(val location: Location) : TodayAction
    data class OnScrollToTopClicked(val scroll: Boolean) : TodayAction
    data class OnTimeWheelScrolled(val offsetInMinutes: Int, val isFirstItemVisible: Boolean) : TodayAction
}