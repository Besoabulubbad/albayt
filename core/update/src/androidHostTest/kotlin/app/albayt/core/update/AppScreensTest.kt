package app.albayt.core.update

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.common.AppClock
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * What the update learns from the app's own screens (design v10 U6): whether the app is in front, and whether it was
 * «ثبّت» on the notification that opened it. The last tests go the whole way, from the notification's button to
 * what the app's screens are told, over the real cycle and the real files.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppScreensTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val release = testRelease()
    private val notifications = UpdateNotifications(context)
    private var asked = 0
    private val screens = AppScreens(notifications) { asked++ }

    @Before
    fun anAppToOpen() = context.launchesScreen()

    @After
    fun forget() {
        context.unregisterActivityLifecycleCallbacks(screens)
        UpdateParts.current = null
    }

    /** The intent «ثبّت» on the notification sends, as Android would deliver it. */
    private fun installPress(): Intent {
        notifications.show(UpdateState.Ready(release, required = false))
        val button = shown.allNotifications.single().actions.single()
        return Intent(shadowOf(button.actionIntent).savedIntent)
    }

    /** The intent a plain tap on the notification sends. */
    private fun plainTap(): Intent {
        notifications.show(UpdateState.Ready(release, required = false))
        return Intent(shadowOf(shown.allNotifications.single().contentIntent).savedIntent)
    }

    @Test
    fun the_app_is_in_front_from_its_first_screen_until_its_last_is_left() {
        context.registerActivityLifecycleCallbacks(screens)
        assertFalse(notifications.inFront.value)
        notifications.show(UpdateState.Available(release, required = false))

        val first = Robolectric.buildActivity(Screen::class.java).setup()
        assertTrue(notifications.inFront.value)
        assertTrue(shown.allNotifications.isEmpty(), "the notification goes once the app is on screen")

        val second = Robolectric.buildActivity(Screen::class.java).setup()
        first.pause().stop()
        assertTrue(notifications.inFront.value, "another of its screens is still there")
        second.pause().stop()
        assertFalse(notifications.inFront.value)
    }

    @Test
    fun install_pressed_on_the_notification_is_passed_on_when_it_opens_the_app() {
        context.registerActivityLifecycleCallbacks(screens)
        Robolectric.buildActivity(Screen::class.java, installPress()).setup()
        assertEquals(1, asked)
        assertTrue(shown.allNotifications.isEmpty(), "and the notification is gone: the app is on screen")
    }

    @Test
    fun install_pressed_while_a_screen_is_already_open_reaches_that_screen() {
        context.registerActivityLifecycleCallbacks(screens)
        val press = installPress()
        val open = Robolectric.buildActivity(Screen::class.java).setup()
        assertEquals(0, asked)
        // The screen that is open is handed the intent; no new screen is made for it.
        open.newIntent(press)
        assertEquals(1, asked)
    }

    @Test
    fun what_becomes_of_the_app_is_read_again_each_time_the_person_comes_to_a_screen() = runAppTest { dispatchers ->
        val updates = started(dispatchers)
        shown.setNotificationsEnabled(false)
        val screen = Robolectric.buildActivity(Screen::class.java).setup()
        assertEquals(AfterInstall.StaysClosed, updates.afterInstall.value)
        // The phone's own question comes up over the screen, which is paused and never stopped; the person allows it.
        screen.pause()
        shown.setNotificationsEnabled(true)
        screen.resume()
        assertEquals(AfterInstall.NoticeOpens, updates.afterInstall.value)
    }

    @Test
    fun a_plain_tap_opens_the_app_and_asks_nothing_of_it() {
        context.registerActivityLifecycleCallbacks(screens)
        val tap = plainTap()
        val open = Robolectric.buildActivity(Screen::class.java, tap).setup()
        open.newIntent(Intent(tap))
        assertEquals(0, asked)
    }

    @Test
    fun a_screen_made_again_does_not_ask_twice() {
        context.registerActivityLifecycleCallbacks(screens)
        val press = installPress()
        // Turning the phone makes the screen again, with what it saved and the intent that first opened it.
        Robolectric.buildActivity(Screen::class.java, press).create(Bundle()).start().resume()
        assertEquals(0, asked)
        // So does opening the app again from the recent apps, long after the press.
        val again = Intent(press).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        Robolectric.buildActivity(Screen::class.java, again).setup()
        assertEquals(0, asked)
    }

    // From the notification's button to the app's screens, over the real cycle.

    private val folder: File = Files.createTempDirectory("update").toFile().goesWithTheTests()
    private val app = ByteArray(40_000) { (it % 97).toByte() }
    private val published = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt.apk",
        size = app.size.toLong(),
        sha256 = MessageDigest.getInstance("SHA-256").digest(app).joinToString("") { "%02x".format(it) },
        notes = "",
        lowestAllowed = 0,
    )

    /** The published file's place. It answers once [held] lets it: a test may keep a download under way. */
    private fun file(dispatchers: TestDispatcherProvider, held: suspend () -> Unit = {}): PhoneAppFile {
        val place = MockEngine {
            held()
            respond(app)
        }
        return PhoneAppFile(HttpClient(place), folder, { true }, dispatchers) { Long.MAX_VALUE }
    }

    /** The app as it starts: the cycle with nothing done yet, and everything the update does outside its screens. */
    private fun TestScope.started(
        dispatchers: TestDispatcherProvider,
        file: PhoneAppFile = file(dispatchers),
    ): SelfUpdates {
        val ports = UpdatePorts(
            feed = { FeedAnswer.NoConnection },
            memory = FileUpdateMemory(folder, dispatchers),
            file = file,
            installer = NoInstaller(),
        )
        val updates = SelfUpdates(AppVersion(1000, "0.1.0"), ports, backgroundScope, Clock, android = 36)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        UpdateSchedule(context, updates, notifications, dispatchers).start()
        return updates
    }

    @Test
    fun install_pressed_long_after_opens_an_app_that_has_just_started_and_its_screens_are_told() =
        runAppTest { dispatchers ->
            // An earlier process found the version, fetched its file and checked it. That process is gone.
            FileUpdateMemory(folder, dispatchers).remember(published)
            file(dispatchers).run {
                fetch(published) {}
                assertTrue(check(published))
            }
            val press = installPress()

            val updates = started(dispatchers)
            assertEquals(UpdateState.UpToDate, updates.state.value, "nothing is in memory")
            Robolectric.buildActivity(Screen::class.java, press).setup()
            updates.installAsked.first { it }
            assertEquals(UpdateState.Ready(published, required = false), updates.state.value)
            assertTrue(shown.allNotifications.isEmpty())

            // The app's screens take it once, and install as their own «ثبّت» does.
            updates.installTaken()
            assertFalse(updates.installAsked.value)
        }

    @Test
    fun install_is_not_passed_on_when_the_checked_file_is_no_longer_here() = runAppTest { dispatchers ->
        // The version is known, but its file is not here: there is nothing to install.
        FileUpdateMemory(folder, dispatchers).remember(published)
        val press = installPress()
        val updates = started(dispatchers)
        Robolectric.buildActivity(Screen::class.java, press).setup()
        updates.state.first { it is UpdateState.Available }
        testScheduler.runCurrent()
        assertFalse(updates.installAsked.value, "the main page's line offers «حدّث» instead")
    }

    @Test
    fun what_the_app_starts_is_what_the_notifications_download_button_finds() = runAppTest { dispatchers ->
        FileUpdateMemory(folder, dispatchers).remember(published)
        val updates = started(dispatchers)
        assertEquals(updates, UpdateParts.current?.updates)

        val service = Robolectric.buildService(UpdateDownloadService::class.java).create().startCommand(0, 1)
        updates.state.first { it is UpdateState.Ready }
        testScheduler.runCurrent()
        assertEquals("تحديث البيت جاهز", shown.allNotifications.single().title())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    // A download the person started, when they leave the app (the answers to round 4, point 8).

    @Test
    fun leaving_the_last_screen_is_told_once_and_a_turn_of_the_phone_is_not() {
        var left = 0
        val watched = AppScreens(notifications, left = { left++ }) {}
        context.registerActivityLifecycleCallbacks(watched)
        try {
            val first = Robolectric.buildActivity(Screen::class.java).setup()
            val second = Robolectric.buildActivity(Screen::class.java).setup()
            first.pause().stop()
            assertEquals(0, left, "another of its screens is still there")
            // Turning the phone stops the one screen left and starts it again at once: nobody left.
            second.recreate()
            assertEquals(0, left)
            assertTrue(notifications.inFront.value)
            second.pause().stop()
            assertEquals(1, left)
            assertFalse(notifications.inFront.value)
        } finally {
            context.unregisterActivityLifecycleCallbacks(watched)
        }
    }

    @Test
    fun a_download_under_way_when_the_person_leaves_is_taken_up_by_the_notification_to_its_end() =
        runAppTest { dispatchers ->
            FileUpdateMemory(folder, dispatchers).remember(published)
            val arrives = CompletableDeferred<Unit>()
            val updates = started(dispatchers, file(dispatchers) { arrives.await() })
            val screen = Robolectric.buildActivity(Screen::class.java).setup()
            updates.check()
            // «حدّث» in the app: the file begins to come, and nothing is shown or started while the person is here.
            updates.download()
            testScheduler.runCurrent()
            assertIs<UpdateState.Downloading>(updates.state.value)
            assertTrue(shown.allNotifications.isEmpty())
            assertNull(shadowOf(context).peekNextStartedService())

            // The person leaves. Android is asked for the service behind the notification's «حدّث», and starts it.
            screen.pause().stop()
            val asked = shadowOf(context).nextStartedService
            assertEquals(UpdateDownloadService::class.java.name, asked?.component?.className)
            val service = Robolectric.buildService(UpdateDownloadService::class.java, asked).create().startCommand(0, 1)
            testScheduler.runCurrent()
            assertEquals("يُنزَّل تحديث البيت", shown.allNotifications.single().title())
            assertTrue(shown.allNotifications.single().ongoing())
            assertIs<UpdateState.Downloading>(updates.state.value, "the same download, from where it was")

            // The file arrives and passes its checks with the app off the screen: the notification says so.
            arrives.complete(Unit)
            updates.state.first { it is UpdateState.Ready }
            testScheduler.runCurrent()
            assertEquals("تحديث البيت جاهز", shown.allNotifications.single().title())
            assertEquals(listOf("ثبّت"), shown.allNotifications.single().buttons())
            assertTrue(shadowOf(service.get()).isStoppedBySelf)

            // It goes when the app is opened, where the main page's line says the same.
            Robolectric.buildActivity(Screen::class.java).setup()
            assertTrue(shown.allNotifications.isEmpty())
        }

    @Test
    fun a_download_left_opened_and_left_again_is_taken_up_again() = runAppTest { dispatchers ->
        FileUpdateMemory(folder, dispatchers).remember(published)
        val arrives = CompletableDeferred<Unit>()
        val updates = started(dispatchers, file(dispatchers) { arrives.await() })
        val screen = Robolectric.buildActivity(Screen::class.java).setup()
        updates.check()
        updates.download()
        testScheduler.runCurrent()

        // Left: taken up.
        screen.pause().stop()
        val first = shadowOf(context).nextStartedService
        val service = Robolectric.buildService(UpdateDownloadService::class.java, first).create().startCommand(0, 1)
        testScheduler.runCurrent()
        assertEquals("يُنزَّل تحديث البيت", shown.allNotifications.single().title())

        // Opened while the file still comes: the notification goes, the service ends, and the download goes on.
        // (Robolectric's restart starts the screen as well; a start after it would count the screen twice.)
        screen.restart().resume()
        assertTrue(notifications.inFront.value)
        testScheduler.runCurrent()
        assertTrue(shown.allNotifications.isEmpty())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertIs<UpdateState.Downloading>(updates.state.value)

        // Left again: asked for again, and it follows the same download to its end.
        screen.pause().stop()
        val second = shadowOf(context).nextStartedService
        assertEquals(UpdateDownloadService::class.java.name, second?.component?.className)
        Robolectric.buildService(UpdateDownloadService::class.java, second).create().startCommand(0, 1)
        testScheduler.runCurrent()
        assertEquals("يُنزَّل تحديث البيت", shown.allNotifications.single().title())
        arrives.complete(Unit)
        updates.state.first { it is UpdateState.Ready }
        testScheduler.runCurrent()
        assertEquals("تحديث البيت جاهز", shown.allNotifications.single().title())
    }

    @Test
    fun leaving_with_a_version_only_on_offer_or_a_file_that_is_ready_starts_nothing() = runAppTest { dispatchers ->
        FileUpdateMemory(folder, dispatchers).remember(published)
        val updates = started(dispatchers)
        val screen = Robolectric.buildActivity(Screen::class.java).setup()
        updates.check()
        assertIs<UpdateState.Available>(updates.state.value)
        screen.pause().stop()
        assertNull(shadowOf(context).peekNextStartedService(), "a version on offer is told of as before")

        // Robolectric's restart starts the screen as well; a start after it would count the screen twice, and the
        // leaving below would then not be seen at all.
        screen.restart().resume()
        assertTrue(notifications.inFront.value)
        updates.download()
        updates.state.first { it is UpdateState.Ready }
        screen.pause().stop()
        assertFalse(notifications.inFront.value, "the leaving was seen")
        assertNull(shadowOf(context).peekNextStartedService(), "a file that is here needs nobody to keep it coming")
    }

    private inner class NoInstaller : Installer {
        override fun allowed() = true
        override fun openPermission() = Unit
        override fun after() = WayBack(context, notifications).after()
        override suspend fun install(release: AppRelease) = InstallEnd.Declined
    }

    private object Clock : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.parse("2026-12-24T06:41:00Z")
    }
}
