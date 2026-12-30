import data.preferences.PreferencesRepository
import data.preferences.model.ThemePreference
import data.utils.LocalDataStore
import di.repositoryModule
import kotlinx.browser.localStorage
import kotlinx.browser.sessionStorage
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlatformModuleTest : KoinTest {

    private val preferences: PreferencesRepository by inject()

    @BeforeTest
    fun setup() {
        clearStorage()
        startKoin { modules(platformModule(), repositoryModule()) }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        clearStorage()
    }

    @Test
    fun `Given a saved theme When stored Then it outlives the tab`() = runTest {
        preferences.saveTheme(ThemePreference.Dark)

        assertEquals(ThemePreference.Dark, preferences.getTheme().first())
        assertNotNull(localStorage.getItem(LocalDataStore.Preferences.path()))
        assertNull(sessionStorage.getItem(LocalDataStore.Preferences.path()))
    }

    private fun clearStorage() {
        localStorage.clear()
        sessionStorage.clear()
    }
}
