package app.albayt.core.platform

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Reminders by Android's alarm clock: what is kept, when the alarm is set for, and what is shown when it rings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidRemindersTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val shown = shadowOf(manager)

    // The board's evening in Amman.
    private var now = Instant.parse("2026-12-23T18:41:00Z")
    private val reminders = AndroidReminders(app) { now }

    private val moon = ReminderChannel("moon", "القمر", "ليلة الهلال ، والبدر ، والخسوف والكسوف")
    private val crescent = Reminder(
        "crescent",
        Instant.parse("2027-01-08T14:48:00Z"),
        "الليلة ١ من شعبان",
        "يغرب القمر ٦:١٩ م ، بعد الشمس بـ ٣١ دقيقة.",
    )
    private val fullMoon = Reminder(
        "full",
        Instant.parse("2027-01-22T14:59:00Z"),
        "الليلة بدر",
        "أشرق القمر ٤:٥٥ م من الشمال الشرقي.",
    )

    private fun alarmAt(): Instant? = alarms.peekNextScheduledAlarm()?.let {
        Instant.fromEpochMilliseconds(
            it.triggerAtMs,
        )
    }

    private fun said(): List<Pair<String, String>> = shown.allNotifications.map {
        val words = it.extras
        words.getString(Notification.EXTRA_TITLE).orEmpty() to words.getString(Notification.EXTRA_TEXT).orEmpty()
    }

    @Test
    fun the_alarm_is_set_for_the_nearest_reminder() {
        reminders.replace(moon, listOf(fullMoon, crescent))
        assertEquals(crescent.at, alarmAt())
        assertEquals(listOf(crescent, fullMoon), reminders.pending(), "kept nearest first")
        assertEquals(emptyList(), said(), "nothing is said before its moment")
    }

    @Test
    fun a_reminder_whose_moment_has_passed_is_not_kept() {
        val passed = crescent.copy(id = "old", at = now - 1.minutes)
        reminders.replace(moon, listOf(passed, fullMoon))
        assertEquals(listOf(fullMoon), reminders.pending())
        assertEquals(fullMoon.at, alarmAt())
    }

    @Test
    fun when_the_alarm_rings_the_due_reminder_is_shown_quietly_and_the_next_alarm_is_set() {
        reminders.replace(moon, listOf(crescent, fullMoon))
        // Android may ring some minutes late.
        now = crescent.at + 4.minutes
        reminders.ring()

        assertEquals(listOf(crescent.title to crescent.text), said())
        val channel = manager.getNotificationChannel("moon")
        assertEquals("القمر", channel.name.toString(), "under the name the phone's settings list it by")
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance, "it makes no sound")
        assertEquals(listOf(fullMoon), reminders.pending(), "said once")
        assertEquals(fullMoon.at, alarmAt())
    }

    @Test
    fun a_press_on_the_reminder_opens_the_app_and_names_its_kind() {
        // The app's own screen, as its manifest names it for the launcher.
        val screen = ComponentName(app, "app.albayt.MainActivity")
        val packages = shadowOf(app.packageManager)
        packages.addActivityIfNotPresent(screen)
        val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        packages.addIntentFilterForActivity(screen, launcher)

        reminders.replace(moon, listOf(crescent))
        now = crescent.at
        reminders.ring()
        val press = shown.allNotifications.single().contentIntent
        val opened = shadowOf(press).savedIntent
        assertEquals("moon", opened.getStringExtra(AndroidReminders.EXTRA_CHANNEL))
        assertEquals(screen, opened.component)
    }

    @Test
    fun a_reminder_the_phone_slept_through_is_dropped_unsaid() {
        reminders.replace(moon, listOf(crescent, fullMoon))
        // The phone was off at sunset and comes on the next morning: "tonight" is no longer true.
        now = crescent.at + 14.hours
        reminders.ring()
        assertEquals(emptyList(), said())
        assertEquals(listOf(fullMoon), reminders.pending())
        // Two hours late is still said.
        now = fullMoon.at + 2.hours
        reminders.ring()
        assertEquals(listOf(fullMoon.title to fullMoon.text), said())
    }

    @Test
    fun with_nothing_to_come_no_alarm_stays() {
        reminders.replace(moon, listOf(crescent))
        reminders.replace(moon, emptyList())
        assertNull(alarmAt())
        assertEquals(emptyList(), reminders.pending())
    }

    @Test
    fun one_kind_is_replaced_without_touching_another() {
        val live = ReminderChannel("live", "بدء البث", "تذكير قبل أن يبدأ البث")
        val soon = Reminder("live-1", now + 1.days, "يبدأ البث بعد قليل", "")
        reminders.replace(moon, listOf(crescent))
        reminders.replace(live, listOf(soon))
        assertEquals(listOf(soon, crescent), reminders.pending())
        reminders.replace(moon, emptyList())
        assertEquals(listOf(soon), reminders.pending())
        assertEquals(soon.at, alarmAt())
    }

    @Test
    fun a_kind_is_a_silent_line_unless_it_is_one_that_is_heard() {
        val daily = ReminderChannel("daily", "تلاوة اليوم", "إشعار في وقت كل تلاوة اخترت لها إشعارًا", heard = true)
        val dawn = Reminder("daily-fajr", crescent.at, "تلاوة الفجر", "الحزب ٣")
        reminders.replace(moon, listOf(crescent))
        reminders.replace(daily, listOf(dawn))
        now = crescent.at
        reminders.ring()
        assertEquals(NotificationManager.IMPORTANCE_LOW, manager.getNotificationChannel("moon").importance)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, manager.getNotificationChannel("daily").importance)
    }

    @Test
    fun a_person_who_turned_notifications_off_is_shown_nothing() {
        shown.setNotificationsEnabled(false)
        reminders.replace(moon, listOf(crescent))
        now = crescent.at
        reminders.ring()
        assertEquals(emptyList(), said())
        assertEquals(emptyList(), reminders.pending())
    }

    @Test
    fun after_a_restart_the_alarm_is_set_again_from_what_was_kept() {
        // The receiver reads the phone's own clock, so these two are set from it.
        val real = Clock.System.now()
        val first = crescent.copy(at = real + 10.days)
        val second = fullMoon.copy(at = real + 24.days)
        AndroidReminders(app).replace(moon, listOf(first, second))
        assertEquals(first.at.toEpochMilliseconds(), alarmAt()?.toEpochMilliseconds())

        // Android forgets every alarm when the phone restarts, and tells the app that it has started.
        val realAlarms = app.getSystemService(AlarmManager::class.java)
        alarms.scheduledAlarms.toList().mapNotNull { it.operation }.forEach { realAlarms.cancel(it) }
        assertNull(alarmAt())
        ReminderReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertEquals(first.at.toEpochMilliseconds(), alarmAt()?.toEpochMilliseconds())
        assertEquals(emptyList(), said(), "and nothing is said early")
    }
}
