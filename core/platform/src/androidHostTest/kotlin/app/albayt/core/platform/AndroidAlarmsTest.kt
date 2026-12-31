package app.albayt.core.platform

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.provider.Settings
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Alarms by Android's alarm clock (ADR 0062): how one is set, what rings, what each answer does, and what is left
 * when nobody answers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidAlarmsTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val phone = app.getSystemService(AlarmManager::class.java)
    private val set = shadowOf(phone)
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val shown = shadowOf(manager)

    private var now = Instant.parse("2026-12-30T18:00:00Z")
    private val alarms = AndroidAlarms(app) { now }

    private val daily = ReminderChannel("daily", "تلاوة اليوم", "إشعار في وقت كل تلاوة اخترت لها إشعارًا", heard = true)
    private val words = AlarmWords(
        name = "منبّه التلاوة",
        about = "يرنّ في وقت كل تلاوة اخترت لها منبّهًا",
        read = "اقرأ الآن",
        later = "بعد عشر دقائق",
        notNow = "ليس الآن",
        quiet = daily,
    )
    private val dawn = AlarmCall(
        id = "dawn-1",
        at = Instant.parse("2026-12-31T03:12:00Z"),
        title = "تلاوة الفجر",
        text = "الحزب ٣ ، البقرة ، من الصفحة ٢٢",
        time = "٥:١٢ ص",
        look = "Dawn",
    )
    private val evening =
        dawn.copy(id = "evening-1", at = Instant.parse("2026-12-31T14:40:00Z"), title = "تلاوة المساء")

    @Before
    fun the_phone_lets_the_app_ring_at_the_minute() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After
    fun nothing_is_left_ringing() {
        alarms.stop()
    }

    private fun ringing(): Notification? = shown.getNotification(AndroidAlarms.RINGING_ID)

    private fun nextAt(): Instant? = set.peekNextScheduledAlarm()?.let { Instant.fromEpochMilliseconds(it.triggerAtMs) }

    private fun ring(at: Instant) {
        now = at
        alarms.ring()
    }

    @Test
    fun an_alarm_is_set_as_the_phones_own_next_alarm() {
        alarms.replace(words, listOf(evening, dawn))
        assertEquals(listOf(dawn, evening), alarms.pending(), "kept nearest first")
        val clock = assertNotNull(phone.nextAlarmClock, "the phone shows it as its next alarm")
        assertEquals(dawn.at.toEpochMilliseconds(), clock.triggerTime)
        assertNull(ringing(), "nothing rings before its minute")
        assertNull(alarms.ringing.value)
    }

    @Test
    fun without_the_phones_leave_it_is_still_set_and_may_be_late() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertEquals(false, alarms.exact())
        alarms.replace(words, listOf(dawn))
        assertEquals(dawn.at, nextAt())
        assertNull(phone.nextAlarmClock, "not as an alarm clock, which the phone would refuse")
    }

    @Test
    fun a_passed_moment_is_not_kept_and_nothing_to_come_leaves_no_alarm() {
        alarms.replace(words, listOf(dawn.copy(at = now - 1.minutes), evening))
        assertEquals(listOf(evening), alarms.pending())
        alarms.replace(words, emptyList())
        assertEquals(emptyList(), alarms.pending())
        assertNull(nextAt())
    }

    @Test
    fun at_its_minute_it_rings_as_an_alarm_until_it_is_answered() {
        alarms.replace(words, listOf(dawn, evening))
        ring(dawn.at)

        val notification = assertNotNull(ringing())
        assertEquals("تلاوة الفجر", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("الحزب ٣ ، البقرة ، من الصفحة ٢٢", notification.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(Notification.CATEGORY_ALARM, notification.category)
        assertTrue(notification.flags and Notification.FLAG_INSISTENT != 0, "the sound goes on, as a clock's does")
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0, "a swipe does not take it away")
        assertNotNull(notification.fullScreenIntent, "its page is asked for over the screen")
        assertEquals(listOf("اقرأ الآن", "بعد عشر دقائق", "ليس الآن"), notification.actions.map { it.title.toString() })

        val channel = manager.getNotificationChannel(AndroidAlarms.CHANNEL)
        assertEquals("منبّه التلاوة", channel.name.toString())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertEquals(Settings.System.DEFAULT_ALARM_ALERT_URI, channel.sound, "the phone's own alarm sound")
        assertEquals(AudioAttributes.USAGE_ALARM, channel.audioAttributes.usage, "heard as an alarm is")

        assertEquals(dawn, alarms.ringing.value, "its page shows this one")
        assertEquals(listOf(evening), alarms.pending(), "rung once")
    }

    @Test
    fun an_alarm_that_cannot_wait_has_two_answers_and_keeps_the_pages_own_words() {
        val own = dawn.copy(name = "الفجر", what = "الحزب ٣", where = "البقرة ، من الصفحة ٢٢", canWait = false)
        alarms.replace(words, listOf(own))
        assertEquals(listOf(own), alarms.pending(), "read back as it was kept")
        ring(own.at)
        val notification = assertNotNull(ringing())
        assertEquals(listOf("اقرأ الآن", "ليس الآن"), notification.actions.map { it.title.toString() })
        assertNull(notification.extras.getCharSequence(Notification.EXTRA_SUB_TEXT), "the time is in its title")
        assertEquals(own, alarms.ringing.value)
    }

    @Test
    fun the_alarms_kind_is_in_the_phones_settings_before_its_first_ring_and_its_sound_is_chosen_there() {
        alarms.replace(words, listOf(dawn))
        val channel = assertNotNull(manager.getNotificationChannel(AndroidAlarms.CHANNEL), "made when it is set")
        assertEquals(Settings.System.DEFAULT_ALARM_ALERT_URI, channel.sound)

        alarms.chooseSound()
        val page = assertNotNull(shadowOf(app).nextStartedActivity)
        assertEquals(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS, page.action)
        assertEquals(AndroidAlarms.CHANNEL, page.getStringExtra(Settings.EXTRA_CHANNEL_ID))
        assertEquals(app.packageName, page.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    @Test
    fun the_page_it_asks_for_is_the_apps_own_alarm_page() {
        alarms.replace(words, listOf(dawn))
        ring(dawn.at)
        val page = shadowOf(assertNotNull(ringing()).fullScreenIntent).savedIntent
        assertEquals(AndroidAlarms.SHOW, page.action)
        assertEquals(app.packageName, page.`package`, "no other app can answer it")
    }

    @Test
    fun not_now_makes_it_quiet_and_nothing_follows() {
        alarms.replace(words, listOf(dawn, evening))
        ring(dawn.at)
        alarms.stop()
        assertNull(ringing())
        assertNull(alarms.ringing.value)
        assertEquals(listOf(evening), alarms.pending())
        assertEquals(evening.at, nextAt())
    }

    @Test
    fun later_makes_it_quiet_and_rings_once_more_after_ten_minutes() {
        alarms.replace(words, listOf(dawn, evening))
        ring(dawn.at + 1.minutes)
        alarms.later()
        assertNull(ringing())
        val again = alarms.pending().first()
        assertEquals(dawn.at + 11.minutes, again.at)
        assertEquals(again.at, nextAt())

        ring(again.at)
        assertEquals("تلاوة الفجر", ringing()?.extras?.getString(Notification.EXTRA_TITLE))
        // Asked for again, it is still one alarm and not two.
        alarms.later()
        assertEquals(listOf(again.at + 10.minutes, evening.at), alarms.pending().map { it.at })
    }

    @Test
    fun the_notifications_own_answers_do_the_same() {
        alarms.replace(words, listOf(dawn, evening))
        ring(dawn.at)
        val later = assertNotNull(ringing()).actions[1].actionIntent
        assertEquals(AndroidAlarms.LATER, shadowOf(later).savedIntent.action)
        val notNow = assertNotNull(ringing()).actions[2].actionIntent
        assertEquals(AndroidAlarms.STOP, shadowOf(notNow).savedIntent.action)
    }

    @Test
    fun read_now_opens_the_app_and_says_it_came_from_the_alarm() {
        val screen = ComponentName(app, "app.albayt.MainActivity")
        val packages = shadowOf(app.packageManager)
        packages.addActivityIfNotPresent(screen)
        val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        packages.addIntentFilterForActivity(screen, launcher)

        alarms.replace(words, listOf(dawn))
        ring(dawn.at)
        val read = shadowOf(assertNotNull(ringing()).actions[0].actionIntent).savedIntent
        assertEquals(Alarms.READ_NOW, read.getStringExtra(AndroidReminders.EXTRA_CHANNEL))
        assertEquals(screen, read.component)
        assertEquals(Alarms.READ_NOW, app.readNowIntent()?.getStringExtra(AndroidReminders.EXTRA_CHANNEL))
    }

    @Test
    fun unanswered_for_five_minutes_it_is_quiet_and_leaves_one_silent_line() {
        alarms.replace(words, listOf(dawn))
        ring(dawn.at)
        val end = set.scheduledAlarms.minBy { it.triggerAtMs }
        assertEquals((dawn.at + 5.minutes).toEpochMilliseconds(), end.triggerAtMs, "the phone is asked to say when")
        assertEquals(0L, end.windowLengthMs, "and at that minute, not some minutes after it")

        now = dawn.at + 5.minutes
        alarms.quiet()
        assertNull(ringing())
        assertNull(alarms.ringing.value)
        val left = assertNotNull(shown.getNotification(AndroidAlarms.LEFT_ID))
        assertEquals("تلاوة الفجر", left.extras.getString(Notification.EXTRA_TITLE))
        // The kind is the recitations' own, which is heard; this line on it is not: the alarm has just rung.
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, manager.getNotificationChannel("daily").importance)
        assertEquals(Notification.GROUP_ALERT_SUMMARY, left.groupAlertBehavior, "it makes no sound")
        assertEquals(0, left.flags and Notification.FLAG_INSISTENT)
    }

    @Test
    fun one_the_phone_slept_through_does_not_ring() {
        alarms.replace(words, listOf(dawn, evening))
        // The phone was off at dawn and comes on at noon.
        ring(dawn.at + 6.hours)
        assertNull(ringing())
        assertEquals(listOf(evening), alarms.pending())
        // A few minutes late still rings.
        ring(evening.at + 4.minutes)
        assertNotNull(ringing())
    }

    @Test
    fun a_person_who_turned_notifications_off_hears_nothing() {
        shown.setNotificationsEnabled(false)
        alarms.replace(words, listOf(dawn))
        ring(dawn.at)
        assertNull(ringing())
        assertNull(alarms.ringing.value)
    }

    @Test
    fun after_a_restart_the_alarm_is_set_again_from_what_was_kept() {
        // The receiver reads the phone's own clock, so this one is set from it.
        val real = Clock.System.now()
        val first = dawn.copy(at = real + 2.days)
        AndroidAlarms(app).replace(words, listOf(first))
        assertEquals(first.at.toEpochMilliseconds(), nextAt()?.toEpochMilliseconds())

        // Android forgets every alarm when the phone restarts, and tells the app that it has started.
        set.scheduledAlarms.toList().mapNotNull { it.operation }.forEach { phone.cancel(it) }
        assertNull(nextAt())
        AlarmReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertEquals(first.at.toEpochMilliseconds(), nextAt()?.toEpochMilliseconds())
        assertNull(ringing(), "and nothing rings early")
    }

    @Test
    fun an_answer_reaches_the_alarm_through_the_receiver() {
        val real = Clock.System.now()
        val due = dawn.copy(at = real + 1.minutes)
        // Set a minute ahead by a clock that is then a minute on: the receiver's own clock is the phone's.
        AndroidAlarms(app) { real }.replace(words, listOf(due))
        AndroidAlarms(app) { real + 1.minutes }.ring()
        assertNotNull(ringing())
        AlarmReceiver().onReceive(app, Intent(AndroidAlarms.STOP))
        assertNull(ringing())
        assertNull(alarms.ringing.value)
    }
}
