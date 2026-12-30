package ui.who

import data.daylight.SharedFromNow

/** Who counts towards the shared times. */
data class WhoItsForUiState(
    val people: List<WhoRow> = emptyList(),
    val shared: SharedFromNow = SharedFromNow(""),
) {
    val isEveryone get() = people.all { it.isChosen }

    /** Closing it like this would leave nothing to choose from, so there's no Done. */
    val isNobody get() = people.none { it.isChosen }
}

data class WhoRow(
    val id: String,
    /** Their name or city, as on Today. */
    val label: String,
    /** The other of the two, if they have both. */
    val beside: String?,
    val isChosen: Boolean,
)
