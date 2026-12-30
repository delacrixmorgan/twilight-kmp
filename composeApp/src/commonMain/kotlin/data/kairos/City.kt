package data.kairos

import data.daylight.TimeText
import data.daylight.toText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Somewhere a person can be. Some are regions: whatever people call the place they're in. */
@Serializable
data class City(
    val name: String,
    /** Empty when it isn't known, as for people who were saved with only a place. */
    val country: String,
    val zoneId: String,
) {
    fun timeAt(moment: Instant, is24Hour: Boolean): TimeText =
        moment.toLocalDateTime(TimeZone.of(zoneId)).time.toText(is24Hour)
}
