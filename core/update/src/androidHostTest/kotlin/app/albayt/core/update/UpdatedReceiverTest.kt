package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.SystemAppClock
import app.albayt.core.platform.AfterInstall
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * After the app replaced itself (docs/specs/screens/shell.md, "After the install"): on some phones it is open again
 * by itself, and where it stays closed the new version says that the update is done (found on the owner's phones, 23
 * and 27 December 2026).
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

    private fun installedByItself() = context.installedByItself()

    private fun channels() = shown.allNotifications.map { it.channelId }

    // After an update the person asked for with «ثبّت», on each Android the app runs on.

    @Test
    fun where_the_app_stays_closed_the_notice_comes_up_over_the_screen_at_once() {
        installedByItself()
        anAppThatUpdatesItself()
        listOf(29, 33, 36).forEach { android ->
            anAppThatUpdatesItself()
            notifications.appInFront()
            notifications.appLeft()
            UpdatedReceiver(android).onReceive(context, replaced)
            assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title(), "Android $android")
            assertEquals(listOf("updates-done"), channels(), "Android $android")
            assertNull(shadowOf(context).nextStartedActivity, "no screen is opened: Android would stop it")
        }
    }

    @Test
    fun where_android_opens_the_app_again_nothing_is_said_while_it_comes() = runAppTest { dispatchers ->
        installedByItself()
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        context.hasScreens(1)
        UpdatedReceiver(android = 37).onReceive(context, replaced)
        testScheduler.runCurrent()
        assertEquals(0, shown.size(), "no notice flashes over the app as it comes")
        assertNull(shadowOf(context).nextStartedActivity, "Android opens it, not the app")
        testScheduler.advanceTimeBy(2.seconds)
        notifications.appInFront()
        // The person reads on, and leaves long after.
        testScheduler.advanceTimeBy(20.seconds)
        notifications.appLeft()
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(0, shown.size())
    }

    @Test
    fun where_android_did_not_open_it_after_all_the_notice_is_the_way_back() = runAppTest { dispatchers ->
        installedByItself()
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        // They had gone back to the home screen while it installed: Android 17 leaves the app closed then, and has
        // no screen of it. They are told within a second or so, and not after every screen would have come.
        UpdatedReceiver(android = 37).onReceive(context, replaced)
        testScheduler.advanceTimeBy(1.1.seconds)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
        assertEquals(listOf("updates-done"), channels())
    }

    @Test
    fun a_screen_that_was_on_its_way_and_never_came_is_waited_for_and_then_said() = runAppTest { dispatchers ->
        installedByItself()
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        context.hasScreens(1)
        UpdatedReceiver(android = 37).onReceive(context, replaced)
        testScheduler.advanceTimeBy(4.seconds)
        assertEquals(0, shown.size(), "a slow phone is still drawing it")
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(listOf("updates-done"), channels())
    }

    @Test
    fun up_to_android_9_the_new_version_opens_itself() = runAppTest { dispatchers ->
        installedByItself()
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        listOf(26, 28).forEach { android ->
            UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
            UpdatedReceiver(android).onReceive(context, replaced)
            testScheduler.runCurrent()
            val opened = assertNotNull(shadowOf(context).nextStartedActivity, "Android $android")
            assertEquals(ComponentName(context, Screen::class.java), opened.component)
            assertTrue(opened.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
            assertEquals(0, shown.size())
        }
        // A phone that stops it all the same: the notice is the way back.
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(listOf("updates-done"), channels())
    }

    // After an update that came any other way: a developer's install over the app, or another installer's.

    @Test
    fun an_update_the_person_did_not_ask_for_is_said_in_the_shade_alone_on_every_android() {
        anAppThatUpdatesItself()
        listOf(null, "com.android.shell", "org.example.store").forEach { installer ->
            shadowOf(context.packageManager).setInstallSourceInfo(context.packageName, installer, installer)
            listOf(28, 33, 36, 37).forEach { android ->
                anAppThatUpdatesItself()
                notifications.appInFront()
                notifications.appLeft()
                UpdatedReceiver(android).onReceive(context, replaced)
                assertEquals(listOf("updates"), channels(), "by $installer on Android $android")
                assertNull(shadowOf(context).nextStartedActivity, "and nothing opens in front of them")
            }
        }
    }

    @Test
    fun the_notice_that_came_up_is_put_back_as_it_was_when_android_takes_it() = runAppTest { dispatchers ->
        installedByItself()
        UpdateParts.current = UpdateParts(HandUpdater(), notifications, dispatchers)
        UpdatedReceiver(android = 36).onReceive(context, replaced)
        context.getSystemService(NotificationManager::class.java).cancelAll()
        testScheduler.advanceTimeBy(4.seconds)
        assertEquals(listOf("updates-done"), channels())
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
            feed = { FeedAnswer.Named(running) },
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
            .setWorkerFactory(UpdateWorkerFactory(updates, notifications, updates::check))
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
        override fun after() = AfterInstall.NoticeOpens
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
