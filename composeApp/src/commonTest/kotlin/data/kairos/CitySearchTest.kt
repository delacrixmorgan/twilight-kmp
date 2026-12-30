package data.kairos

import data.daylight.at
import data.daylight.kualaLumpur
import data.daylight.now
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CitySearchTest {

    private val repository = KairosRepository()
    private val cities = CitySearch(repository)

    private fun search(query: String) = cities.search(query, now, kualaLumpur)
    private fun names(query: String) = search(query).map { it.name }
    private fun zones(query: String) = search(query).map { it.zoneId }

    @Test
    fun `Given nothing typed When searching Then popular cities show without your own`() {
        val popular = listOf("Tokyo", "Bengaluru", "Amsterdam", "London", "Melbourne", "New York", "Los Angeles")
        assertEquals(popular, names(""))
        assertEquals(popular, names("  "))
        assertEquals("Kuala Lumpur", cities.popular(TimeZone.of("Asia/Tokyo")).first().name)
        assertFalse(cities.popular(TimeZone.of("Asia/Kolkata")).any { it.name == "Bengaluru" })
    }

    @Test
    fun `Given your own city When searching Then it is found`() = assertEquals("Kuala Lumpur", names("kuala l").first())

    @Test
    fun `Given a name with spaces When searching Then it is found`() {
        assertEquals("New York", names("New York").first())
        assertEquals("Kuala Lumpur", names("Kuala Lumpur").first())
        assertEquals("New York", names("newyork").first())
        assertEquals("Kuala Lumpur", names(" kuala   lumpur ").first())
    }

    @Test
    fun `Given Indonesian cities When searching for one Then the others stay away`() {
        assertEquals(listOf("Asia/Jakarta"), zones("Jakarta"))
        assertEquals(listOf("Asia/Makassar"), zones("Makassar"))
        assertEquals(listOf("Asia/Jayapura"), zones("Jayapura"))
        assertEquals(City("Bali", "Indonesia", "Asia/Makassar"), search("bali").first())
    }

    @Test
    fun `Given a place in a zone's list When searching Then that place comes back`() {
        assertEquals(City("Penang", "Malaysia", "Asia/Kuala_Lumpur"), search("penang").single())
        assertEquals(City("Pristina", "Kosovo", "Europe/Belgrade"), search("pristina").single())
        assertEquals(City("Seattle", "United States", "America/Los_Angeles"), search("seattle").single())
    }

    @Test
    fun `Given several matches When searching Then the zone's own city comes first`() {
        assertEquals("Manila", names("manila").first())
        assertEquals("Ho Chi Minh", names("ho chi").single())
        assertEquals("Ho Chi Minh City", names("ho chi minh city").single())
    }

    @Test
    fun `Given a country When searching Then its largest cities come first`() {
        assertEquals(listOf("Melbourne", "Sydney", "Brisbane", "Adelaide", "Perth", "Hobart"), names("austr").take(6))
        assertEquals(listOf("Bengaluru", "Kolkata"), names("india").take(2))
        assertEquals("London", names("uk").first())
        assertEquals("New York", names("usa").first())
        assertEquals("Mexico City", names("mexico").first())
    }

    @Test
    fun `Given accents and capitals When searching Then they make no difference`() {
        val saoPaulo = City("São Paulo", "Brazil", "America/Sao_Paulo")
        listOf("sao paulo", "SÃO PAULO", "São Paulo", "sa\u0303o").forEach { assertEquals(saoPaulo, search(it).first(), it) }
        assertEquals("İzmir", names("izmir").single())
        assertEquals("St. John's", names("st johns").first())
        assertEquals("St. John's", names("St. John\u2019s").first())
        assertEquals("Port-au-Prince", names("port au prince").single())
        assertEquals("Da Nang", names("Đà Nẵng").single())
    }

    @Test
    fun `Given a city and its country When searching Then it is found`() {
        assertEquals(listOf("Melbourne"), names("Melbourne, Australia"))
        assertEquals(listOf("Paris"), names("paris france"))
    }

    @Test
    fun `Given an offset When searching Then cities with that time show`() {
        assertEquals("Kuala Lumpur", names("UTC+8").first())
        assertTrue(names("utc +8").containsAll(listOf("Perth", "Singapore", "Shanghai", "Manila")))
        assertEquals(listOf("Bengaluru", "Kolkata"), names("+5:30").take(2))
        assertEquals(names("+5:30"), names("GMT+0530"))
        assertTrue("São Paulo" in names("GMT-3"))
        assertEquals(names("GMT-3"), names("gmt\u22123"))
        assertEquals("London", names("UTC").first())
        assertEquals(emptyList(), names("+99"))
    }

    @Test
    fun `Given an offset When the clocks have changed Then it finds other cities`() {
        val summer = at("2026-07-01T12:00")
        assertTrue("London" in names("UTC+0"))
        assertFalse(cities.search("UTC+0", summer, kualaLumpur).any { it.name == "London" })
        assertTrue(cities.search("UTC+1", summer, kualaLumpur).any { it.name == "London" })
    }

    @Test
    fun `Given a half-typed offset When searching Then nothing jumps to no match`() {
        listOf("+", "-", "utc+", "GMT -").forEach { assertEquals(cities.popular(kualaLumpur), search(it), it) }
    }

    @Test
    fun `Given something else When searching Then nothing is found`() {
        assertEquals(emptyList(), names("zzzz"))
        assertEquals(emptyList(), names("?"))
    }

    @Test
    fun `Given a name that is not a place When searching Then it isn't offered`() {
        assertFalse(names("general").contains("General"))
        assertFalse(names("research").any())
        assertFalse(names("rangoon").contains("Rangoon"))
        assertEquals("Kyiv", names("kyiv").single())
    }

    @Test
    fun `Given every zone When listed Then only old names are without a country`() {
        val withoutCountry = repository.zones.filter { it.country.isEmpty() }.map { it.zoneIdString }
        assertEquals(emptyList(), withoutCountry.filter { it !in OldZones })
    }

    /** Otherwise a search for one place could save the time of another. */
    @Test
    fun `Given a place listed twice in a country When compared Then both have the same time`() {
        val moments = listOf(now, at("2026-07-01T12:00"))
        val listed = repository.zones.flatMap { zone ->
            zone.keywords.map { Triple(fold(it), zone.country.first(), zone) }
        }
        val clashes = listed.groupBy { it.first to it.second }.filterValues { same ->
            same.map { (_, _, zone) -> moments.map { zone.timeZone.offsetAt(it).totalSeconds } }.distinct().size > 1
        }
        assertEquals(emptyMap(), clashes.mapValues { (_, same) -> same.map { it.third.zoneIdString } })
    }
}
