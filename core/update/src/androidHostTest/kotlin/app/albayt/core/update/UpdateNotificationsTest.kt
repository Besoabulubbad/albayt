package app.albayt.core.update

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateFailure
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The update's notification in each of its states (design v10 U6): what it says, which button it has and what the
 * button starts; that every state takes the place of the one before; and when nothing is shown at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateNotificationsTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val shown = shadowOf(manager)
    private val release = testRelease()
    private val notifications = UpdateNotifications(context)

    @Before
    fun anAppToOpen() = context.launchesScreen()

    private fun show(state: UpdateState.Found): Notification {
        notifications.show(state)
        return shown.allNotifications.single()
    }

    @Test
    fun an_update_that_is_done_is_said_in_the_same_place_and_a_tap_opens_the_app() {
        show(UpdateState.Ready(release, required = false))
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        val notification = shown.allNotifications.single()
        assertEquals("اكتمل تحديث البيت", notification.title())
        assertEquals("الإصدار ٠٫١٫١ ، اضغط لتفتح البيت.", notification.text())
        assertEquals(emptyList(), notification.buttons())
        assertFalse(notification.ongoing())

        // A tap opens the app, as the launcher does, from outside any screen; and the notice goes with the tap.
        val tap = shadowOf(notification.contentIntent)
        assertTrue(tap.isActivity)
        assertTrue(tap.isImmutable)
        assertEquals(ComponentName(context, Screen::class.java), tap.savedIntent.component)
        assertEquals(Intent.ACTION_MAIN, tap.savedIntent.action)
        assertTrue(tap.savedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertFalse(tap.savedIntent.hasExtra(UpdateNotifications.EXTRA_INSTALL), "nothing is installed again")
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)

        // Not while the person is in the app, and not when they do not allow notifications.
        notifications.appInFront()
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        assertEquals(0, shown.size())
        notifications.appLeft()
        shown.setNotificationsEnabled(false)
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        assertEquals(0, shown.size())
    }

    @Test
    fun the_notice_that_an_update_is_done_stays_when_nothing_is_on_offer_any_more() {
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        notifications.clear()
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())

        // A later process did not say it, and leaves it too: the notification itself is asked what it says.
        UpdateNotifications(context).clear()
        assertEquals("اكتمل تحديث البيت", shown.allNotifications.single().title())

        // A newer version found takes its place, and that goes as before once nothing is on offer.
        show(UpdateState.Available(testRelease(code = 1002), required = false))
        notifications.clear()
        assertEquals(0, shown.size())
    }

    @Test
    fun the_notice_that_an_update_is_done_goes_when_the_app_comes_to_the_front() {
        notifications.done(AppVersion(1001, "0.1.1"), over = false)
        notifications.appInFront()
        assertEquals(0, shown.size())
    }

    @Test
    fun a_found_version_is_told_with_its_size_and_can_be_fetched_from_the_notification() {
        val notification = show(UpdateState.Available(release, required = false))
        assertEquals("تحديث متوفر للبيت", notification.title())
        assertEquals("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب", notification.text())
        assertEquals(listOf("حدّث"), notification.buttons())
        assertFalse(notification.ongoing(), "it can be swiped away")

        // «حدّث» starts the download without opening the app: a foreground service, started by the press itself.
        val press = shadowOf(notification.actions.single().actionIntent)
        assertTrue(press.isForegroundService)
        assertTrue(press.isImmutable)
        assertEquals(ComponentName(context, UpdateDownloadService::class.java), press.savedIntent.component)

        // A tap on the notification itself opens the app, and asks nothing more of it.
        val tap = shadowOf(notification.contentIntent)
        assertTrue(tap.isActivity)
        assertEquals(ComponentName(context, Screen::class.java), tap.savedIntent.component)
        assertFalse(tap.savedIntent.hasExtra(UpdateNotifications.EXTRA_INSTALL))
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun while_the_file_comes_it_shows_the_percent_and_a_bar_and_stays() {
        val notification = show(UpdateState.Downloading(release, required = false, fraction = 0.4f))
        assertEquals("يُنزَّل تحديث البيت", notification.title())
        assertEquals("٤٠٪", notification.text())
        assertEquals(40, notification.extras.getInt(Notification.EXTRA_PROGRESS))
        assertEquals(100, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertFalse(notification.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE))
        assertTrue(notification.ongoing(), "Android is asked not to let it be swiped away")
        assertTrue(notification.buttons().isEmpty())
    }

    @Test
    fun before_the_download_says_how_far_it_is_the_bar_only_moves() {
        val notification = notifications.starting()
        assertEquals("يُنزَّل تحديث البيت", notification.title())
        assertEquals(null, notification.text())
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE))
        assertTrue(notification.ongoing())
    }

    @Test
    fun a_ready_file_says_what_installing_does_and_its_button_opens_the_app_to_install() {
        val notification = show(UpdateState.Ready(release, required = false))
        assertEquals("تحديث البيت جاهز", notification.title())
        assertEquals("الإصدار ٠٫١٫١. يُغلق البيت أثناء التثبيت.", notification.text())
        assertEquals(listOf("ثبّت"), notification.buttons())
        assertFalse(notification.ongoing())

        // «ثبّت» opens the app, and says that it was «ثبّت»: the screen that is open is handed the intent.
        val press = shadowOf(notification.actions.single().actionIntent)
        assertTrue(press.isActivity)
        assertTrue(press.isImmutable)
        assertEquals(ComponentName(context, Screen::class.java), press.savedIntent.component)
        assertTrue(press.savedIntent.getBooleanExtra(UpdateNotifications.EXTRA_INSTALL, false))
        assertTrue(press.savedIntent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        // Not the same pending intent as the plain tap, or the two would share what they carry.
        assertNotEquals(shadowOf(notification.contentIntent).requestCode, press.requestCode)
        assertFalse(shadowOf(notification.contentIntent).savedIntent.hasExtra(UpdateNotifications.EXTRA_INSTALL))
    }

    @Test
    fun a_stopped_download_says_why_in_the_words_of_the_screens_and_can_be_tried_again() {
        val reasons = mapOf(
            UpdateFailure.NoConnection to "لا اتصال الآن.",
            UpdateFailure.NoSpace to "لا مساحة كافية على هاتفك.",
            UpdateFailure.BadFile to "الملف لم يجتز الفحص ، سننزّله من جديد.",
            UpdateFailure.Service to "الخدمة لا تستجيب الآن ، حاول بعد قليل.",
            UpdateFailure.Unexpected to "حدث خلل لم نتوقعه.",
        )
        // An install the phone blocked is no stopped download: its own test follows.
        assertEquals(UpdateFailure.entries.toSet() - UpdateFailure.Blocked, reasons.keys, "every reason has its words")
        reasons.forEach { (failure, words) ->
            val notification = show(UpdateState.Failed(release, required = false, failure))
            assertEquals("تعذّر تحديث البيت", notification.title())
            assertEquals(words, notification.text())
            assertEquals(listOf("أعد المحاولة"), notification.buttons())
            assertFalse(notification.ongoing())
            val press = shadowOf(notification.actions.single().actionIntent)
            assertTrue(press.isForegroundService, "trying again is the same download, started the same way")
            assertEquals(ComponentName(context, UpdateDownloadService::class.java), press.savedIntent.component)
        }
    }

    @Test
    fun an_install_the_phone_blocked_says_so_and_its_button_installs_and_fetches_nothing() {
        val notification = show(UpdateState.Failed(release, required = false, UpdateFailure.Blocked))
        assertEquals("تعذّر تحديث البيت", notification.title())
        assertEquals("لم يسمح هاتفك بتثبيت التحديث.", notification.text())
        assertEquals(
            listOf("ثبّت"),
            notification.buttons(),
            "trying to fetch again cannot change what the phone allows",
        )
        val press = shadowOf(notification.actions.single().actionIntent)
        assertTrue(press.isActivity, "it opens the app, where Android's own question can be shown")
        assertTrue(press.savedIntent.getBooleanExtra(UpdateNotifications.EXTRA_INSTALL, false))
    }

    @Test
    fun every_state_takes_the_place_of_the_one_before() {
        val states = listOf(
            UpdateState.Available(release, required = false),
            UpdateState.Downloading(release, required = false, fraction = 0f),
            UpdateState.Downloading(release, required = false, fraction = 0.99f),
            UpdateState.Failed(release, required = false, UpdateFailure.NoConnection),
            UpdateState.Downloading(release, required = false, fraction = 0.99f),
            UpdateState.Ready(release, required = false),
        )
        states.forEach { state ->
            notifications.show(state)
            assertEquals(1, shown.size(), "one notification, whatever the state")
            assertNotNull(shown.getNotification(UpdateNotifications.ID))
        }
        assertEquals("تحديث البيت جاهز", shown.allNotifications.single().title())
    }

    @Test
    fun a_required_update_takes_the_required_pages_title_while_it_is_on_offer() {
        assertEquals("حدّث البيت لتكمل", show(UpdateState.Available(release, required = true)).title())
        // Once it moves, it says what is happening, as any update does.
        assertEquals("يُنزَّل تحديث البيت", show(UpdateState.Downloading(release, required = true, 0.5f)).title())
        assertEquals("تحديث البيت جاهز", show(UpdateState.Ready(release, required = true)).title())
        val stopped = UpdateState.Failed(release, required = true, UpdateFailure.NoSpace)
        assertEquals("تعذّر تحديث البيت", show(stopped).title())
    }

    @Test
    fun nothing_is_shown_while_the_person_is_in_the_app_whatever_the_state() {
        notifications.appInFront()
        listOf(
            UpdateState.Available(release, required = false),
            UpdateState.Available(release, required = true),
            UpdateState.Downloading(release, required = false, fraction = 0.4f),
            UpdateState.Ready(release, required = false),
            UpdateState.Failed(release, required = false, UpdateFailure.BadFile),
        ).forEach { state ->
            notifications.show(state)
            assertTrue(shown.allNotifications.isEmpty(), "the line on the main page already says so: $state")
        }

        // Once they leave, what happens next is told again.
        notifications.appLeft()
        assertEquals("تحديث البيت جاهز", show(UpdateState.Ready(release, required = false)).title())
    }

    @Test
    fun whatever_it_says_it_goes_when_the_app_comes_to_the_front() {
        listOf(
            UpdateState.Available(release, required = false),
            UpdateState.Ready(release, required = false),
            UpdateState.Failed(release, required = false, UpdateFailure.NoConnection),
        ).forEach { state ->
            notifications.appLeft()
            show(state)
            notifications.appInFront()
            assertTrue(shown.allNotifications.isEmpty(), "gone once the app is on screen: $state")
            assertTrue(notifications.inFront.value)
        }
    }

    @Test
    fun nothing_is_posted_for_a_person_who_does_not_allow_notifications() {
        shown.setNotificationsEnabled(false)
        notifications.show(UpdateState.Available(release, required = false))
        notifications.show(UpdateState.Ready(release, required = false))
        assertTrue(shown.allNotifications.isEmpty())

        shown.setNotificationsEnabled(true)
        assertEquals("تحديث متوفر للبيت", show(UpdateState.Available(release, required = false)).title())
    }

    @Test
    fun nothing_is_posted_once_the_person_turned_its_channel_off_and_what_was_there_goes() {
        show(UpdateState.Available(release, required = false))
        // The person turns «تحديثات البيت» off in the phone's settings.
        manager.getNotificationChannel("updates").importance = NotificationManager.IMPORTANCE_NONE
        notifications.show(UpdateState.Ready(release, required = false))
        assertTrue(shown.allNotifications.isEmpty())
    }

    @Test
    fun it_is_silent_on_its_own_channel_by_the_name_the_phones_settings_show() {
        val notification = show(UpdateState.Ready(release, required = false))
        val channel = manager.getNotificationChannel(notification.channelId)
        assertEquals("تحديثات البيت", channel.name.toString())
        assertEquals("حين يتوفر إصدار جديد من البيت.", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertTrue(notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
    }
}
