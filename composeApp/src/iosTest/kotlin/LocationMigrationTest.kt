import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.driver.native.inMemoryDriver
import com.delacrixmorgan.twilight.TwilightDatabase
import data.daylight.AwakeHours
import data.location.LocationRepositoryImpl
import data.location.model.Location
import di.TwilightDatabaseWrapper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Runs the real migration and queries. They're the same on Android, whose unit tests have no SQLite. */
class LocationMigrationTest {

    /** The table as 2026.03 (17) created it. */
    private object ReleasedSchema : SqlSchema<QueryResult.Value<Unit>> {
        override val version = 1L

        override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
            driver.execute(
                null,
                "CREATE TABLE LocationEntity (id TEXT NOT NULL, label TEXT NOT NULL, regionName TEXT NOT NULL, " +
                    "zoneIdString TEXT NOT NULL, PRIMARY KEY(id))",
                0,
            )
            driver.execute(null, "INSERT INTO LocationEntity VALUES ('1', 'Mum', 'Penang', 'Asia/Kuala_Lumpur')", 0)
            driver.execute(null, "INSERT INTO LocationEntity VALUES ('2', 'Sione', 'Apia', 'Pacific/Apia')", 0)
            return QueryResult.Unit
        }

        override fun migrate(driver: SqlDriver, oldVersion: Long, newVersion: Long, vararg callbacks: AfterVersion) =
            QueryResult.Unit
    }

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun `Given people saved by the old version When updated Then they are kept and hours can be changed`() = runTest {
        val driver = inMemoryDriver(ReleasedSchema)
        TwilightDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = TwilightDatabase.Schema.version)
        startKoin { modules(module { single { TwilightDatabaseWrapper(TwilightDatabase(driver)) } }) }
        val repository = LocationRepositoryImpl()

        val mum = Location("1", "Mum", "Penang", "Asia/Kuala_Lumpur", AwakeHours(420, 1380))
        val sione = Location("2", "Sione", "Apia", "Pacific/Apia", AwakeHours(420, 1380))
        assertEquals(listOf(mum, sione), repository.getLocations().first())

        val nightOwl = sione.copy(name = "", awakeHours = AwakeHours(600, 120))
        val aya = Location("3", "Aya", "Tokyo", "Asia/Tokyo", AwakeHours(390, 1290))
        repository.updateLocation(nightOwl)
        repository.addLocation(aya)
        assertEquals(listOf(mum, nightOwl, aya), repository.getLocations().first())
        assertEquals(nightOwl, repository.getLocation(sione).first())
        assertEquals("Apia", nightOwl.nameOrCity)
        driver.close()
    }
}
