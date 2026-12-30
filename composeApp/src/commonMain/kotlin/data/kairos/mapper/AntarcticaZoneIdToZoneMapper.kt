package data.kairos.mapper

import data.kairos.model.Region
import data.kairos.model.Zone
import data.utils.Mapper

class AntarcticaZoneIdToZoneMapper : Mapper<List<String>, List<Zone>> {
    companion object {
        private val region = Region.Antarctica
    }

    override fun invoke(input: List<String>): List<Zone> = input.map { zoneIdString ->
        when (zoneIdString) {
            "$region/McMurdo" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("McMurdo Station"),
            )
            "$region/South_Pole" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("South Pole", "Amundsen-Scott"),
            )
            "$region/Palmer" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Palmer Station"),
            )
            "$region/Casey" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Casey Station"),
            )
            "$region/Davis" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Davis Station"),
            )
            "$region/Mawson" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Mawson Station"),
            )
            "$region/Macquarie" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Macquarie Island"),
            )
            "$region/DumontDUrville" -> Zone(
                zoneIdString, region,
                name = "Dumont d'Urville",
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Dumont d'Urville Station", "Adélie Land"),
            )
            "$region/Rothera" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Rothera Station", "Adelaide Island"),
            )
            "$region/Syowa" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Syowa Station", "East Ongul Island"),
            )
            "$region/Troll" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Troll Station", "Queen Maud Land"),
            )
            "$region/Vostok" -> Zone(
                zoneIdString, region,
                country = listOf("Antarctica", "AQ", "🇦🇶"),
                keywords = listOf("Vostok Station"),
            )
            else -> otherZone(zoneIdString, region)
        }
    }
}
