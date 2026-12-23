package app.albayt.core.update

import android.app.NotificationManager
import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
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

    private val notifications = UpdateNotifications(context)

    private fun check(outcome: CheckOutcome, state: UpdateState): ListenableWorker.Result {
        val updates = object : AppUpdates {
            override val supported = true
            override val running = AppVersion(1000, "0.1.0")
            override val state = MutableStateFlow(state)
            override val checking = MutableStateFlow(false)
            override val lastCheck = MutableStateFlow<LastCheck?>(null)
            override suspend fun check() = outcome
            override fun download() = Unit
            override fun install() = InstallStart.NotReady
            override fun openInstallPermission() = Unit
        }
        val worker = TestListenableWorkerBuilder<UpdateCheckWorker>(context)
            .setWorkerFactory(UpdateWorkerFactory(updates, notifications))
            .build()
        return runBlocking { worker.doWork() }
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
    fun a_place_that_cannot_be_reached_is_asked_again_later() {
        assertEquals(ListenableWorker.Result.retry(), check(CheckOutcome.Unreachable, UpdateState.UpToDate))
        assertTrue(shown.allNotifications.isEmpty())
    }
}
