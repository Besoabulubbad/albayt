package app.albayt.core.update

import android.app.NotificationManager
import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The check in the background tells the person of a version once, and only when it is what found it (ADR 0041). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckWorkerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val release =
        AppRelease(AppVersion(1001, "0.1.1"), "https://example.org/a.apk", 8_812_345, "c".repeat(64), "", 0)

    /** «تحديثات البيت» in الإعدادات, as the person left it. */
    private val wanted = MutableStateFlow(true)
    private val notifications = UpdateNotifications(context) { wanted }

    /** The words the check was asked with, in order. */
    private val words = mutableListOf<Told?>()

    private fun check(
        outcome: CheckOutcome,
        state: UpdateState,
        told: Int = 0,
        attempt: Int = 0,
        everyone: Boolean = true,
    ): ListenableWorker.Result {
        val updates = object : AppUpdates {
            override val supported = true
            override val running = AppVersion(1000, "0.1.0")
            override val state = MutableStateFlow(state)
            override val checking = MutableStateFlow(false)
            override val installing = MutableStateFlow(false)
            override val afterInstall = MutableStateFlow(AfterInstall.OpensAgain)
            override val lastCheck = MutableStateFlow<LastCheck?>(null)
            override suspend fun check() = outcome
            override fun download() = Unit
            override fun install() = InstallStart.NotReady
            override fun openInstallPermission() = Unit
            override val installAsked = MutableStateFlow(false)
            override fun installTaken() = Unit
        }
        val worker = TestListenableWorkerBuilder<UpdateCheckWorker>(context)
            .setWorkerFactory(
                UpdateWorkerFactory(updates, notifications) { word ->
                    words += word
                    outcome
                },
            )
            .setInputData(workDataOf(TOLD_OF to told, TOLD_EVERYONE to everyone))
            .setRunAttemptCount(attempt)
            .build()
        return runBlocking { worker.doWork() }
    }

    // The word that a version was published (ADR 0049)

    @Test
    fun told_of_a_version_the_published_file_does_not_show_yet_the_check_looks_again() {
        // The fixed address still serves the version before: nothing newer is found.
        assertEquals(ListenableWorker.Result.retry(), check(CheckOutcome.UpToDate, UpdateState.UpToDate, told = 1001))
        assertEquals(
            ListenableWorker.Result.retry(),
            check(CheckOutcome.Found, UpdateState.Available(release, required = false), told = 1002),
            "an older version was found, not the one it was told of",
        )
    }

    @Test
    fun told_of_a_version_and_finding_it_the_check_is_done_and_the_person_is_told() {
        val result = check(CheckOutcome.Found, UpdateState.Available(release, required = false), told = 1001)
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, shown.allNotifications.size)
    }

    @Test
    fun the_updater_is_asked_with_the_word_the_phone_was_told_and_with_none_twice_a_day() {
        check(CheckOutcome.UpToDate, UpdateState.UpToDate, told = 1001)
        check(CheckOutcome.UpToDate, UpdateState.UpToDate, told = 1001, everyone = false)
        check(CheckOutcome.UpToDate, UpdateState.UpToDate)
        assertEquals(listOf(Told(1001, everyone = true), Told(1001, everyone = false), null), words)
    }

    @Test
    fun it_does_not_look_for_ever() {
        val result = check(CheckOutcome.UpToDate, UpdateState.UpToDate, told = 1001, attempt = 6)
        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun a_version_the_check_found_is_told_with_one_notification() {
        val result = check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals(ListenableWorker.Result.success(), result)
        val notification = shown.allNotifications.single()
        assertEquals("تحديث متوفر للبيت", notification.extras.getString("android.title"))
        assertEquals("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب", notification.extras.getString("android.text"))
        // Its own channel, by the name the phone's settings show, and silent.
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel("updates")
        assertEquals(channel.id, notification.channelId)
        assertEquals("تحديثات البيت", channel.name.toString())
        assertEquals("حين يتوفر إصدار جديد من البيت.", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
    }

    @Test
    fun a_person_who_turned_the_notices_off_is_told_of_no_version_the_check_found() {
        wanted.value = false
        val result = check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        // The check itself is done as ever: the app's own line says it when the app is opened.
        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(shown.allNotifications.isEmpty())

        // Turned on again, the next check tells.
        wanted.value = true
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals("تحديث متوفر للبيت", shown.allNotifications.single().extras.getString("android.title"))
    }

    @Test
    fun the_notification_opened_out_says_what_the_version_brings() {
        val brings = release.copy(notes = "القمر: أسماء الشهور بترتيبها في السنة")
        check(CheckOutcome.Found, UpdateState.Available(brings, required = false))
        val extras = shown.allNotifications.single().extras
        assertEquals("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب", extras.getString("android.text"), "closed, it is one line as before")
        assertEquals(
            "الإصدار ٠٫١٫١ ، ٨٫٤ م.ب\nالقمر: أسماء الشهور بترتيبها في السنة",
            extras.getCharSequence("android.bigText").toString(),
        )
    }

    @Test
    fun a_version_found_while_the_person_is_in_the_app_is_not_told() {
        notifications.appInFront()
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertTrue(shown.allNotifications.isEmpty(), "the line on the main page already says so")

        // Once they leave, the next version found in the background is told.
        notifications.appLeft()
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals(1, shown.allNotifications.size)
    }

    @Test
    fun the_notice_goes_when_the_app_comes_to_the_front() {
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals(1, shown.allNotifications.size)
        notifications.appInFront()
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun a_required_version_says_so() {
        check(CheckOutcome.Found, UpdateState.Available(release, required = true))
        assertEquals("حدّث البيت لتكمل", shown.allNotifications.single().extras.getString("android.title"))
    }

    @Test
    fun a_version_already_known_and_the_latest_version_are_not_told() {
        check(CheckOutcome.Known, UpdateState.Available(release, required = false))
        check(CheckOutcome.UpToDate, UpdateState.UpToDate)
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun a_found_version_has_its_button_and_a_check_that_finds_it_again_leaves_the_notification_as_it_is() {
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals(listOf("حدّث"), shown.allNotifications.single().buttons())

        // The person pressed «حدّث» and the file is ready; the next check knows the version already.
        notifications.show(UpdateState.Ready(release, required = false))
        check(CheckOutcome.Known, UpdateState.Ready(release, required = false))
        assertEquals("تحديث البيت جاهز", shown.allNotifications.single().title())
    }

    @Test
    fun a_newer_version_found_takes_the_place_of_what_the_notification_said() {
        notifications.show(UpdateState.Failed(release, required = false, UpdateFailure.NoConnection))
        val newer = testRelease(code = 1002)
        check(CheckOutcome.Found, UpdateState.Available(newer, required = false))
        val notification = shown.allNotifications.single()
        assertEquals("تحديث متوفر للبيت", notification.title())
        assertEquals("الإصدار ٠٫١٫٢ ، ٨٫٤ م.ب", notification.text())
    }

    @Test
    fun once_the_app_is_updated_what_the_notification_said_is_gone() {
        check(CheckOutcome.Found, UpdateState.Available(release, required = false))
        assertEquals(1, shown.allNotifications.size)
        // The new version runs now, and its first check finds nothing newer.
        check(CheckOutcome.UpToDate, UpdateState.UpToDate)
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun the_new_versions_first_check_leaves_the_notice_that_the_update_is_done() {
        // Android has replaced the app, and the new version has said so. Its check finds nothing newer, as it must.
        notifications.done(AppVersion(1000, "0.1.0"), over = false)
        check(CheckOutcome.UpToDate, UpdateState.UpToDate)
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())
    }

    @Test
    fun a_place_that_cannot_be_reached_is_asked_again_later() {
        assertEquals(ListenableWorker.Result.retry(), check(CheckOutcome.Unreachable, UpdateState.UpToDate))
        assertTrue(shown.allNotifications.isEmpty())
    }
}
