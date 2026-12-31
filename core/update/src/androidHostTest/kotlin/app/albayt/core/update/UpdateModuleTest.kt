package app.albayt.core.update

import android.app.Application
import android.content.Context
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.SystemAppClock
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.EarlyVersions
import app.albayt.core.platform.NoAppUpdates
import app.albayt.core.platform.UpdateNotices
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * The update's parts as the app that is handed out puts them together when it starts (ADR 0010). A press on the
 * notification may be the first thing a new process meets, so what the app starts has to be all the press needs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateModuleTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    /** What the app's own modules give every build: among them, the updater of a build that does not update itself. */
    private val shared = module {
        single<Context> { context }
        single<DispatcherProvider> { TestDispatcherProvider() }
        single<AppClock> { SystemAppClock() }
        single { EarlyVersions { false } }
        single { UpdateNotices { flowOf(true) } }
        single<AppUpdates> { NoAppUpdates(AppVersion(1, "0.0.1")) }
    }

    @After
    fun forget() {
        UpdateParts.current = null
    }

    @Test
    fun the_screens_the_background_check_and_the_notifications_buttons_share_one_updater() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        // The build's own module comes last, as the app loads it.
        val app = koinApplication { modules(shared, updateModule("https://example.org/latest.json")) }
        try {
            val koin = app.koin
            val updates = koin.get<AppUpdates>()
            assertIs<SelfUpdates>(updates, "it takes the place of the build that does not update itself")
            assertSame(updates, koin.get<SelfUpdates>())
            assertEquals(1, koin.getAll<WorkerFactory>().size, "the background check is built with it")

            // What the app does as it starts, before Android creates anything else.
            koin.get<UpdateSchedule>().start()
            assertSame(updates, UpdateParts.current?.updates, "«حدّث» on the notification finds the same one")
            assertSame(koin.get<UpdateNotifications>(), UpdateParts.current?.notifications)
        } finally {
            app.close()
        }
    }

    @Test
    fun the_word_that_a_version_is_published_asks_for_it_at_once_and_nothing_else_does() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val app = koinApplication { modules(shared, updateModule("https://example.org/latest.json")) }
        try {
            val schedule = app.koin.get<UpdateSchedule>()
            val running = app.koin.get<AppUpdates>().running.code
            fun asked() = WorkManager.getInstance(context).getWorkInfosForUniqueWork("update-check-told").get().size

            schedule.told(mapOf("kind" to "news", "code" to "${running + 1}"), everyone = true)
            schedule.told(mapOf("kind" to "update", "code" to "seven"), everyone = true)
            schedule.told(mapOf("kind" to "update"), everyone = true)
            schedule.told(mapOf("kind" to "update", "code" to "$running"), everyone = true)
            assertEquals(0, asked(), "not the word of a version, or of one the app already is")

            schedule.told(mapOf("kind" to "update", "code" to "${running + 1}"), everyone = true)
            assertEquals(1, asked())
            // Told again of the same version: still one check, not two.
            schedule.told(mapOf("kind" to "update", "code" to "${running + 1}"), everyone = true)
            assertEquals(1, asked())
        } finally {
            app.close()
        }
    }
}
