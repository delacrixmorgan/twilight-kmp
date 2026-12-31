package ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.daylight.ShareCard
import data.daylight.shareCard
import data.kairos.KairosRepository
import data.location.LocationRepository
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.LocationFormatPreference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import ui.who.Everyone
import ui.who.WhoItsForChoice
import ui.who.WhoItsForUiState
import kotlin.time.Clock
import kotlin.time.Instant

/** @param moment the time to share, or null to keep up with the present */
class ShareViewModel(
    private val moment: Instant?,
    preferences: PreferencesRepository,
    repository: LocationRepository,
    private val kairosRepository: KairosRepository,
    deviceClock: DeviceClock,
    clock: Clock = Clock.System,
    deviceZone: () -> TimeZone = TimeZone::currentSystemDefault,
) : ViewModel() {

    private val who = WhoItsForChoice(preferences, repository, clock, deviceZone, viewModelScope)

    val uiState: StateFlow<ShareUiState> = combine(
        who.everyone,
        preferences.getDateFormat(),
        deviceClock.is24Hour,
        preferences.getLocationFormat(),
    ) { everyone, dateFormat, deviceIs24Hour, locationFormat ->
        toUiState(everyone, dateFormat.is24Hour(deviceIs24Hour), locationFormat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShareUiState())

    fun onAction(action: ShareAction) {
        val shown = uiState.value.whoItsFor
        when (action) {
            ShareAction.OnWhoOpened -> who.open(shown)
            ShareAction.OnWhoClosed -> who.close()
            ShareAction.OnEveryoneTicked -> who.tickEveryone(shown)
            is ShareAction.OnPersonTicked -> who.tick(action.id, shown)
        }
    }

    private fun toUiState(everyone: Everyone, is24Hour: Boolean, locationFormat: LocationFormatPreference) = ShareUiState(
        whoCounts = everyone.whoCountsText(locationFormat),
        // The card gets nobody else to begin with, so it can't show them by mistake.
        card = shareCard(
            moment = moment ?: everyone.now,
            you = everyone.you,
            yourCity = kairosRepository.cityName(everyone.you.zone.id),
            people = everyone.counted,
            is24Hour = is24Hour,
        ),
        whoItsFor = everyone.toWhoItsFor(locationFormat, is24Hour),
    )
}

data class ShareUiState(
    /** Who's on the card, or null when nobody has been added. */
    val whoCounts: String? = null,
    /** Null until it's loaded. */
    val card: ShareCard? = null,
    val whoItsFor: WhoItsForUiState = WhoItsForUiState(),
) {
    /** With one person there's nothing to choose. */
    val canChooseWho get() = whoItsFor.people.size > 1
}

sealed interface ShareAction {
    /** "Who's it for?" opened, over Share. */
    data object OnWhoOpened : ShareAction
    data object OnWhoClosed : ShareAction
    data object OnEveryoneTicked : ShareAction
    data class OnPersonTicked(val id: String) : ShareAction
}
