package data.location.model

import data.daylight.AwakeHours
import kotlinx.datetime.TimeZone
import randomUUID

data class Location(
    val id: String = randomUUID(),
    /** Can be empty, in which case they go by their city: see [nameOrCity]. */
    val name: String,
    val regionName: String,
    val zoneId: String,
    val awakeHours: AwakeHours = AwakeHours.Default,
) {
    val zone get() = TimeZone.of(zoneId)
    val nameOrCity get() = name.ifBlank { regionName }
}
