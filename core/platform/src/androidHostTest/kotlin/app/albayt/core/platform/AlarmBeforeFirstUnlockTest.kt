package app.albayt.core.platform

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.UserManager
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The alarm before the phone's first unlock after a restart (ADR 0064): where what it needs is kept, how what a
 * version before kept is brought there, and how the app's own process and the alarm's stay one about the alarm.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlarmBeforeFirstUnlockTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val phone = app.getSystemService(AlarmManager::class.java)
    private val set = shadowOf(phone)
    private val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val user = shadowOf(app.getSystemService(UserManager::class.java))

    private val daily = ReminderChannel("daily", "تلاوة اليوم", "إشعار في وقت كل تلاوة اخترت لها إشعارًا", heard = true)
    private val words = AlarmWords(
        name = "منبّه التلاوة",
        about = "يرنّ في وقت كل تلاوة اخترت لها منبّهًا",
        read = "اقرأ الآن",
        later = "بعد عشر دقائق",
        notNow = "ليس الآن",
        quiet = daily,
    )

    /** The phone's own clock, to the millisecond: an alarm is kept to the millisecond. */
    private val real = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
    private val dawn = AlarmCall(
        id = "dawn-1",
        at = real + 2.days,
        title = "تلاوة الفجر",
        text = "الحزب ٣ ، البقرة ، من الصفحة ٢٢",
        time = "٥:١٢ ص",
        look = "Dawn",
    )

    /** Where the phone reads before it is unlocked, and where it reads only after. */
    private val beforeUnlock = File(app.createDeviceProtectedStorageContext().filesDir, "alarms.json")
    private val afterUnlock = File(app.dataDir, "shared_prefs/alarms.xml")

    @Before
    fun the_phone_lets_the_app_ring_at_the_minute() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After
    fun nothing_is_left_ringing() {
        user.setUserUnlocked(true)
        AndroidAlarms(app).stop()
    }

    private fun nextAt(): Long? = set.peekNextScheduledAlarm()?.triggerAtMs

    /** Android forgets every alarm when the phone restarts. */
    private fun restart() {
        set.scheduledAlarms.toList().mapNotNull { it.operation }.forEach { phone.cancel(it) }
        assertNull(nextAt())
    }

    /** What a version before ADR 0064 kept, as it wrote it. */
    private fun keptByAnOlderVersion(call: AlarmCall) {
        val item = JSONObject()
            .put("id", call.id).put("at", call.at.toEpochMilliseconds())
            .put("title", call.title).put("text", call.text).put("time", call.time).put("look", call.look)
            .put("callName", call.name).put("what", call.what).put("where", call.where).put("canWait", call.canWait)
        val said = JSONObject()
            .put("name", words.name).put("about", words.about)
            .put("read", words.read).put("later", words.later).put("notNow", words.notNow)
            .put("quietId", daily.id).put("quietName", daily.name).put("quietAbout", daily.about)
            .put("quietHeard", daily.heard)
        val done = app.getSharedPreferences("alarms", Context.MODE_PRIVATE).edit()
            .putString("words", said.toString())
            .putString("items", JSONArray().put(item).toString())
            .commit()
        assertTrue(done)
        assertTrue(afterUnlock.exists(), "the older version's file is where the test believes it is")
    }

    @Test
    fun what_the_alarm_needs_is_kept_where_the_phone_reads_before_it_is_unlocked() {
        AndroidAlarms(app).replace(words, listOf(dawn))

        assertTrue(beforeUnlock.exists())
        assertFalse(afterUnlock.exists(), "and nothing of it among what waits for the unlock")
        assertEquals(listOf(dawn), AndroidAlarms(app).pending(), "read back as it was written")
    }

    @Test
    fun a_restarted_phone_that_is_still_locked_sets_the_alarm_again() {
        AndroidAlarms(app).replace(words, listOf(dawn))
        restart()
        user.setUserUnlocked(false)

        AlarmReceiver().onReceive(app, Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED))

        assertEquals(dawn.at.toEpochMilliseconds(), nextAt())
    }

    @Test
    fun it_rings_on_a_phone_that_is_still_locked_and_its_answers_are_there() {
        val due = dawn.copy(at = real + 1.minutes)
        AndroidAlarms(app) { real }.replace(words, listOf(due))
        user.setUserUnlocked(false)

        AndroidAlarms(app) { real + 1.minutes }.ring()

        val ringing = assertNotNull(shown.getNotification(AndroidAlarms.RINGING_ID))
        assertEquals(listOf(words.read, words.later, words.notNow), ringing.actions.map { it.title.toString() })
        assertNotNull(ringing.fullScreenIntent, "the page over the locked screen")
    }

    @Test
    fun the_receiver_and_the_alarms_page_may_run_before_the_unlock_in_the_alarms_own_process() {
        val receiver = app.packageManager.getReceiverInfo(
            ComponentName(app, AlarmReceiver::class.java),
            PackageManager.MATCH_DIRECT_BOOT_AWARE or PackageManager.MATCH_DIRECT_BOOT_UNAWARE,
        )
        assertTrue(receiver.directBootAware)
        assertTrue(receiver.processName.endsWith(ALARM_PROCESS), receiver.processName)
    }

    @Test
    fun what_an_older_version_kept_is_brought_once_and_taken_from_where_it_was() {
        keptByAnOlderVersion(dawn)

        // The update itself is told to the receiver, which sets the alarm again.
        AlarmReceiver().onReceive(app, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))

        assertEquals(dawn.at.toEpochMilliseconds(), nextAt())
        assertEquals(listOf(dawn), AndroidAlarms(app).pending())
        assertFalse(afterUnlock.exists())
        assertTrue(beforeUnlock.exists())
    }

    @Test
    fun on_a_locked_phone_the_older_versions_alarms_wait_and_are_brought_at_the_unlock() {
        keptByAnOlderVersion(dawn)
        user.setUserUnlocked(false)

        // Locked, the old file cannot be read: nothing is set, and nothing is lost.
        AlarmReceiver().onReceive(app, Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED))
        assertNull(nextAt())
        assertTrue(afterUnlock.exists())

        // The phone tells of its start again once it is unlocked.
        user.setUserUnlocked(true)
        AlarmReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertEquals(dawn.at.toEpochMilliseconds(), nextAt(), "in the place of what the locked phone wrote meanwhile")
        assertEquals(listOf(dawn), AndroidAlarms(app).pending())
        assertFalse(afterUnlock.exists())
    }

    @Test
    fun a_file_that_cannot_be_read_is_no_alarm_and_the_next_one_set_is_kept() {
        beforeUnlock.parentFile?.mkdirs()
        beforeUnlock.writeText("{ \"items\": [ { \"id\": ")

        val alarms = AndroidAlarms(app)
        assertEquals(emptyList(), alarms.pending())
        alarms.ring()
        assertNull(shown.getNotification(AndroidAlarms.RINGING_ID))

        alarms.replace(words, listOf(dawn))
        assertEquals(listOf(dawn), AndroidAlarms(app).pending())
    }

    @Test
    fun the_apps_own_process_sets_the_alarm_and_the_alarms_process_rings_it() {
        val due = dawn.copy(at = real + 1.minutes)
        val inTheApp = AndroidAlarms(app, afar = true) { real }
        inTheApp.replace(words, listOf(due))
        val ofTheAlarm = AndroidAlarms(app) { real + 1.minutes }

        ofTheAlarm.ring()

        assertEquals(due, ofTheAlarm.ringing.value)
        assertNull(inTheApp.ringing.value, "the app's own process has no alarm of its own to show")
    }

    @Test
    fun an_answer_given_in_the_app_is_carried_out_by_the_alarms_process() {
        val due = dawn.copy(at = real + 1.minutes)
        val inTheApp = AndroidAlarms(app, afar = true) { real }
        inTheApp.replace(words, listOf(due))
        val ofTheAlarm = AndroidAlarms(app) { real + 1.minutes }
        ofTheAlarm.ring()
        shadowOf(app).clearBroadcastIntents()

        // «اقرأ الآن» opened the app, which makes the alarm quiet.
        inTheApp.stop()

        assertNull(shown.getNotification(AndroidAlarms.RINGING_ID), "the sound stops at once")
        val handed = shadowOf(app).broadcastIntents.single()
        assertEquals(AndroidAlarms.STOP, handed.action)
        assertEquals(ComponentName(app, AlarmReceiver::class.java), handed.component)
        // The alarm's process hears it, and its page closes.
        AlarmReceiver().onReceive(app, handed)
        assertNull(ofTheAlarm.ringing.value)
    }

    @Test
    fun later_asked_in_the_app_rings_once_more_after_ten_minutes() {
        val due = dawn.copy(at = real + 1.minutes)
        val inTheApp = AndroidAlarms(app, afar = true) { real }
        inTheApp.replace(words, listOf(due))
        AndroidAlarms(app) { real + 1.minutes }.ring()
        shadowOf(app).clearBroadcastIntents()

        inTheApp.later()

        val handed = shadowOf(app).broadcastIntents.single()
        assertEquals(AndroidAlarms.LATER, handed.action)
        AlarmReceiver().onReceive(app, handed)
        val again = assertNotNull(nextAt())
        val wait = Instant.fromEpochMilliseconds(again) - Clock.System.now()
        assertTrue(wait > 9.minutes && wait <= 10.minutes, "rings again in $wait")
    }

    @Test
    fun the_alarms_page_is_drawn_at_the_size_of_text_the_app_last_said() {
        assertEquals(1f, RingingAlarm(app).textScale, "until the app has said it")

        AndroidAlarms(app, afar = true).pageTextScale(1.3f)

        assertEquals(1.3f, RingingAlarm(app).textScale)
        // And setting the alarms does not forget it.
        AndroidAlarms(app, afar = true).replace(words, listOf(dawn))
        assertEquals(1.3f, RingingAlarm(app).textScale)
    }
}
