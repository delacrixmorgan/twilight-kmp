package data.kairos.mapper

import data.kairos.model.Region
import data.kairos.model.Zone

/** For the zones that have no list of places of their own: at least their country, and a proper spelling. */
internal fun otherZone(zoneIdString: String, region: Region): Zone =
    otherZones[zoneIdString]?.copy(region = region) ?: Zone(zoneIdString, region)

/** `Zone` or `Zone=Its name`, with anything after a `|` being another place that keeps its time. */
private val otherZones: Map<String, Zone> = listOf(
    otherZones(
        listOf("United States", "US"),
        "America/Adak", "America/Boise", "America/Juneau", "America/Menominee", "America/Metlakatla", "America/Nome",
        "America/Sitka", "America/Yakutat", "America/Indiana/Indianapolis|Indiana", "America/Indiana/Knox",
        "America/Indiana/Marengo", "America/Indiana/Petersburg", "America/Indiana/Tell_City", "America/Indiana/Vevay",
        "America/Indiana/Vincennes", "America/Indiana/Winamac", "America/Kentucky/Louisville|Kentucky",
        "America/Kentucky/Monticello", "America/North_Dakota/Beulah", "America/North_Dakota/Center",
        "America/North_Dakota/New_Salem", "Pacific/Midway", "Pacific/Wake=Wake Island",
    ),
    otherZones(
        listOf("Canada", "CA"),
        "America/Atikokan", "America/Blanc-Sablon=Blanc-Sablon", "America/Cambridge_Bay", "America/Creston",
        "America/Dawson=Dawson City", "America/Dawson_Creek", "America/Fort_Nelson", "America/Glace_Bay",
        "America/Goose_Bay|Labrador", "America/Inuvik", "America/Iqaluit", "America/Moncton|New Brunswick|Fredericton|Saint John",
        "America/Rankin_Inlet", "America/Regina|Saskatchewan|Saskatoon", "America/Resolute", "America/Swift_Current",
        "America/Whitehorse|Yukon",
    ),
    otherZones(
        listOf("Mexico", "MX"),
        "America/Bahia_Banderas=Bahía de Banderas|Puerto Vallarta", "America/Chihuahua", "America/Ciudad_Juarez=Ciudad Juárez",
        "America/Hermosillo|Sonora", "America/Matamoros", "America/Mazatlan=Mazatlán|Baja California Sur|La Paz|Cabo San Lucas|San José del Cabo|Culiacán",
        "America/Merida=Mérida|Yucatán", "America/Ojinaga",
    ),
    otherZones(
        listOf("Brazil", "BR"),
        "America/Araguaina=Araguaína|Palmas", "America/Bahia|Salvador", "America/Belem=Belém", "America/Boa_Vista",
        "America/Campo_Grande", "America/Cuiaba=Cuiabá|Mato Grosso", "America/Eirunepe=Eirunepé", "America/Fortaleza|Natal|São Luís",
        "America/Maceio=Maceió|Aracaju", "America/Manaus|Amazonas", "America/Noronha=Fernando de Noronha",
        "America/Porto_Velho", "America/Recife", "America/Rio_Branco|Acre|Cruzeiro do Sul", "America/Santarem=Santarém",
    ),
    otherZones(
        listOf("Argentina", "AR"),
        "America/Argentina/Catamarca", "America/Argentina/Cordoba=Córdoba|Rosario|Santa Fe", "America/Argentina/Jujuy",
        "America/Argentina/La_Rioja", "America/Argentina/Mendoza", "America/Argentina/Rio_Gallegos=Río Gallegos",
        "America/Argentina/Salta|Bariloche|Neuquén", "America/Argentina/San_Juan", "America/Argentina/San_Luis",
        "America/Argentina/Tucuman=San Miguel de Tucumán", "America/Argentina/Ushuaia",
    ),
    otherZones(listOf("Chile", "CL"), "America/Coyhaique", "America/Punta_Arenas"),
    otherZones(
        listOf("Greenland", "GL"),
        "America/Nuuk", "America/Godthab=Nuuk", "America/Danmarkshavn", "America/Scoresbysund=Ittoqqortoormiit", "America/Thule",
    ),
    otherZones(
        listOf("Russia", "RU"),
        "Asia/Anadyr", "Asia/Barnaul", "Asia/Chita", "Asia/Irkutsk", "Asia/Kamchatka|Petropavlovsk-Kamchatsky",
        "Asia/Khandyga", "Asia/Krasnoyarsk", "Asia/Magadan", "Asia/Novokuznetsk", "Asia/Novosibirsk", "Asia/Omsk",
        "Asia/Sakhalin", "Asia/Srednekolymsk", "Asia/Tomsk", "Asia/Ust-Nera=Ust-Nera", "Asia/Vladivostok|Khabarovsk",
        "Asia/Yakutsk", "Asia/Yekaterinburg|Chelyabinsk|Perm|Tyumen|Ufa", "Europe/Astrakhan", "Europe/Kaliningrad",
        "Europe/Kirov", "Europe/Samara|Izhevsk", "Europe/Saratov", "Europe/Ulyanovsk", "Europe/Volgograd",
    ),
    otherZones(
        listOf("Kazakhstan", "KZ"),
        "Asia/Aqtau", "Asia/Aqtobe=Aktobe", "Asia/Atyrau", "Asia/Oral", "Asia/Qostanay", "Asia/Qyzylorda",
    ),
    otherZones(listOf("Ukraine", "UA"), "Europe/Simferopol"),
    otherZones(listOf("Cyprus", "CY"), "Asia/Famagusta", "Asia/Nicosia|Limassol|Larnaca|Paphos"),
    otherZones(listOf("Indonesia", "ID"), "Asia/Pontianak"),
    otherZones(listOf("Mongolia", "MN"), "Asia/Hovd"),
    otherZones(listOf("Germany", "DE"), "Europe/Busingen=Büsingen"),
    otherZones(listOf("Guernsey", "GG"), "Europe/Guernsey|Saint Peter Port"),
    otherZones(listOf("Åland", "Finland", "AX"), "Europe/Mariehamn"),
    otherZones(listOf("Kiribati", "KI"), "Pacific/Enderbury=Kanton"),
    otherZones(listOf("Anguilla", "AI"), "America/Anguilla|The Valley"),
    otherZones(listOf("Antigua and Barbuda", "AG"), "America/Antigua|Saint John's"),
    otherZones(listOf("Aruba", "AW"), "America/Aruba|Oranjestad"),
    otherZones(listOf("Bahamas", "BS"), "America/Nassau"),
    otherZones(listOf("Barbados", "BB"), "America/Barbados|Bridgetown"),
    otherZones(listOf("Belize", "BZ"), "America/Belize|Belmopan"),
    otherZones(listOf("British Virgin Islands", "VG"), "America/Tortola|Road Town"),
    otherZones(listOf("Caribbean Netherlands", "BQ"), "America/Kralendijk|Bonaire"),
    otherZones(listOf("Cayman Islands", "KY"), "America/Cayman|George Town"),
    otherZones(listOf("Curaçao", "CW"), "America/Curacao|Willemstad"),
    otherZones(listOf("Dominica", "DM"), "America/Dominica|Roseau"),
    otherZones(listOf("French Guiana", "GF"), "America/Cayenne"),
    otherZones(listOf("Grenada", "GD"), "America/Grenada|Saint George's"),
    otherZones(listOf("Guadeloupe", "GP"), "America/Guadeloupe|Pointe-à-Pitre"),
    otherZones(listOf("Guyana", "GY"), "America/Guyana|Georgetown"),
    otherZones(listOf("Martinique", "MQ"), "America/Martinique|Fort-de-France"),
    otherZones(listOf("Montserrat", "MS"), "America/Montserrat"),
    otherZones(listOf("Saint Barthélemy", "BL"), "America/St_Barthelemy=Saint Barthélemy|Gustavia"),
    otherZones(listOf("Saint Kitts and Nevis", "KN"), "America/St_Kitts=Saint Kitts|Basseterre"),
    otherZones(listOf("Saint Lucia", "LC"), "America/St_Lucia=Saint Lucia|Castries"),
    otherZones(listOf("Saint Martin", "MF"), "America/Marigot"),
    otherZones(listOf("Saint Pierre and Miquelon", "PM"), "America/Miquelon"),
    otherZones(listOf("Saint Vincent and the Grenadines", "VC"), "America/St_Vincent=Saint Vincent|Kingstown"),
    otherZones(listOf("Sint Maarten", "SX"), "America/Lower_Princes=Lower Prince's Quarter|Philipsburg"),
    otherZones(listOf("Suriname", "SR"), "America/Paramaribo"),
    otherZones(listOf("Trinidad and Tobago", "TT"), "America/Port_of_Spain"),
    otherZones(listOf("Turks and Caicos Islands", "TC"), "America/Grand_Turk"),
    otherZones(listOf("US Virgin Islands", "VI"), "America/St_Thomas=Saint Thomas|Charlotte Amalie"),
).flatten().associateBy { it.zoneIdString }

private fun otherZones(country: List<String>, vararg zones: String): List<Zone> = zones.map { text ->
    val names = text.split('|')
    val zoneId = names.first().substringBefore('=')
    Zone(
        zoneIdString = zoneId,
        region = Region.valueOf(zoneId.substringBefore('/')),
        name = names.first().substringAfter('=', "").ifEmpty { null },
        country = country,
        keywords = names.drop(1),
    )
}
