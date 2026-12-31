package com.delacrixmorgan.twilight.android.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.location.LocationRepository
import data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ui.who.WhoRow
import ui.who.toRows
import kotlin.time.Clock

data class WidgetPeopleUiState(
    val isLoaded: Boolean = false,
    /** How many people the widget has room for, besides you. */
    val room: Int = 0,
    val people: List<WhoRow> = emptyList(),
    val isSaved: Boolean = false,
) {
    /** With room for one, ticking someone else moves the tick there. */
    val isFull: Boolean get() = room > 1 && people.count { it.isChosen } >= room
}

sealed interface WidgetPeopleAction {
    data class OnPersonClick(val id: String) : WidgetPeopleAction
    data object OnDone : WidgetPeopleAction
}

/** Picks who's on one widget. */
class WidgetPeopleViewModel(
    private val widgetId: Int,
    private val kind: WidgetKind,
    private val picked: PickedForWidget,
    locations: LocationRepository,
    preferences: PreferencesRepository,
    clock: Clock = Clock.System,
) : ViewModel() {
    private val ticked = MutableStateFlow<Set<String>?>(null)
    private val isSaved = MutableStateFlow(false)

    init {
        viewModelScope.launch { ticked.value = picked.get(widgetId) }
    }

    val uiState: StateFlow<WidgetPeopleUiState> = combine(
        locations.getLocations(),
        preferences.getLocationFormat(),
        ticked.filterNotNull(),
        isSaved,
    ) { people, format, ticked, isSaved ->
        WidgetPeopleUiState(
            isLoaded = true,
            room = kind.room,
            people = people.toRows(format, clock.now(), isChosen = { it.id in ticked }),
            isSaved = isSaved,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WidgetPeopleUiState())

    fun onAction(action: WidgetPeopleAction) {
        // Without anyone who has been removed since, because they'd take up room.
        val chosen = uiState.value.people.filter { it.isChosen }.map { it.id }.toSet()
        when (action) {
            is WidgetPeopleAction.OnPersonClick -> when {
                action.id in chosen -> ticked.value = chosen - action.id
                kind.room == 1 -> ticked.value = setOf(action.id)
                chosen.size < kind.room -> ticked.value = chosen + action.id
            }
            WidgetPeopleAction.OnDone -> viewModelScope.launch {
                picked.save(widgetId, chosen)
                isSaved.value = true
            }
        }
    }
}
