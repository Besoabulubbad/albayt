package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.ReadingRepository
import app.albayt.core.data.ReadingTimeRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.DoorEntry
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.Hizb
import app.albayt.core.model.HizbPosition
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.Place
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DhikrTest {

    private class Clock(var at: Instant) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = at
        fun pass(duration: Duration) {
            at += duration
        }
    }

    // A Wednesday.
    private val wednesday = Instant.parse("2026-12-02T10:00:00Z")

    private companion object {
        /** The conjunction of 9 December 2026: the month after it is رجب. */
        val RAJAB_CONJUNCTION = Instant.parse("2026-12-09T00:52:00Z")
    }

    // ---- The moon

    /** New moons every 29.5 days from an epoch; the moon itself is fixed. */
    private class Sky(private val epoch: Instant, private val angle: Double) : SkyRepository {
        private val month = 29.5.days
        override fun moon(at: Instant) = MoonState(at, angle, MoonPhaseName.LastQuarter, 0.46, 384_000.0)
        override fun nextNewMoon(after: Instant): Instant {
            var next = epoch
            while (next <= after) next += month
            while (next - month > after) next -= month
            return next
        }
        override fun lunarNight(place: Place, at: Instant) = LunarNight(23, at, at, RAJAB_CONJUNCTION)
        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")
        override fun moonPath(place: Place, at: Instant): SkyPath = error("unused")
    }

    @Test
    fun the_moon_has_its_age_and_nights_to_the_new_moon_and_a_night_only_with_a_place() {
        // The last conjunction was 22 days and 3 hours ago, so the next is 7 days and 9 hours away.
        val sky = Sky(epoch = wednesday - 22.days - 3.hours, angle = 270.0)
        val moon = GetMoonToday(sky, Clock(wednesday))
        val nowhere = moon(null)
        assertEquals(22, nowhere.ageDays)
        assertEquals(8, nowhere.nightsToNewMoon)
        assertEquals(46, nowhere.litPercent)
        assertFalse(nowhere.waxing)
        assertNull(nowhere.lunarNight)
        assertNull(nowhere.lunarMonth)
        assertFalse(nowhere.southernSky)
        val mecca = moon(Place(21.4, 39.8))
        assertEquals(23, mecca.lunarNight)
        assertEquals(HijriMonth.Rajab, mecca.lunarMonth, "the head names the month the night is in")
        assertFalse(mecca.southernSky)
        assertTrue(moon(Place(-33.9, 151.2)).southernSky, "south of the equator the moon is seen turned round")
        assertTrue(GetMoonToday(Sky(wednesday - 3.days, 40.0), Clock(wednesday))(null).waxing)
    }

    // ---- تلاوة

    private val hizb1 = Hizb(1, 1, AyahKey(1, 1), AyahKey(2, 74), emptyList())
    private val hizb2 = Hizb(2, 1, AyahKey(2, 75), AyahKey(2, 141), emptyList())
    private val pages = mapOf(AyahKey(1, 1) to 1, AyahKey(2, 74) to 11, AyahKey(2, 75) to 11, AyahKey(2, 141) to 22)

    private open inner class Quran : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), "نص"))
        override suspend fun surahs() = AppResult.Success(
            listOf(
                Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
                Surah(13, "الرعد", 43, RevelationPlace.Medinan, 96, 249),
            ),
        )
        override suspend fun position(key: AyahKey) =
            AppResult.Success(AyahPosition(key, pages.getValue(key), 1, 1, 1, false))
    }

    private inner class Content(private val entries: List<DoorEntry> = emptyList()) : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = AppResult.Success(
            listOf(Door("d", 1, "باب", "كلمة", "", emptyList(), entries, emptyList(), null, true, null)),
        )
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun hizbs() = AppResult.Success(listOf(hizb1, hizb2))
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
    }

    private class Reading(val hizb: MutableStateFlow<HizbPosition?>) : ReadingRepository {
        override fun mushafPosition(): Flow<MushafPosition?> = emptyFlow()
        override fun hizbPosition(): Flow<HizbPosition?> = hizb
        override suspend fun saveMushafPosition(position: MushafPosition) = Unit
        override suspend fun saveHizbPosition(position: HizbPosition) {
            hizb.value = position
        }
        override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
        override suspend fun pageOpened(page: Int) = Unit
    }

    @Test
    fun tilawa_starts_at_hizb_one_then_follows_the_reader_and_finishes_only_at_the_last_ayah() = runAppTest {
        val position = MutableStateFlow<HizbPosition?>(null)
        val tilawa = GetTilawaToday(Reading(position), Content(), Quran())
        fun today() = tilawa().map { (it as AppResult.Success).value }

        val fresh = today().first()
        assertEquals(1, fresh.hizb)
        assertFalse(fresh.started)
        assertEquals(0, fresh.pagesRead)
        assertEquals(11, fresh.pageCount)
        assertEquals("الفاتحة", fresh.surahName)

        position.value = HizbPosition(2, 14, AyahKey(2, 100))
        val reading = today().first()
        assertEquals(2, reading.hizb)
        assertEquals(3, reading.pagesRead) // pages 11, 12 and 13 are behind
        assertEquals("البقرة", reading.surahName)
        assertFalse(reading.finished)

        position.value = HizbPosition(2, 22, AyahKey(2, 141))
        val done = today().first()
        assertTrue(done.finished)
        assertEquals(done.pageCount, done.pagesRead)
    }

    // ---- تذكرة

    private class Preferences : PreferencesRepository {
        val values = MutableStateFlow(mapOf<String, String>())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }

    private fun entry(id: String, home: Boolean = true, vararg verses: AyahKey) =
        DoorEntry(id, id, verses.toList().ifEmpty { listOf(AyahKey(2, 2)) }, id, emptyList(), home)

    @Test
    fun tadhkira_keeps_its_verse_within_a_visit_and_shows_every_home_entry_before_repeating() = runAppTest {
        val entries = listOf(entry("a"), entry("b"), entry("c"), entry("hidden", home = false))
        val clock = Clock(wednesday)
        val pick = PickTadhkira(Content(entries), Quran(), Preferences(), clock, Random(7))
        fun id(result: AppResult<Tadhkira>) = (result as AppResult.Success).value.entryId

        val first = id(pick())
        clock.pass(10.minutes)
        assertEquals(first, id(pick()), "a quick return is the same visit")
        pick.leave()
        clock.pass(PickTadhkira.VISIT_GAP)
        val second = id(pick())
        assertNotEquals(first, second, "half an hour away starts a new visit")

        val shown = mutableListOf(first, second)
        clock.pass(PickTadhkira.VISIT_GAP)
        shown += id(pick())
        assertEquals(setOf("a", "b", "c"), shown.toSet(), "every home entry before any repeats; never a hidden one")
    }

    @Test
    fun tadhkira_brings_every_verse_of_a_range_in_full() = runAppTest {
        val range = entry("r", true, AyahKey(13, 21), AyahKey(13, 22))
        val pick = PickTadhkira(Content(listOf(range)), Quran(), Preferences(), Clock(wednesday))
        val tadhkira = (pick() as AppResult.Success).value
        assertEquals(listOf(AyahKey(13, 21), AyahKey(13, 22)), tadhkira.verses.map { it.key })
        assertEquals("الرعد", tadhkira.surahName)
    }

    // ---- وقتك مع القرآن

    private class Time(private val seconds: Map<LocalDate, Long>) : ReadingTimeRepository {
        val asked = mutableListOf<Pair<LocalDate, LocalDate>>()
        override fun days(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Long>> {
            asked += from to to
            return flowOf(seconds.filterKeys { it in from..to })
        }
        override suspend fun add(day: LocalDate, seconds: Long) = Unit
    }

    @Test
    fun the_week_runs_sunday_to_saturday_around_today() = runAppTest {
        val time = Time(mapOf(LocalDate(2026, 11, 29) to 600L, LocalDate(2026, 12, 2) to 300L))
        val week = GetReadingWeek(time, Clock(wednesday))().first()
        assertEquals(LocalDate(2026, 11, 29) to LocalDate(2026, 12, 5), time.asked.single())
        assertEquals(7, week.days.size)
        assertEquals(900L, week.totalSeconds)
        assertEquals(2, week.daysRead)
        assertEquals(listOf(600L, 0, 0, 300, 0, 0, 0), week.days.map { it.seconds })
    }
}
