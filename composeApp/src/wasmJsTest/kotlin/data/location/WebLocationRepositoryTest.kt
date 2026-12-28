package data.location

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import data.location.model.Location
import kotlinx.browser.localStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebLocationRepositoryTest {

    private val simba = Location(id = "1", name = "Simba", regionName = "Tokyo", zoneId = "Asia/Tokyo")
    private val nala = Location(id = "2", name = "Nala", regionName = "New York", zoneId = "America/New_York")

    @BeforeTest
    fun setup() = localStorage.clear()

    @AfterTest
    fun tearDown() = localStorage.clear()

    @Test
    fun `Given nothing saved When reading Then there are no locations`() = withRepository {
        assertEquals(emptyList(), it.getLocations().first())
        assertNull(it.getLocation(simba).first())
    }

    @Test
    fun `Given two locations When added Then they keep their order`() = withRepository {
        it.addLocation(simba)
        it.addLocation(nala)

        assertEquals(listOf(simba, nala), it.getLocations().first())
        assertEquals(nala, it.getLocation(nala).first())
    }

    @Test
    fun `Given a saved id When added again Then it is replaced instead of duplicated`() = withRepository {
        it.addLocation(simba)
        it.addLocation(simba.copy(name = "Mufasa"))

        assertEquals(listOf(simba.copy(name = "Mufasa")), it.getLocations().first())
    }

    @Test
    fun `Given two locations When one is updated Then only that one changes`() = withRepository {
        it.addLocation(simba)
        it.addLocation(nala)
        val renamed = simba.copy(name = "Mufasa", zoneId = "Asia/Seoul")
        it.updateLocation(renamed)

        assertEquals(listOf(renamed, nala), it.getLocations().first())
    }

    @Test
    fun `Given an unknown id When updated Then it is not added`() = withRepository {
        it.addLocation(simba)
        it.updateLocation(nala)

        assertEquals(listOf(simba), it.getLocations().first())
    }

    @Test
    fun `Given two locations When one is deleted Then the other stays`() = withRepository {
        it.addLocation(simba)
        it.addLocation(nala)
        it.deleteLocation(simba.id)

        assertEquals(listOf(nala), it.getLocations().first())
    }

    @Test
    fun `Given two locations When all are deleted Then none are left`() = withRepository {
        it.addLocation(simba)
        it.addLocation(nala)
        it.deleteLocations()

        assertEquals(emptyList(), it.getLocations().first())
    }

    @Test
    fun `Given saved locations When the page is reopened Then they are still there`() = runTest {
        val special = simba.copy(name = "Zoë \"木\" 🦁")
        withDataStore { WebLocationRepository(it).addLocation(special) }

        withDataStore { assertEquals(listOf(special), WebLocationRepository(it).getLocations().first()) }
    }

    /** Fails if the stored field names change, which would lose what people have already saved. */
    @Test
    fun `Given locations in the stored format When reading Then they load`() = runTest {
        withDataStore { dataStore ->
            dataStore.edit {
                it[stringPreferencesKey("locations")] =
                    """[{"id":"1","label":"Simba","regionName":"Tokyo","zoneId":"Asia/Tokyo","addedLater":true}]"""
            }

            assertEquals(listOf(simba), WebLocationRepository(dataStore).getLocations().first())
        }
    }

    private fun withRepository(block: suspend (LocationRepository) -> Unit) = runTest {
        withDataStore { block(WebLocationRepository(it)) }
    }

    /** Closes the store afterwards, as leaving the page would. */
    private suspend fun withDataStore(block: suspend (DataStore<Preferences>) -> Unit) {
        val job = Job()
        val dataStore = PreferenceDataStoreFactory.create(
            storage = WebLocalStorage(PreferencesSerializer, "test.preferences_pb"),
            scope = CoroutineScope(Dispatchers.Default + job),
        )
        try {
            block(dataStore)
        } finally {
            job.cancelAndJoin()
        }
    }
}
