package app.albayt.core.data

import android.content.Context
import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.KeptApart
import app.albayt.core.common.SystemAppClock
import app.albayt.core.database.databaseModule
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A person who turned usage counts off stays off when their database is lost (tracking plan, rule 1). Android
 * deletes a database it finds damaged and the app then opens a new, empty one; before the switch was also kept apart
 * from the database, that person was counted again from the next start, without a word.
 *
 * Here the database is the phone's real file, opened as the app's own modules open it, and deleted between two
 * starts. What outlives it is the place apart, which on a phone is the preferences file `usage`.
 */
class UsageSwitchKeptTest : PlatformTest() {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    /** The phone's place apart from the database: it is there at every start. */
    private val apart = FakeKeptApart()

    /** One start of the app over what the phone holds now. */
    private fun started(): KoinApplication = koinApplication {
        modules(
            module {
                single<Context> { context }
                single<AppClock> { SystemAppClock() }
                single<DispatcherProvider> { SameThread }
                single<KeptApart> { apart }
            },
            databaseModule,
            dataModule,
        )
    }

    @Test
    fun counting_stays_off_after_the_database_is_deleted() = runAppTest {
        val first = started()
        first.koin.get<UsageStore>().setTurnedOff(true)
        assertTrue(first.koin.get<UsageStore>().turnedOff())
        first.close()

        // What Android does with a database it finds damaged: the file goes, and the next start makes a new one.
        assertTrue(context.deleteDatabase(USER_DATABASE))

        val next = started()
        assertNull(next.koin.get<PreferencesRepository>().get("usage.off"), "the new database knows nothing of it")
        val switch = next.koin.get<UsageStore>().read()
        assertTrue(switch.off, "and the person is still not counted")
        next.close()
    }

    @Test
    fun counting_that_was_never_turned_off_is_on_after_the_database_is_deleted_too() = runAppTest {
        val first = started()
        assertFalse(first.koin.get<UsageStore>().turnedOff())
        first.close()
        context.deleteDatabase(USER_DATABASE)

        val next = started()
        val switch = next.koin.get<UsageStore>().read()
        assertFalse(switch.off)
        assertTrue(switch.apart, "read as on from the place apart, not from the database that was lost")
        next.close()
    }

    private object SameThread : DispatcherProvider {
        override val main: CoroutineDispatcher get() = Dispatchers.Unconfined
        override val io: CoroutineDispatcher get() = Dispatchers.Unconfined
        override val default: CoroutineDispatcher get() = Dispatchers.Unconfined
    }

    private companion object {
        /** The name the app gives the person's database (`:core:database`). */
        const val USER_DATABASE = "user.db"
    }
}
