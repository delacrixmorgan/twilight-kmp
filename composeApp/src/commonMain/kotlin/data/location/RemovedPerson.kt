package data.location

import data.location.model.Location
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * The person removed last, until it's too late to undo. They're already deleted by then and this copy
 * is only in memory, so closing the app can't bring them back by surprise.
 */
class RemovedPerson {
    private val _person = MutableStateFlow<Location?>(null)
    val person: StateFlow<Location?> = _person.asStateFlow()

    fun keep(person: Location) {
        _person.value = person
    }

    /** Gives the copy once, so a double tap on Undo can't add them twice. */
    fun take(): Location? = _person.getAndUpdate { null }

    fun forget() {
        _person.value = null
    }
}
