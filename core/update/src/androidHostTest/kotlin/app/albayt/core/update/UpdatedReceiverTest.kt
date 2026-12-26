package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.SystemAppClock
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * After the app replaced itself, the new version says that the update is done: on some phones the app stays closed
 * (found on the owner's phone, 23 December 2026).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdatedReceiverTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val notifications = UpdateNotifications(context)
    private val replaced = Intent(Intent.ACTION_MY_PACKAGE_REPLACED)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    @After
    fun forget() {
        UpdateParts.current = null
    }

    private fun anAppThatUpdatesItself() {
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, TestDispatcherProvider())
    }

    @Test
    fun the_new_version_says_that_the_update_is_done() {
        anAppThatUpdatesItself()
        UpdatedReceiver().onReceive(context, replaced)
        val notification = shown.allNotifications.single()
        assertEquals("اكتمل تحديث البيت", notification.title())
        assertEquals("الإصدار ٠٫١٫٠ ، اضغط لتفتح البيت.", notification.text())
    }

    /**
     * As it was on the emulator on 26 December 2026: Android starts the process only to say that the app was
     * replaced, the app puts itself together, and the check twice a day, which had fallen due, runs in the same
     * second. It finds nothing newer, and before the mend it took the notice away with what it found.
     */
    @Test
    fun in_a_process_that_has_just_started_the_notice_outlives_the_check_that_was_due() = runAppTest { dispatchers ->
        val folder = Files.createTempDirectory("update").toFile().goesWithTheTests()
        val running = testRelease(code = 1001)
        // The version before had found this one and fetched its file; the published place now names it.
        FileUpdateMemory(folder, dispatchers).remember(running)
        val ports = UpdatePorts(
            feed = { running },
            memory = FileUpdateMemory(folder, dispatchers),
            file = PhoneAppFile(
                HttpClient(MockEngine { respond("") }),
                folder,
                { true },
                dispatchers,
            ) { Long.MAX_VALUE },
            installer = NoInstaller,
        )
        val updates = SelfUpdates(running.version, ports, backgroundScope, SystemAppClock(), android = 36)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        // What the application does as it starts, which is before Android hands the receiver its message.
        UpdateSchedule(context, updates, notifications, dispatchers).start()

        UpdatedReceiver().onReceive(context, replaced)
        assertEquals("الإصدار ٠٫١٫١ ، اضغط لتفتح البيت.", shown.allNotifications.single().text())

        val check = TestListenableWorkerBuilder<UpdateCheckWorker>(context)
            .setWorkerFactory(UpdateWorkerFactory(updates, notifications))
            .build()
        assertEquals(ListenableWorker.Result.success(), check.doWork())
        assertEquals(UpdateState.UpToDate, updates.state.value)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())

        // The tap that brings the person back opens the app's screen, and the notice goes once it is on screen.
        val tap = shadowOf(shown.allNotifications.single().contentIntent)
        assertTrue(tap.isActivity)
        Robolectric.buildActivity(Screen::class.java, tap.savedIntent).setup()
        assertEquals(0, shown.size())
    }

    // Android takes away every notification of an app as it replaces it, and may get to that after the notice.

    @Test
    fun what_android_takes_away_as_it_replaces_the_app_is_put_back() = runAppTest { dispatchers ->
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals(1, shown.size())
        context.getSystemService(NotificationManager::class.java).cancelAll()
        assertEquals(0, shown.size())

        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(0, shown.size(), "Android is given time to be done with it")
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
        assertEquals("الإصدار ٠٫١٫٠ ، اضغط لتفتح البيت.", shown.allNotifications.single().text())
    }

    @Test
    fun it_is_not_put_back_once_the_person_has_opened_the_app() = runAppTest { dispatchers ->
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        UpdatedReceiver().onReceive(context, replaced)
        // They tapped it, or opened the app from its icon, and left again.
        notifications.appInFront()
        notifications.appLeft()
        testScheduler.advanceTimeBy(4.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun it_is_not_put_over_a_newer_version_found_meanwhile() = runAppTest { dispatchers ->
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        UpdatedReceiver().onReceive(context, replaced)
        notifications.show(UpdateState.Available(testRelease(code = 1002), required = false))
        testScheduler.advanceTimeBy(4.seconds)
        assertEquals("تحديث متوفر للبيت", shown.allNotifications.single().title())
    }

    private object NoInstaller : Installer {
        override fun allowed() = true
        override fun openPermission() = Unit
        override suspend fun install(release: AppRelease) = InstallEnd.Declined
    }

    @Test
    fun it_takes_the_place_of_the_notification_that_said_the_file_was_ready() {
        anAppThatUpdatesItself()
        notifications.show(UpdateState.Ready(testRelease(), required = false))
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
    }

    @Test
    fun a_build_that_asks_nowhere_for_updates_says_nothing_when_it_is_installed_over() {
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals(0, shown.size())
    }

    @Test
    fun another_message_is_not_taken_for_it() {
        anAppThatUpdatesItself()
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(0, shown.size())
    }

    @Test
    fun nothing_is_said_while_the_app_is_on_screen() {
        anAppThatUpdatesItself()
        notifications.appInFront()
        UpdatedReceiver().onReceive(context, replaced)
        assertEquals(0, shown.size())
    }
}
