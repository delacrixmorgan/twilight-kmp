package data.daylight

import data.location.model.Location
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val kualaLumpur = TimeZone.of("Asia/Kuala_Lumpur")
internal val amsterdam = TimeZone.of("Europe/Amsterdam")

/** Tuesday 29 December 2026, 13:05 in Kuala Lumpur: the moment in the design's screenshots. */
internal val now = at("2026-12-29T13:05")

internal fun at(localTime: String, zone: TimeZone = kualaLumpur) = LocalDateTime.parse(localTime).toInstant(zone)

internal fun hours(wake: String, sleep: String): AwakeHours {
    fun minute(text: String) = text.split(":").let { (hour, minute) -> hour.toInt() * 60 + minute.toInt() }
    return AwakeHours(minute(wake), minute(sleep))
}

internal fun person(name: String, zoneId: String, hours: AwakeHours = AwakeHours.Default) = Location(
    id = name,
    name = name,
    regionName = zoneId.substringAfterLast('/').replace('_', ' '),
    zoneId = zoneId,
    awakeHours = hours,
)

internal val you = Schedule(kualaLumpur, AwakeHours.Default)
