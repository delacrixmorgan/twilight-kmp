package data.kairos

import data.kairos.model.Region
import data.kairos.model.Zone
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Instant

private val Popular = listOf(
    "Asia/Kuala_Lumpur" to "Kuala Lumpur",
    "Asia/Tokyo" to "Tokyo",
    "Asia/Kolkata" to "Bengaluru",
    "Europe/Amsterdam" to "Amsterdam",
    "Europe/London" to "London",
    "Australia/Melbourne" to "Melbourne",
    "America/New_York" to "New York",
    "America/Los_Angeles" to "Los Angeles",
)

/** For countries with several zones, so the one most people live in doesn't come after a remote island. */
private val Large = listOf(
    "Australia/Sydney", "Australia/Brisbane", "Australia/Adelaide", "Australia/Perth", "Australia/Hobart",
    "America/Chicago", "America/Denver", "America/Phoenix", "America/Anchorage", "Pacific/Honolulu",
    "America/Toronto", "America/Vancouver", "America/Edmonton", "America/Winnipeg", "America/Halifax",
    "America/Mexico_City", "America/Tijuana", "America/Sao_Paulo", "America/Manaus", "America/Santiago",
    "America/Argentina/Buenos_Aires", "Asia/Shanghai", "Asia/Hong_Kong", "Asia/Singapore", "Asia/Seoul", "Asia/Jakarta",
    "Asia/Makassar", "Asia/Dubai", "Asia/Almaty", "Asia/Ulaanbaatar", "Europe/Paris", "Europe/Berlin", "Europe/Madrid",
    "Europe/Lisbon", "Europe/Rome", "Europe/Kyiv", "Europe/Istanbul", "Europe/Moscow", "Africa/Johannesburg",
    "Africa/Lagos", "Africa/Cairo", "Africa/Nairobi", "Pacific/Auckland",
)

/** What else people call a country, besides what the zones have for it. */
private val OtherCountryNames = mapOf(
    "United States" to listOf("USA", "America"),
    "United Kingdom" to listOf("GB", "Great Britain", "England", "Scotland", "Wales", "Northern Ireland"),
    "Netherlands" to listOf("Holland"),
    "United Arab Emirates" to listOf("Emirates"),
)

/** These only repeat zones of other regions, under names such as "Pacific" and "General". */
private val RepeatedRegions = setOf(Region.US, Region.Canada, Region.Brazil, Region.Chile, Region.Mexico)

/** Zones that were renamed or merged. Which ones a phone or browser still lists differs. */
internal val OldZones = mapOf(
    "Africa/Asmera" to "Africa/Asmara",
    "Africa/Timbuktu" to "Africa/Bamako",
    "America/Argentina/ComodRivadavia" to "America/Argentina/Catamarca",
    "America/Atka" to "America/Adak",
    "America/Buenos_Aires" to "America/Argentina/Buenos_Aires",
    "America/Catamarca" to "America/Argentina/Catamarca",
    "America/Coral_Harbour" to "America/Atikokan",
    "America/Cordoba" to "America/Argentina/Cordoba",
    "America/Ensenada" to "America/Tijuana",
    "America/Fort_Wayne" to "America/Indiana/Indianapolis",
    "America/Godthab" to "America/Nuuk",
    "America/Indianapolis" to "America/Indiana/Indianapolis",
    "America/Jujuy" to "America/Argentina/Jujuy",
    "America/Knox_IN" to "America/Indiana/Knox",
    "America/Louisville" to "America/Kentucky/Louisville",
    "America/Mendoza" to "America/Argentina/Mendoza",
    "America/Montreal" to "America/Toronto",
    "America/Nipigon" to "America/Toronto",
    "America/Pangnirtung" to "America/Iqaluit",
    "America/Porto_Acre" to "America/Rio_Branco",
    "America/Rainy_River" to "America/Winnipeg",
    "America/Rosario" to "America/Argentina/Cordoba",
    "America/Santa_Isabel" to "America/Tijuana",
    "America/Shiprock" to "America/Denver",
    "America/Thunder_Bay" to "America/Toronto",
    "America/Virgin" to "America/St_Thomas",
    "America/Yellowknife" to "America/Edmonton",
    "Asia/Ashkhabad" to "Asia/Ashgabat",
    "Asia/Calcutta" to "Asia/Kolkata",
    "Asia/Choibalsan" to "Asia/Ulaanbaatar",
    "Asia/Chongqing" to "Asia/Shanghai",
    "Asia/Chungking" to "Asia/Shanghai",
    "Asia/Dacca" to "Asia/Dhaka",
    "Asia/Harbin" to "Asia/Shanghai",
    "Asia/Istanbul" to "Europe/Istanbul",
    "Asia/Kashgar" to "Asia/Urumqi",
    "Asia/Katmandu" to "Asia/Kathmandu",
    "Asia/Macao" to "Asia/Macau",
    "Asia/Rangoon" to "Asia/Yangon",
    "Asia/Saigon" to "Asia/Ho_Chi_Minh",
    "Asia/Tel_Aviv" to "Asia/Jerusalem",
    "Asia/Thimbu" to "Asia/Thimphu",
    "Asia/Ujung_Pandang" to "Asia/Makassar",
    "Asia/Ulan_Bator" to "Asia/Ulaanbaatar",
    "Atlantic/Faeroe" to "Atlantic/Faroe",
    "Australia/ACT" to "Australia/Sydney",
    "Australia/Canberra" to "Australia/Sydney",
    "Australia/Currie" to "Australia/Hobart",
    "Australia/LHI" to "Australia/Lord_Howe",
    "Australia/NSW" to "Australia/Sydney",
    "Australia/North" to "Australia/Darwin",
    "Australia/Queensland" to "Australia/Brisbane",
    "Australia/South" to "Australia/Adelaide",
    "Australia/Tasmania" to "Australia/Hobart",
    "Australia/Victoria" to "Australia/Melbourne",
    "Australia/West" to "Australia/Perth",
    "Australia/Yancowinna" to "Australia/Broken_Hill",
    "Europe/Belfast" to "Europe/London",
    "Europe/Kiev" to "Europe/Kyiv",
    "Europe/Nicosia" to "Asia/Nicosia",
    "Europe/Tiraspol" to "Europe/Chisinau",
    "Europe/Uzhgorod" to "Europe/Kyiv",
    "Europe/Zaporozhye" to "Europe/Kyiv",
    "Pacific/Enderbury" to "Pacific/Kanton",
    "Pacific/Johnston" to "Pacific/Honolulu",
    "Pacific/Ponape" to "Pacific/Pohnpei",
    "Pacific/Samoa" to "Pacific/Pago_Pago",
    "Pacific/Truk" to "Pacific/Chuuk",
    "Pacific/Yap" to "Pacific/Chuuk",
)

private val TypedOffset = Regex("(?:utc|gmt)? ?([+\u2212-]) ?([0-9]{1,2})(?::?([0-5][0-9]))?")
private val UnfinishedOffset = Regex("(?:utc|gmt)? ?[+\u2212-]")

/** Finds cities by part of a name, a country or an offset such as "UTC+8". */
class CitySearch(private val kairosRepository: KairosRepository) {

    private val places: List<Place> by lazy(::listPlaces)

    /** What to show before anything is typed. Leaves out [yourZone], because you know what time it is there. */
    fun popular(yourZone: TimeZone): List<City> {
        val yours = OldZones[yourZone.id] ?: yourZone.id
        return Popular.filter { (zoneId) -> zoneId != yours }.mapNotNull { (zoneId, name) ->
            places.firstOrNull { it.city.zoneId == zoneId && it.city.name == name }?.city
        }
    }

    /** The best matches first. Offsets are the ones at [now], as they change when the clocks do. */
    fun search(query: String, now: Instant, yourZone: TimeZone): List<City> {
        val typed = query.trim().lowercase()
        if (fold(typed).isEmpty() && typed.none { it in "+-\u2212" }) return popular(yourZone)
        if (UnfinishedOffset.matches(typed)) return popular(yourZone)
        offsetMinutes(typed)?.let { return withOffset(it, now) }

        val wanted = fold(typed)
        val found = places.mapNotNull { place -> place.match(wanted)?.let { place to it } }
        if (found.isNotEmpty()) {
            return found
                .sortedWith(
                    compareBy<Pair<Place, Match>> { (_, match) -> match.quality }
                        .thenBy { (_, match) -> !match.isMain }
                        .thenBy { (place) -> place.rank }
                        .thenBy { (place) -> place.name }
                )
                .map { (place) -> place.city }
        }
        // "Melbourne, Australia"
        val words = wanted.split(' ')
        return places.filter { place -> words.all { place.hasWord(it) } }.inOrder()
    }

    private fun withOffset(minutes: Int, now: Instant): List<City> =
        places.filter { it.isMain && it.zone.offsetAt(now).totalSeconds == minutes * 60 }.inOrder()

    private fun List<Place>.inOrder() = sortedWith(compareBy({ it.rank }, { it.name })).map { it.city }

    /** Every place once, in the zone that's named after it if there is one. */
    private fun listPlaces(): List<Place> {
        val available = kairosRepository.zones.mapTo(mutableSetOf()) { it.zoneIdString }
        val zones = kairosRepository.zones.filter {
            it.region !in RepeatedRegions && OldZones[it.zoneIdString] !in available && it.country.isNotEmpty()
        }
        val main = zones.map { zone ->
            // Zones are named without accents or full stops, but their lists have them.
            val spelling = zone.keywords.firstOrNull { compact(it) == compact(zone.city) } ?: zone.city
            zone.toPlace(spelling, isMain = true)
        }
        val popular = Popular.toSet()
        val others = zones.flatMap { zone ->
            val here = zone.keywords.map { zone.toPlace(it, isMain = (zone.zoneIdString to it) in popular) }
            val abroad = zone.neighbours.flatMap { (country, names) ->
                names.map { zone.toPlace(it, isMain = false, country = listOf(country)) }
            }
            here + abroad
        }
        // Zones can share a list. A big one goes first, so Penang isn't saved with the time zone of Borneo.
        return (main + others.sortedWith(compareBy({ it.rank }, { it.city.zoneId }))).distinctBy { it.name to it.countries.first() }
    }

    private fun Zone.toPlace(name: String, isMain: Boolean, country: List<String> = this.country) = Place(
        city = City(name, country.first(), zoneIdString),
        zoneCity = fold(city),
        isMain = isMain,
        countryNames = country + OtherCountryNames[country.first()].orEmpty(),
    )
}

/** Lower is better. */
private object Quality {
    const val WHOLE = 0
    const val START = 1
    const val WORD = 2
    const val INSIDE = 3
}

/** @param isMain it's what the zone is named after, and not another place in its list */
private data class Match(val quality: Int, val isMain: Boolean)

/** @param isMain it stands for its zone when a country or an offset is typed */
private class Place(val city: City, private val zoneCity: String, val isMain: Boolean, countryNames: List<String>) {
    val name = fold(city.name)
    private val withoutSpaces = name.replace(" ", "")
    val countries = countryNames.filter { it.length > 3 }.map(::fold).ifEmpty { countryNames.map(::fold) }

    /** Such as "UK". Only a whole one counts, or typing "us" would find Russia. */
    private val shortNames = countryNames.filter { it.length <= 3 }.map(::fold)
    private val words by lazy { (countries + name).flatMap { it.split(' ') } + shortNames }

    val zone by lazy { TimeZone.of(city.zoneId) }
    val rank = Popular.indexOfFirst { it.first == city.zoneId }.takeIf { it >= 0 }
        ?: Large.indexOf(city.zoneId).takeIf { it >= 0 }?.let { it + Popular.size }
        ?: Int.MAX_VALUE

    fun match(wanted: String): Match? {
        val byName = quality(name, wanted)
            ?: Quality.INSIDE.takeIf { withoutSpaces.contains(wanted.replace(" ", "")) }
        // "Ho Chi Minh City" adds nothing to "Ho Chi Minh", unless that's what was typed.
        val repeatsZone = !isMain && name.startsWith("$zoneCity ") && zoneCity.contains(wanted)
        val byCountry = if (!isMain) null else {
            countries.mapNotNull { quality(it, wanted) }.minOrNull() ?: Quality.START.takeIf { wanted in shortNames }
        }
        val quality = listOfNotNull(byName.takeUnless { repeatsZone }, byCountry).minOrNull() ?: return null
        return Match(quality, isMain)
    }

    fun hasWord(start: String) = words.any { it.startsWith(start) }

    private fun quality(text: String, wanted: String): Int? = when {
        text == wanted -> Quality.WHOLE
        text.startsWith(wanted) -> Quality.START
        " $wanted" in text -> Quality.WORD
        wanted in text -> Quality.INSIDE
        else -> null
    }
}

/** "UTC+8", "+5:30", "GMT-3" and "utc" in minutes. Null if it isn't an offset. */
internal fun offsetMinutes(typed: String): Int? {
    val text = typed.trim().lowercase()
    if (text == "utc" || text == "gmt") return 0
    val (sign, hours, minutes) = TypedOffset.matchEntire(text)?.destructured ?: return null
    val total = hours.toInt() * 60 + (minutes.toIntOrNull() ?: 0)
    return if (sign == "+") total else -total
}

private const val PLAIN = "aaaaaaaaaaceeeeeeeeegiiiiiiiilnnnooooooooosssstttuuuuuuuuyyyzzzdrkh"
private const val ACCENTED = "àáâãäåāăąǎçèéêëēėęěẽğìíîïīįıỉļñńňòóôõöøōőỏśšşșťţțùúûüūůűủýÿỳźżžđřķħ"
private val Accents: Map<Char, String> = ACCENTED.indices.associate { ACCENTED[it] to PLAIN[it].toString() } + buildMap {
    "ćčċ".forEach { put(it, "c") }
    "ģġĝ".forEach { put(it, "g") }
    "łľĺ".forEach { put(it, "l") }
    "ņ".forEach { put(it, "n") }
    "ŕŗ".forEach { put(it, "r") }
    "ďð".forEach { put(it, "d") }
    "ạảấầẩẫậắằẳẵặ".forEach { put(it, "a") }
    "ẻẹếềểễệ".forEach { put(it, "e") }
    "ĩị".forEach { put(it, "i") }
    "ọốồổỗộơớờởỡợ".forEach { put(it, "o") }
    "ũụưứừửữự".forEach { put(it, "u") }
    "ỷỹỵ".forEach { put(it, "y") }
    put('ß', "ss")
    put('æ', "ae")
    put('œ', "oe")
    put('þ', "th")
}

private val CombiningMarks = '\u0300'..'\u036F'

/** Lower case, without accents, apostrophes or full stops, and with one space between words. */
internal fun fold(text: String): String = buildString {
    for (char in text.lowercase()) {
        when {
            char in CombiningMarks || char in "'\u2018\u2019\u02BB." -> Unit
            char.isWhitespace() || char in "-_/,()" -> if (isNotEmpty() && last() != ' ') append(' ')
            else -> append(Accents[char] ?: char)
        }
    }
}.trimEnd()

private fun compact(text: String) = fold(text).replace(" ", "")
