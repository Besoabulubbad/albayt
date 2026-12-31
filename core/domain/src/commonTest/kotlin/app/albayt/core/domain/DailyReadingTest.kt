package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SunTimesRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Place
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.SunDay
import app.albayt.core.model.Surah
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * «تلاوة اليوم» (ADR 0062; docs/specs/screens/daily-reading.md, "The rules"): the times the sun gives and the ones a
 * person sets, the place across every hizb's end and the Mushaf's, today's ticks, and the month of calls.
 *
 * The Mushaf here has sixty hizbs of ten pages and nine by turns: an odd hizb's last page is the next one's first
 * (two hizbs meet on it), an even one ends at a page's end.
 */
class DailyReadingTest {

    private val zone = TimeZone.of("Asia/Amman")
    private val day = LocalDate(2027, 1, 10)

    private fun at(hour: Int, minute: Int = 0, date: LocalDate = day): Instant =
        LocalDateTime(date.year, date.month, date.day, hour, minute).toInstant(zone)

    private class Phone(var now: Instant, override val timeZone: TimeZone) : AppClock {
        override fun now(): Instant = now
    }

    private class Prefs(vararg kept: Pair<String, String>) : PreferencesRepository {
        val values = MutableStateFlow(kept.toMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }

    private val jordan = Country("JO", "الأردن", "Jordan")
    private val amman = City(250441, "عمّان", "Amman", true, jordan, null, Place(31.955, 35.945), "Asia/Amman")

    private val cities = object : CityRepository {
        override suspend fun search(query: String, limit: Int): List<City> = emptyList()
        override suspend fun largest(timeZone: String?, limit: Int): List<City> = emptyList()
        override suspend fun nearest(latitude: Double, longitude: Double): City = amman
        override suspend fun byId(id: Long): City? = amman.takeIf { it.id == id }
    }

    /** The sun rises a minute later each day from 07:36 and sets at 17:50; the dawn's first light is at 06:10. */
    private val sun = SunTimesRepository { _, date, _ ->
        val later = (date.toEpochDays() - day.toEpochDays()).toInt()
        sunDay(date, dawn = at(6, 10, date), rise = at(7, 36, date) + later.minutes, set = at(17, 50, date))
    }

    private fun sunDay(date: LocalDate, dawn: Instant?, rise: Instant?, set: Instant?) = SunDay(
        date = date,
        sunrise = rise?.let { HorizonEvent(it, 0.0) },
        sunset = set?.let { HorizonEvent(it, 0.0) },
        noon = null,
        civilDawn = null,
        civilDusk = null,
        nauticalDawn = null,
        nauticalDusk = null,
        astronomicalDawn = dawn,
        astronomicalDusk = null,
    )

    // Hizbs in pairs of eighteen pages: the odd one has ten and ends on the page the even one begins on, which
    // has nine and ends with its page.
    private fun first(hizb: Int) = 1 + (hizb - 1) / 2 * 18 + (hizb - 1) % 2 * 9
    private fun last(hizb: Int) = first(hizb) + if (hizb % 2 == 1) 9 else 8

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey): AppResult<Ayah> = error("unused")
        override suspend fun surahs() = AppResult.Success(
            listOf(
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
                Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
            ),
        )

        // A hizb's first ayah is (hizb * 2 - 1) and its last (hizb * 2), in surah 2 up to hizb 5 and in surah 3 after.
        override suspend fun position(key: AyahKey): AppResult<AyahPosition> {
            val hizb = (key.ayah + 1) / 2
            val page = if (key.ayah % 2 == 1) first(hizb) else last(hizb)
            return AppResult.Success(AyahPosition(key, page, 1, hizb, 1, false))
        }
    }

    private var unreadable = false

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
        override suspend fun hizbs(): AppResult<List<Hizb>> = if (unreadable) {
            AppResult.Failure(AppError.Unexpected())
        } else {
            AppResult.Success(
                (1..60).map { n ->
                    val surah = if (n <= 5) 2 else 3
                    val start = AyahKey(surah, n * 2 - 1)
                    Hizb(n, (n + 1) / 2, start, AyahKey(surah, n * 2), listOf(start))
                },
            )
        }
    }

    private class Kit(val reading: DailyReading, val prefs: Prefs, val phone: Phone, val store: DailyReadingStore) {
        suspend fun day(): DailyDay = (reading.day.first() as AppResult.Success).value
        suspend fun kept(): DailyKept = store.kept.first()
    }

    private fun TestScope.kit(city: Boolean = true, now: Instant = at(4), vararg kept: Pair<String, String>): Kit {
        val prefs = Prefs(*kept)
        if (city) prefs.values.value += "moon.city" to amman.id.toString()
        val phone = Phone(now, zone)
        val store = DailyReadingStore(prefs)
        val dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))
        val city = CityChoice(prefs, cities, phone)
        val reading = DailyReading(store, DailyHizbs(quran, content), sun, city, phone, dispatchers)
        return Kit(reading, prefs, phone, store)
    }

    // ---- The times

    @Test
    fun three_recitations_stand_from_the_start_at_the_sun_s_times_with_a_notification() = runTest {
        val day = kit().day()
        assertFalse(day.begun)
        assertEquals(listOf(DailyKind.Dawn, DailyKind.Morning, DailyKind.Evening), day.sittings.map { it.time.kind })
        // The first light; twenty minutes after sunrise; sunset.
        assertEquals(listOf(6 * 60 + 10, 7 * 60 + 56, 17 * 60 + 50), day.sittings.map { it.minute })
        assertEquals(listOf(at(6, 10), at(7, 56), at(17, 50)), day.sittings.map { it.at })
        assertTrue(day.sittings.all { it.bySun && it.time.on && it.time.call == DailyCall.Notice && !it.read })
        assertTrue(day.hasCity)
    }

    @Test
    fun with_no_city_three_fixed_times_stand_and_none_is_the_sun_s() = runTest {
        val day = kit(city = false).day()
        assertEquals(listOf(5 * 60, 7 * 60, 18 * 60), day.sittings.map { it.minute })
        assertTrue(day.sittings.none { it.bySun })
        assertFalse(day.hasCity)
    }

    @Test
    fun a_night_with_no_first_light_has_its_dawn_ninety_minutes_before_sunrise() {
        val minutes = DailyRules.sunMinutes(sunDay(day, dawn = null, rise = at(4, 40), set = at(21, 55)), day, zone)
        assertEquals(SunMinutes(dawn = 3 * 60 + 10, morning = 5 * 60, evening = 21 * 60 + 55), minutes)
    }

    @Test
    fun a_day_the_sun_gives_nothing_keeps_the_fixed_times_and_a_moment_of_another_day_is_not_this_day_s() {
        val none = DailyRules.sunMinutes(sunDay(day, dawn = null, rise = null, set = null), day, zone)
        assertEquals(SunMinutes(null, null, null), none)
        assertEquals(5 * 60, DailyRules.minute(DailyRules.standing[0], none))
        assertFalse(DailyRules.bySun(DailyRules.standing[0], none))
        // A sunrise so early that ninety minutes before it is yesterday: no dawn is given for today.
        val early = DailyRules.sunMinutes(sunDay(day, dawn = null, rise = at(1, 0), set = at(23, 0)), day, zone)
        assertNull(early.dawn)
        assertEquals(80, early.morning)
    }

    @Test
    fun a_time_set_by_hand_stays_until_it_is_returned_to_the_sun_s() = runTest {
        val kit = kit()
        val dawn = kit.day().sittings.first().time
        kit.reading.change(dawn.copy(own = 4 * 60 + 45, call = DailyCall.Alarm))
        var first = kit.day().sittings.first()
        assertEquals(4 * 60 + 45, first.minute)
        assertFalse(first.bySun)
        assertEquals(DailyCall.Alarm, first.time.call)
        kit.reading.change(first.time.copy(own = null))
        first = kit.day().sittings.first()
        assertEquals(6 * 60 + 10, first.minute)
        assertTrue(first.bySun)
    }

    @Test
    fun the_day_s_recitations_stand_in_the_order_of_their_times() = runTest {
        val kit = kit()
        // المساء moved to before dawn by hand: it is the day's first.
        kit.reading.change(kit.day().sittings.last().time.copy(own = 3 * 60))
        val order = kit.day().sittings.map { it.time.kind }
        assertEquals(listOf(DailyKind.Evening, DailyKind.Dawn, DailyKind.Morning), order)
    }

    @Test
    fun times_are_added_up_to_six_and_only_an_added_one_is_deleted() = runTest {
        val kit = kit()
        val added = (1..4).map { kit.reading.add(21 * 60 + it) }
        assertEquals(listOf("own1", "own2", "own3", null), added.map { it?.id })
        assertEquals(6, kit.day().sittings.size)
        assertFalse(kit.day().mayAdd)
        kit.reading.remove("own2")
        kit.reading.remove(DailyRules.DAWN)
        assertEquals(listOf("dawn", "morning", "evening", "own1", "own3"), kit.kept().times.map { it.id })
        // The freed name is given again.
        assertEquals("own2", kit.reading.add()?.id)
    }

    // ---- What is kept

    @Test
    fun what_is_kept_is_read_back_as_it_was_written() = runTest {
        val kit = kit()
        val morning = DailyTime(DailyRules.MORNING, DailyKind.Morning, on = false, call = DailyCall.Alarm, own = 400)
        kit.reading.change(morning)
        kit.reading.add(1300)
        kit.reading.startFrom(7)
        kit.reading.shown(first(7) + 2)
        val again = DailyReadingStore(kit.prefs).kept.first()
        assertEquals(kit.kept(), again)
        assertEquals(DailyPlace(7, first(7) + 2), again.place)
        assertTrue(again.begun)
        assertEquals(
            mapOf(
                "daily.begun" to "1",
                "daily.times" to "dawn,Dawn,1,Notice,-;morning,Morning,0,Alarm,400;" +
                    "evening,Evening,1,Notice,-;own1,Own,1,Notice,1300",
                "daily.place" to "7,${first(7) + 2}",
            ),
            kit.prefs.values.value.filterKeys { it.startsWith("daily.") },
        )
    }

    @Test
    fun what_cannot_be_read_gives_way_to_the_three_that_stand_and_never_loses_one_of_them() = runTest {
        val prefs = Prefs(
            "daily.times" to "morning,Morning,1,Alarm,-;x,Own,1,Notice,-;,Own,1,Notice,5;own1,Own,1,Loud,5;nonsense",
            "daily.place" to "61,3",
            "daily.done" to "3,abc;;4,1000",
        )
        val kept = DailyReadingStore(prefs).kept.first()
        assertEquals(listOf("dawn", "morning", "evening"), kept.times.map { it.id })
        assertEquals(DailyCall.Alarm, kept.times[1].call)
        assertEquals(DailyPlace(), kept.place)
        assertEquals(listOf(DailyDone(4, Instant.fromEpochMilliseconds(1000))), kept.done)
    }

    // ---- The place

    @Test
    fun the_furthest_page_stands_and_a_page_is_counted_when_it_is_turned() = runTest {
        val kit = kit()
        var day = kit.day()
        assertEquals(HizbSpan(1, 1, 10, "البقرة", AyahKey(2, 1), AyahKey(2, 2)), day.hizb)
        assertEquals(listOf(0, 1, 9), listOf(day.read, day.page, day.left))
        assertNull(kit.reading.shown(1))
        assertTrue(kit.kept().begun, "opening the Mushaf from the page is the beginning")
        kit.reading.shown(2)
        kit.reading.shown(3)
        // Going back to look changes nothing.
        kit.reading.shown(2)
        day = kit.day()
        assertEquals(listOf(2, 3, 7), listOf(day.read, day.page, day.left))
    }

    @Test
    fun a_page_elsewhere_in_the_mushaf_changes_nothing() = runTest {
        val kit = kit()
        kit.reading.shown(3)
        assertNull(kit.reading.shown(300))
        // The page after the hizb's last finishes it only when it is turned to from the last.
        assertNull(kit.reading.shown(11))
        assertEquals(DailyPlace(1, 3), kit.kept().place)
        assertEquals(emptyList(), kit.kept().done)
    }

    @Test
    fun turning_the_page_after_a_hizb_s_last_finishes_it_and_the_next_is_in_hand() = runTest {
        val kit = kit(now = at(6, 30))
        (1..10).forEach { kit.reading.shown(it) }
        assertEquals(0, kit.day().left)
        assertEquals(1, kit.reading.shown(11))
        // Hizb 1's last page is hizb 2's first: the page turned to is the second of hizb 2.
        assertEquals(DailyPlace(2, 11), kit.kept().place)
        assertEquals(listOf(1, 11), kit.day().let { listOf(it.read, it.page) })
        assertEquals(listOf(DailyDone(1, at(6, 30))), kit.kept().done)
        // Hizb 2 ends at a page's end: the page turned to is hizb 3's first, and none of it is read.
        (12..18).forEach { kit.reading.shown(it) }
        assertEquals(2, kit.reading.shown(19))
        assertEquals(DailyPlace(3, 19), kit.kept().place)
        assertEquals(0, kit.day().read)
    }

    @Test
    fun the_hizb_is_finished_by_its_button_and_after_the_sixtieth_comes_the_first() = runTest {
        val kit = kit()
        kit.reading.shown(10)
        assertEquals(1, kit.reading.finish())
        assertEquals(DailyPlace(2), kit.kept().place)
        assertEquals(listOf(2, 10, 0), kit.day().let { listOf(it.hizb.number, it.page, it.read) })
        kit.reading.startFrom(60)
        assertEquals("آل عمران", kit.day().hizb.surahName)
        kit.reading.shown(last(60))
        // The Mushaf has no page after its last: only the button finishes the sixtieth.
        assertNull(kit.reading.shown(last(60) + 1))
        assertEquals(60, kit.reading.finish())
        assertEquals(DailyPlace(1), kit.kept().place)
    }

    // ---- Today's ticks

    @Test
    fun each_hizb_ticks_the_recitation_it_was_read_at_or_the_next_one_free() {
        val times = listOf(at(6), at(8), at(18))
        fun ticked(vararg done: Instant) = DailyRules.ticked(times, done.toList())
        assertEquals(emptySet(), ticked())
        assertEquals(setOf(0), ticked(at(5)), "before all: the day's first")
        assertEquals(setOf(0), ticked(at(6, 30)))
        assertEquals(setOf(1), ticked(at(9)), "الفجر was not read, and is not ticked by a hizb of the morning")
        assertEquals(setOf(1, 2), ticked(at(9), at(9, 40)), "two at one sitting: the second ticks the next")
        assertEquals(setOf(0, 1, 2), ticked(at(5), at(7), at(7, 30)))
        assertEquals(setOf(2), ticked(at(20), at(21)), "one more than the day has ticks nothing")
    }

    @Test
    fun yesterday_s_hizbs_tick_nothing_today_and_are_dropped_with_the_first_of_today() = runTest {
        val kit = kit(now = at(19) - 1.days)
        kit.reading.shown(10)
        kit.reading.finish()
        assertEquals(listOf(false, false, true), kit.day().sittings.map { it.read })
        kit.phone.now = at(6, 30)
        kit.reading.startFrom(1)
        assertEquals(listOf(false, false, false), kit.day().sittings.map { it.read })
        assertEquals(1, kit.kept().done.size)
        kit.reading.finish()
        assertEquals(listOf(DailyDone(1, at(6, 30))), kit.kept().done)
        assertEquals(listOf(true, false, false), kit.day().sittings.map { it.read })
        assertEquals(at(7, 56), kit.day().next(at(6, 30))?.at)
    }

    @Test
    fun a_recitation_that_was_read_says_which_hizb_was_read_in_it() = runTest {
        val times = listOf(at(6), at(8), at(18))
        fun readIn(vararg done: DailyDone) = DailyRules.readIn(times, done.toList())
        assertEquals(emptyMap(), readIn())
        assertEquals(mapOf(1 to 7), readIn(DailyDone(7, at(9))))
        assertEquals(mapOf(1 to 7, 2 to 8), readIn(DailyDone(8, at(9, 40)), DailyDone(7, at(9))), "by their moments")

        val kit = kit(now = at(6, 30))
        kit.reading.shown(10)
        kit.reading.finish()
        kit.phone.now = at(8)
        kit.reading.finish()
        assertEquals(listOf(1, 2, null), kit.day().sittings.map { it.hizbRead })
    }

    // ---- What comes next, and what a reading belongs to

    @Test
    fun what_comes_next_is_todays_next_unread_recitation_and_after_the_last_tomorrows_first() = runTest {
        val kit = kit()
        val today = kit.day()
        val first = assertNotNull(today.upcoming(at(4)))
        assertEquals(at(6, 10), first.sitting.at)
        assertFalse(first.tomorrow)
        assertEquals(at(7, 56), today.upcoming(at(6, 10))?.sitting?.at, "one whose minute has come is not to come")
        assertEquals(at(17, 50), today.upcoming(at(12))?.sitting?.at)
        // After sunset: the first light of the day after, as that day's sun gives it.
        val late = assertNotNull(today.upcoming(at(19)))
        assertEquals(DailyKind.Dawn, late.sitting.time.kind)
        assertTrue(late.tomorrow)
        assertEquals(at(6, 10, day.plus(DatePeriod(days = 1))), late.sitting.at)

        // One that is off is passed over, today and tomorrow.
        kit.reading.change(DailyRules.DAWN) { it.copy(on = false) }
        assertEquals(DailyKind.Morning, kit.day().upcoming(at(19))?.sitting?.time?.kind)
        DailyRules.standing.forEach { time -> kit.reading.change(time.id) { it.copy(on = false) } }
        assertNull(kit.day().upcoming(at(4)), "with every recitation off nothing comes next")
        assertNull(kit.day().current(at(12)))
    }

    @Test
    fun a_reading_belongs_to_the_last_recitation_whose_time_has_come_or_to_the_days_first() = runTest {
        val kit = kit()
        fun DailyDay.kindAt(hour: Int, minute: Int = 0) = current(at(hour, minute))?.time?.kind
        val day = kit.day()
        assertEquals(DailyKind.Dawn, day.kindAt(4), "before all of them: the day's first")
        assertEquals(DailyKind.Dawn, day.kindAt(6, 10))
        assertEquals(DailyKind.Morning, day.kindAt(12))
        assertEquals(DailyKind.Evening, day.kindAt(23))
        kit.reading.change(DailyRules.MORNING) { it.copy(on = false) }
        assertEquals(DailyKind.Dawn, kit.day().kindAt(12), "one that is off names nothing")
    }

    @Test
    fun a_hizb_that_was_finished_is_said_once_and_only_while_the_app_runs() = runTest {
        val kit = kit()
        assertNull(kit.reading.takeFinished())
        (1..10).forEach { kit.reading.shown(it) }
        assertNull(kit.reading.takeFinished(), "pages turned inside a hizb finish nothing")
        kit.reading.shown(11)
        assertEquals(1, kit.reading.takeFinished())
        assertNull(kit.reading.takeFinished())
        kit.reading.finish()
        assertEquals(2, kit.reading.takeFinished())
        kit.reading.startFrom(9)
        assertNull(kit.reading.takeFinished(), "another hizb taken in hand finishes none")
    }

    @Test
    fun an_alarm_offers_its_ten_minutes_until_the_person_turns_that_off() = runTest {
        val kit = kit()
        assertTrue(kit.day().snooze)
        assertNull(kit.prefs.values.value["daily.snooze"], "the start is kept as nothing")
        kit.reading.snooze(false)
        assertFalse(kit.day().snooze)
        assertFalse(kit.kept().snooze)
        kit.reading.snooze(true)
        assertTrue(kit.day().snooze)
        assertNull(kit.prefs.values.value["daily.snooze"])
    }

    // ---- The calls

    @Test
    fun nothing_calls_before_the_beginning() = runTest {
        val kit = kit()
        assertEquals(emptyList(), kit.reading.calls())
        kit.reading.begin()
        assertEquals(90, kit.reading.calls().size)
    }

    @Test
    fun a_month_of_calls_follows_the_sun_day_by_day_and_names_the_hizb_in_hand() = runTest {
        val kit = kit(now = at(7))
        kit.reading.startFrom(3)
        kit.reading.shown(first(3) + 4)
        val calls = kit.reading.calls()
        // Today's dawn has passed; twenty-nine more days have all three.
        assertEquals(2 + 29 * 3, calls.size)
        assertEquals(calls.sortedBy { it.at }, calls)
        assertEquals(at(7, 56), calls.first().at)
        val tomorrow = LocalDate(2027, 1, 11)
        assertEquals(at(7, 57, tomorrow), calls.first { it.time.kind == DailyKind.Morning && it.at > at(23) }.at)
        assertTrue(calls.all { it.hizb.number == 3 && it.page == first(3) + 4 })
        assertTrue(calls.last().at < at(7) + 30.days)
    }

    @Test
    fun each_call_knows_when_the_recitation_after_it_comes_whether_that_one_calls_or_not() = runTest {
        val kit = kit(now = at(4))
        kit.reading.begin()
        // الصباح is silent: it does not call, and الفجر's call still ends at its time.
        kit.reading.change(DailyRules.MORNING) { it.copy(call = DailyCall.None) }
        val calls = kit.reading.calls()
        assertEquals(listOf(at(6, 10), at(17, 50)), calls.take(2).map { it.at })
        assertEquals(at(7, 56), calls[0].until)
        // The day's last ends at the first of the day after.
        assertEquals(at(6, 10, LocalDate(2027, 1, 11)), calls[1].until)
        // One that is off is not a time that comes: الفجر then lasts until المساء.
        kit.reading.change(DailyRules.MORNING) { it.copy(on = false) }
        assertEquals(at(17, 50), kit.reading.calls().first().until)
        // The month's last call knows the day after the month.
        assertTrue(kit.reading.calls().all { call -> call.until?.let { it > call.at } == true })
    }

    @Test
    fun a_recitation_that_is_off_or_silent_does_not_call_and_one_that_was_read_does_not_call_today() = runTest {
        val kit = kit(now = at(5))
        kit.reading.begin()
        val (dawn, morning, evening) = kit.day().sittings.map { it.time }
        kit.reading.change(morning.copy(on = false))
        kit.reading.change(evening.copy(call = DailyCall.None))
        assertEquals(setOf(DailyKind.Dawn), kit.reading.calls().map { it.time.kind }.toSet())
        // الفجر is read at half past six: it calls again from tomorrow.
        kit.reading.change(dawn.copy(own = 6 * 60, call = DailyCall.Alarm))
        kit.phone.now = at(5, 30)
        assertEquals(at(6), kit.reading.calls().first().at)
        kit.reading.shown(10)
        kit.reading.finish()
        val calls = kit.reading.calls()
        assertEquals(at(6) + 1.days, calls.first().at)
        assertEquals(2, calls.first().hizb.number)
        assertEquals(DailyCall.Alarm, calls.first().time.call)
    }

    @Test
    fun a_mushaf_that_cannot_be_read_is_a_failure_and_changes_nothing() = runTest {
        unreadable = true
        val kit = kit()
        assertTrue(kit.reading.day.first() is AppResult.Failure)
        assertNull(kit.reading.shown(1))
        assertEquals(emptyList(), kit.reading.calls())
        assertEquals(DailyKept(), kit.kept())
    }

    @Test
    fun the_recommendation_is_two_hizbs_a_day_and_a_month() {
        assertEquals(2, DailyRules.RECOMMENDED_A_DAY)
        assertEquals(30, DailyRules.DAYS_AT_THE_RECOMMENDED)
        assertEquals(1, DailyRules.after(60))
        assertEquals(1.hours, 60.minutes)
    }
}
