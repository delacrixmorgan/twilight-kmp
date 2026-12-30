import data.daylight.AwakeHours
import data.daylight.WhoCounts
import data.location.LocationRepository
import data.location.model.Location
import data.preferences.PreferencesRepository
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import di.repositoryModule
import kotlinx.browser.localStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Opens what 2026.03 (17) really left in a browser. */
class SavedByOldVersionTest : KoinTest {

    private val preferences: PreferencesRepository by inject()
    private val locations: LocationRepository by inject()

    @BeforeTest
    fun setup() {
        localStorage.clear()
        savedByOldVersion.forEach { (key, value) -> localStorage.setItem(key, value) }
        startKoin { modules(platformModule(), repositoryModule()) }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        localStorage.clear()
    }

    @Test
    fun `Given people saved by the old version When opened Then all are kept with the usual hours`() = runTest {
        val people = locations.getLocations().first()

        assertEquals(
            listOf(
                Triple("Mum", "Penang", "Asia/Kuala_Lumpur"),
                Triple("Priya", "Kolkata", "Asia/Kolkata"),
                Triple("Sione", "Apia", "Pacific/Apia"),
                Triple("Maximiliana Wolfeschlegelsteinhausen-Featherstonehaugh", "New York", "America/New_York"),
                Triple("Lars", "London", "Europe/London"),
                Triple("Theo", "London", "Europe/London"),
            ),
            people.map { Triple(it.name, it.regionName, it.zoneId) },
        )
        assertEquals(setOf(AwakeHours(420, 1380)), people.map { it.awakeHours }.toSet())
        assertEquals("9c0f1a94-445d-429a-bf58-d3dbad9826d1", people.first().id)
    }

    @Test
    fun `Given people saved by the old version When one is changed Then the rest stay as they were`() = runTest {
        val before = locations.getLocations().first()
        val changed = before[1].copy(name = "", awakeHours = AwakeHours(600, 120))
        locations.updateLocation(changed)

        val expected: List<Location> = before.map { if (it.id == changed.id) changed else it }
        assertEquals(expected, locations.getLocations().first())
    }

    @Test
    fun `Given settings saved by the old version When opened Then every choice stays`() = runTest {
        assertEquals(ThemePreference.Dark, preferences.getTheme().first())
        assertEquals(DateFormatPreference.Twelve, preferences.getDateFormat().first())
        assertEquals(LocationFormatPreference.PersonWithGMT, preferences.getLocationFormat().first())
    }

    /** The browser has its own storage format, so the new kinds of value need trying there too. */
    @Test
    fun `Given the new settings When saved Then the browser keeps them`() = runTest {
        preferences.saveAwakeHours(AwakeHours(600, 120))
        preferences.saveWhoCounts(WhoCounts.Only(setOf("1", "2")))
        preferences.saveHintUsed()
        stopKoin()
        startKoin { modules(platformModule(), repositoryModule()) }

        val reopened: PreferencesRepository by inject()
        assertEquals(AwakeHours(600, 120), reopened.getAwakeHours().first())
        assertEquals(WhoCounts.Only(setOf("1", "2")), reopened.getWhoCounts().first())
        assertEquals(true, reopened.isHintUsed().first())
        assertEquals(ThemePreference.Dark, reopened.getTheme().first())
    }
}

/** A copy of captures/upgrade-test/web-local-storage.json, made in phase 0 with sample people. */
private val savedByOldVersion = mapOf(
    "datastore_LOCAL_twilight.locations_data_store.preferences_pb_version" to
        "6",
    "twilight.locations_data_store.preferences_pb" to
        "eyJzL2xvY2F0aW9ucyI6Ilt7XCJpZFwiOlwiOWMwZjFhOTQtNDQ1ZC00MjlhLWJmNTgtZDNkYmFkOTgyNmQxXCIsXCJsYWJlbFwiOlwiTXVtXCIsXCJyZWdpb25OYW1lXCI6XCJQZW5hbmdcIixcInpvbmVJZFwiOlwiQXNpYS9LdWFsYV9MdW1wdXJcIn0se1wiaWRcIjpcIjc0YjI1MWE4LTdhZGUtNDZiZS04MDI2LTgxMmQzYWQ2MWQwMFwiLFwibGFiZWxcIjpcIlByaXlhXCIsXCJyZWdpb25OYW1lXCI6XCJLb2xrYXRhXCIsXCJ6b25lSWRcIjpcIkFzaWEvS29sa2F0YVwifSx7XCJpZFwiOlwiMTIyNTU0ZTEtNjRiMi00NWRiLWFmY2EtZGQzYmEwZjliOTk4XCIsXCJsYWJlbFwiOlwiU2lvbmVcIixcInJlZ2lvbk5hbWVcIjpcIkFwaWFcIixcInpvbmVJZFwiOlwiUGFjaWZpYy9BcGlhXCJ9LHtcImlkXCI6XCJmZmU1MDc0MS01NmViLTQ1MTktYWU3Ni03YTIzYWY3ZDRmNzZcIixcImxhYmVsXCI6XCJNYXhpbWlsaWFuYSBXb2xmZXNjaGxlZ2Vsc3RlaW5oYXVzZW4tRmVhdGhlcnN0b25laGF1Z2hcIixcInJlZ2lvbk5hbWVcIjpcIk5ldyBZb3JrXCIsXCJ6b25lSWRcIjpcIkFtZXJpY2EvTmV3X1lvcmtcIn0se1wiaWRcIjpcImYyMGVkNGM0LTM2YjctNDYxYi1hMzlmLTU4NDc5YWM5ODU3MlwiLFwibGFiZWxcIjpcIkxhcnNcIixcInJlZ2lvbk5hbWVcIjpcIkxvbmRvblwiLFwiem9uZUlkXCI6XCJFdXJvcGUvTG9uZG9uXCJ9LHtcImlkXCI6XCIyMzc2Yjk2ZS01OWFlLTQ4NjgtYTlhMS0wMzczZTRkY2Y0ZmRcIixcImxhYmVsXCI6XCJUaGVvXCIsXCJyZWdpb25OYW1lXCI6XCJMb25kb25cIixcInpvbmVJZFwiOlwiRXVyb3BlL0xvbmRvblwifV0ifQ==",
    "twilight.preferences_data_store.preferences_pb" to
        "eyJzL0NDWVFyZ3Rnc05SRkVEdXlUcFdhIjoiRGFyayIsInMvZnFIQ2FuZXBpWFFwRldEaFlNQmsiOiJUd2VsdmUiLCJzL2dVZFR0dVVzdUJ0YXhqanhDc2RFIjoiUGVyc29uV2l0aEdNVCJ9",
    "datastore_LOCAL_twilight.preferences_data_store.preferences_pb_version" to
        "3",
)
