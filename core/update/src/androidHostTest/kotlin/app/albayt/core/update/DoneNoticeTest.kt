package app.albayt.core.update

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateState
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The notice of an update the person asked for, on a phone where the app stays closed after it: the way back
 * (docs/specs/screens/shell.md, "After the install"). It comes up over the screen on a channel of its own, and is
 * as quiet as everything else the update says.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DoneNoticeTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val shown = shadowOf(manager)
    private val notifications = UpdateNotifications(context)
    private val offered = UpdateState.Available(testRelease(), required = false)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    @Test
    fun after_an_update_the_person_asked_for_the_notice_comes_up_over_the_screen_without_a_sound() {
        notifications.done(AppVersion(1001, "0.1.1"), over = true)
        val notification = shown.allNotifications.single()
        assertEquals("اكتمل تحديث البيت", notification.title())
        assertEquals("الإصدار ٠٫١٫١ ، اضغط لتفتح البيت.", notification.text())
        val channel = manager.getNotificationChannel(notification.channelId)
        assertEquals("اكتمال تحديث البيت", channel.name.toString())
        assertEquals("يظهر فوق الشاشة ، بلا صوت ، حين يكتمل التحديث ، ليُفتح منه البيت.", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance, "this is what makes it come up")
        assertEquals(null, channel.sound)
        assertFalse(channel.shouldVibrate())
        // It comes up though something else of the update's was still there: it is not taken for a change of that.
        assertEquals(0, notification.flags and Notification.FLAG_ONLY_ALERT_ONCE)
        // It waits for the person all the same: nothing takes it away by itself, and it is not pinned there.
        assertEquals(0L, notification.timeoutAfter)
        assertFalse(notification.ongoing())
    }

    @Test
    fun after_any_other_update_the_notice_waits_in_the_shade_and_no_channel_is_made_for_it() {
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        assertEquals("updates", shown.allNotifications.single().channelId)
        assertEquals(listOf("updates"), manager.notificationChannels.map { it.id })
    }

    @Test
    fun a_person_who_turned_the_updates_off_is_not_told_through_the_new_channel_either() {
        show(offered)
        manager.getNotificationChannel("updates").importance = NotificationManager.IMPORTANCE_NONE
        assertFalse(notifications.tellsDone())
        notifications.done(AppVersion(1001, "0.1.1"), over = true)
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun a_person_who_turned_that_notice_alone_off_is_still_told_of_new_versions() {
        notifications.done(AppVersion(1001, "0.1.1"), over = true)
        manager.getNotificationChannel("updates-done").importance = NotificationManager.IMPORTANCE_NONE
        assertFalse(notifications.tellsDone())
        notifications.done(AppVersion(1001, "0.1.1"), over = true)
        assertTrue(shown.allNotifications.isEmpty(), "and what was there goes")
        val found = show(offered)
        assertEquals("تحديث متوفر للبيت", found.title())
        assertEquals("updates", found.channelId)
    }

    @Test
    fun whether_the_notice_would_come_up_is_known_before_it_was_ever_shown() {
        assertTrue(notifications.tellsDone(), "no channel is made yet, and none is off")
        assertTrue(manager.notificationChannels.isEmpty(), "asking makes none")
        shown.setNotificationsEnabled(false)
        assertFalse(notifications.tellsDone())
    }

    private fun show(state: UpdateState.Found): Notification {
        notifications.show(state)
        return shown.allNotifications.single()
    }
}
