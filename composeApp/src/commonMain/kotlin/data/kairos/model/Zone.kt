package data.kairos.model

import kotlinx.datetime.TimeZone
import randomUUID

data class Zone(
    val zoneIdString: String,
    val region: Region,
    val id: String = randomUUID(),
    /** What it's called, when that isn't the end of [zoneIdString]. */
    private val name: String? = null,
    /** Its name first, then shorter ones. */
    val country: List<String> = listOf(),
    /** Other places that always keep the same time. The spelling here wins over the one in [zoneIdString]. */
    val keywords: List<String> = listOf(),
    /** Places that keep the same time in another country, by the name of that country. */
    val neighbours: Map<String, List<String>> = mapOf(),
) {
    val timeZone get() = TimeZone.of(zoneIdString)
    val city get() = name ?: zoneIdString.split("/").last().replace(Regex("[_-]"), " ")
}
