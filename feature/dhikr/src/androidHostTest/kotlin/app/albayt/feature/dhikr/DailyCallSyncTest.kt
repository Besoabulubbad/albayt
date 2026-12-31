package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyRules
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.speak
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The daily reading's calls as the phone is given them (ADR 0062): nothing before the beginning, a month of quiet
 * notifications after it, an alarm for the recitation that asks for one, and all of it again at every change. The
 * words are the app's own, read from its resources as a phone reads them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyCallSyncTest {

    /** The language the app is in, as it says it before its first word. */
    @Before
    fun theAppInArabic() = speak(AppLanguage.Arabic)

    private class Phone(val reminders: KeptReminders = KeptReminders(), val alarms: KeptAlarms = KeptAlarms()) {
        val said get() = reminders.kept[DailyCallSync.DAILY].orEmpty()
    }

    private fun TestScope.keep(kit: DailyKit, phone: Phone) {
        val sync = DailyCallSync(kit.reading, phone.reminders, phone.alarms, kit.phone)
        backgroundScope.launch { sync.keep() }
        runCurrent()
    }

    @Test
    fun nothing_calls_before_the_person_has_begun() = runAppTest { dispatchers ->
        val phone = Phone()
        keep(DailyKit(dispatchers), phone)
        assertEquals(emptyList(), phone.said)
        assertEquals(emptyList(), phone.alarms.calls)
    }

    @Test
    fun from_the_beginning_a_month_of_quiet_calls_is_set_each_naming_the_hizb_and_the_page() =
        runAppTest { dispatchers ->
            val kit = DailyKit(dispatchers)
            val phone = Phone()
            keep(kit, phone)
            kit.reading.begin()
            runCurrent()

            assertEquals(3 * DailyReading.DAYS_AHEAD, phone.said.size)
            val first = phone.said.first()
            assertEquals(dailyAt(6, 10), first.at)
            assertEquals("تلاوة اليوم ، الفجر", first.title)
            assertEquals("الحزب ١ ، البقرة ، من الصفحة ١", first.text)
            assertEquals(
                listOf("تلاوة اليوم ، الفجر", "تلاوة اليوم ، الصباح", "تلاوة اليوم ، المساء"),
                phone.said.take(3).map { it.title },
            )
            assertEquals(phone.said.map { it.id }.toSet().size, phone.said.size, "each has its own id")
            // Each leaves the phone at the next recitation's time (T6).
            assertEquals(listOf(dailyAt(7, 56), dailyAt(17, 50)), phone.said.take(2).map { it.until })
            val kind = assertNotNull(phone.reminders.channel)
            assertEquals("تلاوة اليوم", kind.name)
            // T6: one line at a time, heard, with «اقرأ الآن» under it.
            assertEquals(listOf<Any?>("اقرأ الآن", true, true), listOf(kind.action, kind.oneAtATime, kind.heard))
            assertEquals(emptyList(), phone.alarms.calls, "none asked for an alarm")
        }

    @Test
    fun a_recitation_that_asks_for_an_alarm_rings_and_is_not_said_twice() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val phone = Phone()
        keep(kit, phone)
        kit.reading.begin()
        val dawn = kit.store.kept.first().times.first { it.id == DailyRules.DAWN }
        kit.reading.change(dawn.copy(call = DailyCall.Alarm))
        runCurrent()

        assertEquals(DailyReading.DAYS_AHEAD, phone.alarms.calls.size)
        val ring = phone.alarms.calls.first()
        assertEquals(dailyAt(6, 10), ring.at)
        assertEquals(listOf("تلاوة اليوم ، الفجر ، ٦:١٠ ص", "٦:١٠ ص", "Dawn"), listOf(ring.title, ring.time, ring.look))
        assertEquals("الحزب ١ ، البقرة ، من الصفحة ١", ring.text)
        // The page's own words, apart.
        assertEquals(listOf("الفجر", "الحزب ١", "البقرة ، من الصفحة ١"), listOf(ring.name, ring.what, ring.where))
        assertTrue(ring.canWait)
        val answers = phone.alarms.words?.let { listOf(it.read, it.later, it.notNow) }
        assertEquals(listOf("اقرأ الآن", "بعد عشر دقائق", "ليس الآن"), answers)
        assertTrue(phone.said.none { it.title == "تلاوة اليوم ، الفجر" })
        assertEquals(2 * DailyReading.DAYS_AHEAD, phone.said.size)

        // «بعد عشر دقائق» turned off: every alarm to come has two answers.
        kit.reading.snooze(false)
        runCurrent()
        assertTrue(phone.alarms.calls.none { it.canWait })
    }

    @Test
    fun a_recitation_the_person_added_is_named_by_its_time() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val phone = Phone()
        keep(kit, phone)
        kit.reading.begin()
        val added = assertNotNull(kit.reading.add(22 * 60))
        runCurrent()
        assertEquals("تلاوة اليوم ، تلاوة ١٠:٠٠ م", phone.said.first { it.at == dailyAt(22) }.title)

        kit.reading.change(added.copy(call = DailyCall.Alarm))
        runCurrent()
        val ring = phone.alarms.calls.first()
        assertEquals(listOf("تلاوة اليوم ، ١٠:٠٠ م", "تلاوة ١٠:٠٠ م", "Own"), listOf(ring.title, ring.name, ring.look))
    }

    @Test
    fun the_line_that_called_goes_when_the_person_reads_on_and_stays_for_any_other_change() =
        runAppTest { dispatchers ->
            val kit = DailyKit(dispatchers)
            val phone = Phone()
            keep(kit, phone)
            kit.reading.begin()
            kit.reading.snooze(false)
            runCurrent()
            assertEquals(emptyList(), phone.reminders.dismissed, "a setting moved no place")

            kit.reading.shown(1)
            kit.reading.shown(2)
            runCurrent()
            assertTrue(phone.reminders.dismissed.isNotEmpty())
            assertTrue(phone.reminders.dismissed.all { it == DailyCallSync.DAILY })
        }

    @Test
    fun a_calls_press_opens_the_mushaf_at_the_place_over_the_readings_page_and_the_line_leaves() =
        runAppTest { dispatchers ->
            val kit = DailyKit(dispatchers)
            val phone = Phone()
            val sync = DailyCallSync(kit.reading, phone.reminders, phone.alarms, kit.phone)
            kit.reading.begin()
            kit.reading.shown(1)
            kit.reading.shown(2)
            val mushaf = MushafKey(page = 2, daily = true)

            assertEquals(listOf(DailyReadingKey, mushaf), sync.read(top = HomeKey))
            assertEquals(listOf<AppNavKey>(mushaf), sync.read(top = DailyReadingKey), "the page is there already")
            assertEquals(emptyList(), sync.read(top = mushaf), "the person is reading already")
            assertEquals(List(3) { DailyCallSync.DAILY }, phone.reminders.dismissed)
        }

    @Test
    fun a_phone_with_no_alarm_of_the_apps_is_notified_instead() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val phone = Phone(alarms = KeptAlarms(supported = false))
        keep(kit, phone)
        kit.reading.begin()
        val dawn = kit.store.kept.first().times.first { it.id == DailyRules.DAWN }
        kit.reading.change(dawn.copy(call = DailyCall.Alarm))
        runCurrent()
        assertEquals(3 * DailyReading.DAYS_AHEAD, phone.said.size)
        assertEquals(emptyList(), phone.alarms.calls)
    }

    @Test
    fun a_hizb_read_takes_todays_call_off_and_the_rest_name_the_next() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers, now = dailyAt(6, 30))
        val phone = Phone()
        keep(kit, phone)
        kit.reading.begin()
        runCurrent()
        // 06:30: the dawn's call of today has passed; the morning's and the evening's are to come.
        assertEquals(listOf(dailyAt(7, 56), dailyAt(17, 50)), phone.said.take(2).map { it.at })

        kit.reading.finish()
        runCurrent()
        // The hizb read at 06:30 ticks the dawn; the morning still calls, for the second hizb.
        assertEquals(dailyAt(7, 56), phone.said.first().at)
        assertEquals("الحزب ٢ ، البقرة ، من الصفحة ١١", phone.said.first().text)

        kit.phone.now = dailyAt(8)
        kit.reading.finish()
        runCurrent()
        assertEquals(dailyAt(17, 50), phone.said.first().at, "the morning was read: only the evening is left today")
        assertEquals("الحزب ٣ ، البقرة ، من الصفحة ٢١", phone.said.first().text)
    }

    @Test
    fun a_recitation_turned_off_or_told_not_to_call_is_not_set() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val phone = Phone()
        keep(kit, phone)
        kit.reading.begin()
        val times = kit.store.kept.first().times
        kit.reading.change(times.first { it.id == DailyRules.DAWN }.copy(on = false))
        kit.reading.change(times.first { it.id == DailyRules.MORNING }.copy(call = DailyCall.None))
        runCurrent()
        assertEquals(DailyReading.DAYS_AHEAD, phone.said.size)
        assertTrue(phone.said.all { it.title == "تلاوة اليوم ، المساء" })
    }
}
