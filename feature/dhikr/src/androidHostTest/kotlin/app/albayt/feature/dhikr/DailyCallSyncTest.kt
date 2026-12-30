package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyRules
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The daily reading's calls as the phone is given them (ADR 0062): nothing before the beginning, a month of quiet
 * notifications after it, an alarm for the recitation that asks for one, and all of it again at every change. The
 * words are the app's own, read from its resources as a phone reads them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyCallSyncTest {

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
            assertEquals("تلاوة الفجر", first.title)
            assertEquals("الحزب ١ ، البقرة ، من الصفحة ١", first.text)
            assertEquals(listOf("تلاوة الفجر", "تلاوة الصباح", "تلاوة المساء"), phone.said.take(3).map { it.title })
            assertEquals(phone.said.map { it.id }.toSet().size, phone.said.size, "each has its own id")
            assertEquals("تلاوة اليوم", phone.reminders.channel?.name)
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
        assertEquals(listOf("تلاوة الفجر", "٦:١٠ ص", "Dawn"), listOf(ring.title, ring.time, ring.look))
        assertEquals("الحزب ١ ، البقرة ، من الصفحة ١", ring.text)
        val answers = phone.alarms.words?.let { listOf(it.read, it.later, it.notNow) }
        assertEquals(listOf("اقرأ الآن", "بعد عشر دقائق", "ليس الآن"), answers)
        assertTrue(phone.said.none { it.title == "تلاوة الفجر" })
        assertEquals(2 * DailyReading.DAYS_AHEAD, phone.said.size)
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
        assertTrue(phone.said.all { it.title == "تلاوة المساء" })
    }
}
