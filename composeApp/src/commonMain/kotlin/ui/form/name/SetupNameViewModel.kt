package ui.form.name

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.kairos.KairosRepository
import data.locationform.LocationFormRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SetupNameViewModel(
    private val store: LocationFormRepository,
    private val kairosRepository: KairosRepository
) : ViewModel() {

    private var _state = MutableStateFlow(SetupNameUiState())
    val state: StateFlow<SetupNameUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store.observeLocation().first().let { location ->
                _state.update {
                    it.copy(
                        locationName = location.label ?: "",
                        regionName = (location.regionName ?: "").ifBlank { getFallbackRegionName() ?: "" },
                        isEditMode = location.isEditMode,
                        continueButtonEnabled = !location.label.isNullOrBlank()
                    )
                }
            }
        }
    }

    private suspend fun getFallbackRegionName(): String? {
        return kairosRepository.search(requireNotNull(store.getZoneId().first()))?.city
    }

    fun onAction(action: SetupNameAction) {
        when (action) {
            is SetupNameAction.OnLocationNameUpdated -> {
                _state.update {
                    it.copy(
                        locationName = action.name,
                        continueButtonEnabled = action.name.isNotBlank()
                    )
                }
            }
            is SetupNameAction.OnRegionNameUpdated -> {
                _state.update { it.copy(regionName = action.name) }
            }
            SetupNameAction.OnContinueClicked -> {
                viewModelScope.launch {
                    store.saveName(state.value.locationName.trimEnd())
                    store.saveRegionName(state.value.regionName.ifBlank { getFallbackRegionName() ?: "" })
                    _state.update { it.copy(isSaved = true) }
                }
            }
            SetupNameAction.OnLeft -> _state.update { it.copy(isSaved = false) }
        }
    }
}

data class SetupNameUiState(
    var locationName: String = "",
    val regionName: String = "",
    val isEditMode: Boolean = false,
    val continueButtonEnabled: Boolean = false,
    val isSaved: Boolean = false,
)

sealed interface SetupNameAction {
    data class OnLocationNameUpdated(val name: String) : SetupNameAction
    data class OnRegionNameUpdated(val name: String) : SetupNameAction
    data object OnContinueClicked : SetupNameAction

    /** The next step has opened, so coming back here shouldn't open it again. */
    data object OnLeft : SetupNameAction
}