package app.albayt.core.platform

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import org.json.JSONObject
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
    fun kept_reminders_that_do_not_read_never_end_the_alarm_and_the_others_are_still_said() {
        reminders.replace(moon, listOf(crescent, fullMoon))
        val file = app.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val whole = JSONObject(file.getString("moon", null).orEmpty())
        // Half a file, a file of another shape, a value that is no text, and one reminder with nothing in it.
        whole.getJSONArray("items").put(JSONObject()).put("half")
        file.edit().putString("moon", whole.toString()).putString("cut", "{\"name\":\"half").putString("other", "{}")
            .putInt("number", 1).commit()

        assertEquals(listOf(crescent, fullMoon), reminders.pending())
        now = crescent.at
        reminders.ring()
        assertEquals(listOf(crescent.title to crescent.text), said())
        assertEquals(fullMoon.at, alarmAt())
        assertEquals(setOf("moon"), file.all.keys, "what does not read is taken away, and set anew by the app")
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
    fun a_kind_with_an_action_shows_one_reminder_at_a_time_with_its_press_and_can_be_taken_away() {
        val daily = ReminderChannel("daily", "تلاوة اليوم", "في وقت كل تلاوة", action = "اقرأ الآن", oneAtATime = true)
        val dawn = Reminder("daily-fajr", crescent.at, "تلاوة اليوم ، الفجر", "الحزب ٣")
        val morning = Reminder("daily-morning", crescent.at + 2.hours, "تلاوة اليوم ، الصباح", "الحزب ٣")
        reminders.replace(daily, listOf(dawn, morning))
        reminders.replace(moon, listOf(fullMoon))
        now = dawn.at
        reminders.ring()
        val first = shown.allNotifications.single()
        assertEquals(listOf("اقرأ الآن"), first.actions.map { it.title.toString() })

        // The next takes the place of the one before it.
        now = morning.at
        reminders.ring()
        assertEquals(listOf("تلاوة اليوم ، الصباح" to "الحزب ٣"), said())

        // A kind with no action has none, and stands beside it.
        now = fullMoon.at
        reminders.ring()
        assertEquals(2, shown.allNotifications.size)
        assertNull(
            shown.allNotifications.first { it.extras.getString(Notification.EXTRA_TITLE) == "الليلة بدر" }.actions,
        )

        reminders.dismiss("daily")
        assertEquals(listOf("الليلة بدر" to "أشرق القمر ٤:٥٥ م من الشمال الشرقي."), said())
    }

    @Test
    fun a_reminder_that_is_true_until_a_moment_leaves_at_it_and_is_not_said_after_it() {
        val daily = ReminderChannel("daily", "تلاوة اليوم", "في وقت كل تلاوة", oneAtATime = true)
        val dawn = Reminder("daily-fajr", crescent.at, "تلاوة اليوم ، الفجر", "الحزب ٣", until = crescent.at + 2.hours)
        reminders.replace(daily, listOf(dawn))
        assertEquals(listOf(dawn), reminders.pending(), "kept with its end")

        // Ten minutes late: said, and the phone takes it away at the next recitation's time.
        now = dawn.at + 10.minutes
        reminders.ring()
        assertEquals((2.hours - 10.minutes).inWholeMilliseconds, shown.allNotifications.single().timeoutAfter)

        // Found after its end (the phone was off through it): not said at all.
        manager.cancelAll()
        val morning = dawn.copy(id = "daily-morning", at = dawn.at + 3.hours, until = dawn.at + 4.hours)
        reminders.replace(daily, listOf(morning))
        now = morning.at + 1.hours
        reminders.ring()
        assertEquals(emptyList(), said())
        assertEquals(emptyList(), reminders.pending())

        // One with no end stays until it is pressed or swiped.
        reminders.replace(moon, listOf(fullMoon))
        now = fullMoon.at
        reminders.ring()
        assertEquals(0L, shown.allNotifications.single().timeoutAfter)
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
