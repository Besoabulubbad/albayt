package app.albayt.core.update

import android.app.Application
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.os.Looper
import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * «حدّث» and «أعد المحاولة» on the notification (design v10 U6): the download runs in a foreground service, the one
 * notification follows it, and how it ended stays after the service is gone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateDownloadServiceTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val release = testRelease()
    private val notifications = UpdateNotifications(context)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    @After
    fun forget() {
        UpdateParts.current = null
    }

    /** The person presses «حدّث» or «أعد المحاولة»: Android creates the service and starts it. */
    private fun press(): ServiceController<UpdateDownloadService> =
        Robolectric.buildService(UpdateDownloadService::class.java).create().startCommand(0, 1)

    private fun TestScope.pressed(updater: HandUpdater, dispatchers: TestDispatcherProvider) = run {
        UpdateParts.current = UpdateParts(updater, notifications, dispatchers)
        press().also { testScheduler.runCurrent() }
    }

    private fun only() = shown.allNotifications.single()

    @Test
    fun the_press_starts_the_download_in_the_foreground_and_the_notification_follows_it_to_ready() =
        runAppTest { dispatchers ->
            val updater = HandUpdater(UpdateState.Available(release, required = false))
            UpdateParts.current = UpdateParts(updater, notifications, dispatchers)
            val service = press()
            val android = shadowOf(service.get())

            // At once, before anything else has run: Android gives a started service only seconds to say so.
            assertEquals(UpdateNotifications.ID, android.lastForegroundNotificationId)
            assertEquals("يُنزَّل تحديث البيت", android.lastForegroundNotification.title())
            assertTrue(android.lastForegroundNotification.ongoing())
            assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, service.get().foregroundServiceType)
            assertEquals(0, updater.downloads)

            testScheduler.runCurrent()
            assertEquals(1, updater.downloads, "the same download the app's own «حدّث» starts")
            assertEquals(0, updater.checks, "a version the app already knows is fetched without asking again")
            assertEquals("٠٪", only().text())

            // Progress is shown as it moves, in the same notification, at most once a second.
            updater.fetched(0.2f)
            updater.fetched(0.4f)
            testScheduler.runCurrent()
            assertEquals("٠٪", only().text(), "not more often than Android shows")
            testScheduler.advanceTimeBy(1.seconds)
            testScheduler.runCurrent()
            assertEquals("٤٠٪", only().text())
            assertEquals("يُنزَّل تحديث البيت", only().title())
            assertTrue(only().ongoing())
            assertFalse(android.isStoppedBySelf)

            // The file is here and passed its checks: the same notification says so, and outlives the service.
            updater.state.value = UpdateState.Ready(release, required = false)
            testScheduler.runCurrent()
            assertEquals("تحديث البيت جاهز", only().title())
            assertEquals(listOf("ثبّت"), only().buttons())
            assertFalse(only().ongoing())
            assertTrue(android.isForegroundStopped)
            assertFalse(android.notificationShouldRemoved, "what it says stays in the shade")
            assertTrue(android.isStoppedBySelf)
            service.destroy()
            assertEquals("تحديث البيت جاهز", only().title())
        }

    /**
     * On a phone, Android destroys the service as soon as it has asked to stop, while the work behind it is still
     * winding up. Found on the emulator (24 December 2026): the notification that said the file was ready went with
     * the service. This runs on the real main thread, one step at a time, to keep that order.
     */
    @Test
    fun how_it_ended_stays_when_android_destroys_the_service_the_moment_it_stops() {
        val main = shadowOf(Looper.getMainLooper())
        val onTheMainThread = object : DispatcherProvider {
            override val main: CoroutineDispatcher = Dispatchers.Main
            override val io: CoroutineDispatcher = Dispatchers.Main
            override val default: CoroutineDispatcher = Dispatchers.Main
        }
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        UpdateParts.current = UpdateParts(updater, notifications, onTheMainThread)
        val service = press()
        main.idle()
        assertEquals("يُنزَّل تحديث البيت", only().title())

        updater.state.value = UpdateState.Ready(release, required = false)
        var steps = 0
        while (!shadowOf(service.get()).isStoppedBySelf && steps++ < STEPS_AT_MOST) main.runOneTask()
        assertTrue(shadowOf(service.get()).isStoppedBySelf, "the service asked to stop")
        service.destroy()
        main.idle()
        assertEquals("تحديث البيت جاهز", only().title(), "what it said stays after the service is gone")
        assertEquals(listOf("ثبّت"), only().buttons())
    }

    @Test
    fun a_download_that_fails_says_why_and_trying_again_from_the_notification_goes_on() = runAppTest { dispatchers ->
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        val first = pressed(updater, dispatchers)
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.NoConnection)
        testScheduler.runCurrent()
        assertEquals("تعذّر تحديث البيت", only().title())
        assertEquals("لا اتصال الآن.", only().text())
        assertEquals(listOf("أعد المحاولة"), only().buttons())
        assertTrue(shadowOf(first.get()).isStoppedBySelf)
        first.destroy()

        // «أعد المحاولة» is the same press again.
        val second = pressed(updater, dispatchers)
        assertEquals(2, updater.downloads)
        assertEquals("يُنزَّل تحديث البيت", only().title())
        updater.fetched(0.7f)
        updater.state.value = UpdateState.Ready(release, required = false)
        testScheduler.runCurrent()
        assertEquals("تحديث البيت جاهز", only().title())
        assertEquals(1, shown.size(), "still the one notification")
        assertTrue(shadowOf(second.get()).isStoppedBySelf)
    }

    @Test
    fun each_reason_a_download_stops_for_is_said() = runAppTest { dispatchers ->
        val reasons = mapOf(
            UpdateFailure.NoSpace to "لا مساحة كافية على هاتفك.",
            UpdateFailure.BadFile to "الملف لم يجتز الفحص ، سننزّله من جديد.",
        )
        reasons.forEach { (failure, words) ->
            val updater = HandUpdater(UpdateState.Available(release, required = false))
            val service = pressed(updater, dispatchers)
            updater.state.value = UpdateState.Failed(release, required = false, failure)
            testScheduler.runCurrent()
            assertEquals(words, only().text())
            service.destroy()
        }
    }

    @Test
    fun in_a_process_that_has_just_started_the_press_first_brings_back_what_was_found() = runAppTest { dispatchers ->
        // Nothing is known in memory: the notification is from a process that is gone.
        val updater = HandUpdater(UpdateState.UpToDate)
        updater.remembered = UpdateState.Available(release, required = false)
        val service = pressed(updater, dispatchers)
        assertEquals(1, updater.checks)
        assertEquals(1, updater.downloads)
        assertEquals("٠٪", only().text())
        updater.state.value = UpdateState.Ready(release, required = false)
        testScheduler.runCurrent()
        assertEquals("تحديث البيت جاهز", only().title())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun a_file_that_was_already_fetched_is_ready_at_once() = runAppTest { dispatchers ->
        val updater = HandUpdater(UpdateState.UpToDate)
        updater.remembered = UpdateState.Ready(release, required = false)
        val service = pressed(updater, dispatchers)
        assertEquals(0, updater.downloads)
        assertEquals("تحديث البيت جاهز", only().title())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun when_nothing_is_on_offer_any_more_the_notification_goes() = runAppTest { dispatchers ->
        notifications.show(UpdateState.Available(release, required = false))
        // The version was installed another way, or taken back: a check finds nothing.
        val service = pressed(HandUpdater(UpdateState.UpToDate), dispatchers)
        assertTrue(shown.allNotifications.isEmpty())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun a_newer_version_found_meanwhile_takes_the_place_of_the_progress() = runAppTest { dispatchers ->
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        val service = pressed(updater, dispatchers)
        val newer = testRelease(code = 1002)
        updater.state.value = UpdateState.Available(newer, required = false)
        testScheduler.runCurrent()
        assertEquals("تحديث متوفر للبيت", only().title())
        assertEquals("الإصدار ٠٫١٫٢ ، ٨٫٤ م.ب", only().text())
        assertEquals(listOf("حدّث"), only().buttons())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun when_the_app_comes_to_the_front_the_notification_goes_and_the_download_goes_on() = runAppTest { dispatchers ->
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        val service = pressed(updater, dispatchers)
        updater.fetched(0.3f)
        testScheduler.advanceTimeBy(1.seconds)
        testScheduler.runCurrent()
        assertEquals("٣٠٪", only().text())

        notifications.appInFront()
        testScheduler.runCurrent()
        assertTrue(shown.allNotifications.isEmpty(), "the line on the main page carries the update there")
        assertTrue(shadowOf(service.get()).isForegroundStopped)
        assertTrue(shadowOf(service.get()).notificationShouldRemoved)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        service.destroy()

        // The download itself is the cycle's, and was not stopped; nothing more is posted while the app is in front.
        assertEquals(UpdateState.Downloading(release, required = false, fraction = 0.3f), updater.state.value)
        updater.state.value = UpdateState.Ready(release, required = false)
        testScheduler.advanceTimeBy(2.seconds)
        testScheduler.runCurrent()
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun pressed_while_the_app_is_in_front_it_starts_the_download_and_shows_nothing() = runAppTest { dispatchers ->
        notifications.appInFront()
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        val service = pressed(updater, dispatchers)
        assertEquals(1, updater.downloads)
        assertTrue(shown.allNotifications.isEmpty())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun when_android_says_the_time_is_up_the_service_goes_at_once_with_its_notification() = runAppTest { dispatchers ->
        val updater = HandUpdater(UpdateState.Available(release, required = false))
        val service = pressed(updater, dispatchers)
        service.get().onTimeout(1, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(shown.allNotifications.isEmpty())
        service.destroy()
        // Nothing follows the download any more.
        updater.state.value = UpdateState.Ready(release, required = false)
        testScheduler.advanceTimeBy(2.seconds)
        testScheduler.runCurrent()
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun when_android_refuses_the_foreground_the_download_still_starts_and_is_still_followed() =
        runAppTest { dispatchers ->
            val updater = HandUpdater(UpdateState.Available(release, required = false))
            UpdateParts.current = UpdateParts(updater, notifications, dispatchers)
            val service = Robolectric.buildService(UpdateDownloadService::class.java).create()
            shadowOf(service.get()).setThrowInStartForeground(ForegroundServiceStartNotAllowedException("used up"))
            service.startCommand(0, 1)
            testScheduler.runCurrent()
            assertEquals(1, updater.downloads)
            assertEquals("٠٪", only().text())
            updater.state.value = UpdateState.Ready(release, required = false)
            testScheduler.runCurrent()
            assertEquals("تحديث البيت جاهز", only().title())

            // Ended by Android while the file still comes, it leaves no notification saying that it comes.
            val cut = Robolectric.buildService(UpdateDownloadService::class.java).create()
            shadowOf(cut.get()).setThrowInStartForeground(ForegroundServiceStartNotAllowedException("used up"))
            updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.NoConnection)
            cut.startCommand(0, 1)
            testScheduler.runCurrent()
            assertEquals("يُنزَّل تحديث البيت", only().title())
            cut.destroy()
            assertTrue(shown.allNotifications.isEmpty())
        }

    @Test
    fun a_build_with_no_updater_still_answers_android_and_goes() {
        val service = press()
        assertEquals(UpdateNotifications.ID, shadowOf(service.get()).lastForegroundNotificationId)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(shown.allNotifications.isEmpty())
    }

    // The same press over the real cycle and the real files, as a process that Android has just started meets them.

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

    /** A cycle that has done nothing yet in this process, over what an earlier process left in the app's folder. */
    private fun TestScope.cycle(
        dispatchers: TestDispatcherProvider,
        engine: MockEngine,
        signedByUs: Boolean = true,
    ): SelfUpdates {
        val file = PhoneAppFile(HttpClient(engine), folder, { signedByUs }, dispatchers) { Long.MAX_VALUE }
        val ports = UpdatePorts(
            feed = { FeedAnswer.NoConnection }, // the place cannot be reached: what was found before still holds
            memory = FileUpdateMemory(folder, dispatchers),
            file = file,
            installer = NoInstaller,
        )
        return SelfUpdates(AppVersion(1000, "0.1.0"), ports, backgroundScope, Clock, android = 36)
    }

    @Test
    fun from_a_cold_start_the_press_fetches_and_checks_the_version_found_before() = runAppTest { dispatchers ->
        // An earlier process found the version and told of it; that process is gone.
        FileUpdateMemory(folder, dispatchers).remember(published)
        val updates = cycle(dispatchers, MockEngine { respond(app) })
        assertEquals(UpdateState.UpToDate, updates.state.value, "nothing is in memory")
        UpdateParts.current = UpdateParts(updates, notifications, dispatchers)

        val service = press()
        updates.state.first { it is UpdateState.Ready }
        testScheduler.runCurrent()
        assertEquals(UpdateState.Ready(published, required = false), updates.state.value)
        assertEquals("تحديث البيت جاهز", only().title())
        assertEquals("الإصدار ٠٫١٫١. يُغلق البيت أثناء التثبيت.", only().text())
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(File(folder, "albayt-1001.apk").exists(), "the checked file is kept under the version's name")
    }

    @Test
    fun a_file_that_is_not_ours_is_never_made_ready_by_the_press() = runAppTest { dispatchers ->
        FileUpdateMemory(folder, dispatchers).remember(published)
        val updates = cycle(dispatchers, MockEngine { respond(app) }, signedByUs = false)
        UpdateParts.current = UpdateParts(updates, notifications, dispatchers)

        press()
        updates.state.first { it is UpdateState.Failed }
        testScheduler.runCurrent()
        assertEquals("تعذّر تحديث البيت", only().title())
        assertEquals("الملف لم يجتز الفحص ، سننزّله من جديد.", only().text())
        assertEquals(listOf("أعد المحاولة"), only().buttons())
        assertEquals(InstallStart.NotReady, updates.install(), "nothing that failed its checks is offered")
        assertFalse(File(folder, "albayt-1001.apk").exists())
    }

    @Test
    fun a_download_whose_place_is_unwell_says_so_and_the_next_press_fetches_it() = runAppTest { dispatchers ->
        FileUpdateMemory(folder, dispatchers).remember(published)
        var reachable = false
        val engine = MockEngine {
            if (reachable) respond(app) else respondError(HttpStatusCode.ServiceUnavailable)
        }
        val updates = cycle(dispatchers, engine)
        UpdateParts.current = UpdateParts(updates, notifications, dispatchers)

        press()
        updates.state.first { it is UpdateState.Failed }
        testScheduler.runCurrent()
        // The place answered: the phone's connection is not at fault, and is not said to be.
        assertEquals("الخدمة لا تستجيب الآن ، حاول بعد قليل.", only().text())

        reachable = true
        press()
        updates.state.first { it is UpdateState.Ready }
        testScheduler.advanceTimeBy(1.seconds + 1.milliseconds)
        testScheduler.runCurrent()
        assertEquals("تحديث البيت جاهز", only().title())
        assertEquals(1, shown.size())
    }

    private object NoInstaller : Installer {
        override fun allowed() = true
        override fun openPermission() = Unit
        override fun after() = AfterInstall.NoticeOpens
        override suspend fun install(release: AppRelease) = InstallEnd.Declined
    }

    private object Clock : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.parse("2026-12-24T06:41:00Z")
    }
}

/** Far more steps than the service needs to say how a download ended. */
private const val STEPS_AT_MOST = 200
