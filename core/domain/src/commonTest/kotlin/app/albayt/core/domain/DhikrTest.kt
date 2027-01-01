package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.DoorEntry
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.Hizb
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.MushafPage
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
import kotlinx.coroutines.flow.map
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
        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = if ((place?.latitude ?: 0.0) < 0) 200.0 else 20.0, light = 250.0)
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
        assertEquals(20.0, nowhere.stand?.north)
        val mecca = moon(Place(21.4, 39.8))
        assertEquals(23, mecca.lunarNight)
        assertEquals(HijriMonth.Rajab, mecca.lunarMonth, "the head names the month the night is in")
        assertEquals(200.0, moon(Place(-33.9, 151.2)).stand?.north, "it leans as it is seen from the place")
        assertTrue(GetMoonToday(Sky(wednesday - 3.days, 40.0), Clock(wednesday))(null).waxing)
    }

    // ---- تذكرة

    private class Quran : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), "نص"))
        override suspend fun surahs() = AppResult.Success(
            listOf(
                Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
                Surah(13, "الرعد", 43, RevelationPlace.Medinan, 96, 249),
            ),
        )
        override suspend fun position(key: AyahKey): AppResult<AyahPosition> = error("unused")
    }

    private class Content(private val entries: List<DoorEntry> = emptyList()) : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = AppResult.Success(
            listOf(Door("d", 1, "باب", "كلمة", "", emptyList(), entries, emptyList(), null, true, null)),
        )
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun hizbs(): AppResult<List<Hizb>> = error("unused")
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
    }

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
}
