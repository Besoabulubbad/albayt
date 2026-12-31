package app.albayt.core.accounts

import android.app.Activity
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import app.albayt.core.live.Role
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The account's notifications as Android is handed them (docs/specs/screens/account.md, "What a phone is told"):
 * their channel, their words, one for each page, the page a tap asks for, and what the phone keeps for them. That
 * a notification is seen, heard and opened on a phone is a real phone's to show.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountNoticeBoardTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val manager get() = app.getSystemService(NotificationManager::class.java)
    private val board by lazy { AccountNoticeBoard(app) }

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private val every = listOf(
        Notice.RoleGiven(Role.Reciter) to "صار لك دور القارئ في البيت",
        Notice.RoleGiven(Role.Moderator) to "صار لك دور المشرف في البيت",
        Notice.RoleGiven(Role.SeniorModerator) to "صار لك دور المشرف الأول في البيت",
        Notice.Accepted to "قُبل طلبك أن تتلو",
        Notice.Declined to "اعتُذر عن طلبك أن تتلو",
        Notice.Message to "رسالة جديدة في طلبك أن تتلو",
        Notice.NewRequest to "طلب تلاوة جديد",
        Notice.MessageToAnswer to "رسالة جديدة في طلب تلاوة",
    )

    @Test
    fun the_channel_is_the_accounts_own_made_when_first_asked_about_and_can_be_turned_off() {
        assertNull(manager.getNotificationChannel(AccountNoticeBoard.CHANNEL), "not before a person is signed in")
        assertTrue(board.allowed())
        val channel = assertNotNull(manager.getNotificationChannel(AccountNoticeBoard.CHANNEL))
        assertEquals("أخبار حسابك", channel.name.toString())
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        // Turned off in the phone's settings: nothing is shown, and the seam is told the phone does not allow it.
        manager.createNotificationChannel(
            NotificationChannel(AccountNoticeBoard.CHANNEL, channel.name, NotificationManager.IMPORTANCE_NONE),
        )
        assertFalse(board.allowed())
        board.show(Notice.Accepted)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun a_phone_that_does_not_let_the_app_notify_is_said_and_shown_nothing() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(board.allowed())
        board.show(Notice.Message)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun each_notice_has_its_own_words_and_none_follows_a_gender_names_a_person_or_exclaims() {
        for ((notice, title) in every) {
            val shown = board.of(notice)
            assertEquals(title, shown.title(), "$notice")
            val words = shown.title() + " " + shown.text()
            // No role is said as what the person became (which follows their gender), and nothing shouts.
            for (never in listOf("صرتَ", "صرتِ", "قارئًا", "قارئة", "مشرفًا", "مشرفة", "!", "·")) {
                assertFalse(never in words, "$notice says $never")
            }
            assertEquals(AccountNoticeBoard.CHANNEL, shown.channelId)
            assertTrue(shown.flags and Notification.FLAG_AUTO_CANCEL != 0, "a tap takes it away")
        }
    }

    @Test
    fun the_announcement_line_comes_on_a_channel_of_its_own_with_its_own_words_and_opens_dhikr() {
        val notice = Notice.Line("بث جديد غدًا بعد الفجر")
        assertNull(manager.getNotificationChannel(AccountNoticeBoard.LINES), "not before the first of them")
        val shown = board.of(notice)
        assertEquals("إعلان من البيت" to "بث جديد غدًا بعد الفجر", shown.title() to shown.text())
        assertEquals(AccountNoticeBoard.LINES, shown.channelId)
        val channel = assertNotNull(manager.getNotificationChannel(AccountNoticeBoard.LINES))
        assertEquals("إعلانات البيت", channel.name.toString())
        // Either channel is turned off without the other.
        assertTrue(board.allowed())
        manager.createNotificationChannel(
            NotificationChannel(AccountNoticeBoard.LINES, channel.name, NotificationManager.IMPORTANCE_NONE),
        )
        board.show(notice)
        assertTrue(manager.activeNotifications.isEmpty())
        board.show(Notice.Accepted)
        assertEquals(1, manager.activeNotifications.size)
        val tap = Intent().putExtra(AccountNoticeBoard.EXTRA_PAGE, NoticePlace.Line.name)
        assertEquals(AccountPage.Dhikr, accountPageOf(tap))
    }

    @Test
    fun there_is_one_notification_for_each_page_and_the_newest_takes_the_place_of_the_one_before() {
        every.forEach { (notice, _) -> board.show(notice) }
        val showing = manager.activeNotifications.associate { it.id to it.notification.title() }
        assertEquals(
            mapOf(
                AccountNoticeBoard.idOf(NoticePlace.Account) to "صار لك دور المشرف الأول في البيت",
                AccountNoticeBoard.idOf(NoticePlace.OwnRequest) to "رسالة جديدة في طلبك أن تتلو",
                AccountNoticeBoard.idOf(NoticePlace.RequestsToAnswer) to "رسالة جديدة في طلب تلاوة",
            ),
            showing,
        )
        board.clear(NoticePlace.OwnRequest)
        assertEquals(2, manager.activeNotifications.size)
        NoticePlace.entries.forEach(board::clear)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun a_tap_opens_the_app_and_says_which_page_the_notice_was_about() {
        // A screen the launcher opens, so that a tap has an app to open.
        val screen = ComponentName(app, Activity::class.java)
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(screen)
            addIntentFilterForActivity(
                screen,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
            )
        }
        val pages = mapOf(
            Notice.RoleGiven(Role.Reciter) to AccountPage.Account,
            Notice.Accepted to AccountPage.OwnRequest,
            Notice.Declined to AccountPage.OwnRequest,
            Notice.Message to AccountPage.OwnRequest,
            Notice.NewRequest to AccountPage.RequestsToAnswer,
            Notice.MessageToAnswer to AccountPage.RequestsToAnswer,
        )
        for ((notice, page) in pages) {
            val tap = assertNotNull(board.of(notice).contentIntent, "$notice")
            val intent = shadowOf(tap).savedIntent
            assertEquals(app.packageName, intent.`package` ?: intent.component?.packageName)
            assertEquals(page, accountPageOf(intent), "$notice")
            // Opened again from the recent apps, the same intent asks for nothing: nobody tapped that time.
            val again = Intent(intent).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
            assertNull(accountPageOf(again))
        }
        // An intent that is not a notice's, and a page this version does not know.
        assertNull(accountPageOf(null))
        assertNull(accountPageOf(Intent()))
        assertNull(accountPageOf(Intent().putExtra(AccountNoticeBoard.EXTRA_PAGE, "Elsewhere")))
    }

    @Test
    fun what_the_phone_keeps_for_its_notices_and_what_goes_with_the_account() {
        val kept = PhoneKeptSession(app, "session-notices")
        assertFalse(kept.noticesOff)
        assertNull(kept.address)
        assertNull(kept.given)
        kept.noticesOff = true
        kept.address = "fid-of-this-phone"
        assertEquals(0, kept.lineShown)
        kept.lineShown = 1_800_000_000_000
        kept.given = GivenAddress("someone", "fid-of-this-phone", 1_800_000_000_000)
        val again = PhoneKeptSession(app, "session-notices")
        assertTrue(again.noticesOff)
        assertEquals("fid-of-this-phone", again.address)
        assertEquals(GivenAddress("someone", "fid-of-this-phone", 1_800_000_000_000), again.given)
        // A sign-out forgets whose the address was at the service; the phone's own two stay.
        again.keep(null)
        val after = PhoneKeptSession(app, "session-notices")
        assertNull(after.given)
        assertTrue(after.noticesOff)
        assertEquals(1_800_000_000_000, after.lineShown, "a line is not shown again to the next person")
        assertEquals("fid-of-this-phone", after.address)
        after.noticesOff = false
        after.address = null
        assertFalse(PhoneKeptSession(app, "session-notices").noticesOff)
        assertNull(PhoneKeptSession(app, "session-notices").address)
    }
}
