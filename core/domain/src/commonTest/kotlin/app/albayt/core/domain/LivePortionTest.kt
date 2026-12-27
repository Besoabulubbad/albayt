package app.albayt.core.domain

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Hizb
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * What a live recites, in the Mushaf (docs/specs/screens/live.md, "The reciter's page"): its first ayah and its last,
 * each with its surah's name and its page, for each of the four things a live can announce; and nothing for an
 * address the Quran does not have, never a guess.
 */
class LivePortionTest {

    /** Four surahs of three ayahs, an ayah to a page, in four hizbs that each cross a surah's end or its middle. */
    private val quran = object : QuranReader by SmallMushaf() {
        override suspend fun surahs(): AppResult<List<Surah>> = AppResult.Success(
            (1..4).map { Surah(it, "سورة $it", 3, RevelationPlace.Meccan, it, it) },
        )

        override suspend fun position(key: AyahKey): AppResult<AyahPosition> =
            AppResult.Success(AyahPosition(key, page = (key.surah - 1) * 3 + key.ayah, 1, 1, 1, false))
    }
    private val content = object : ContentReader by SmallMushaf() {
        override suspend fun hizbs(): AppResult<List<Hizb>> = AppResult.Success(
            listOf(
                Hizb(1, 1, key(1, 1), key(1, 3), listOf(key(1, 1))),
                Hizb(2, 1, key(2, 1), key(2, 2), listOf(key(2, 1))),
                Hizb(3, 2, key(2, 3), key(3, 3), listOf(key(2, 3))),
                Hizb(4, 2, key(4, 1), key(4, 3), listOf(key(4, 1))),
            ),
        )
    }
    private val portions = LivePortions(quran, content)

    private suspend fun ends(portion: Portion): Pair<AyahKey, AyahKey>? =
        assertIs<AppResult.Success<PortionInMushaf?>>(portions.of(portion)).value?.let { it.from.key to it.to.key }

    @Test
    fun each_thing_a_live_announces_is_from_its_first_ayah_to_its_last() = runAppTest {
        assertEquals(key(2, 3) to key(3, 3), ends(Portion.Hizb(3)))
        assertEquals(key(1, 1) to key(2, 2), ends(Portion.Juz(1)), "a juz is two hizbs")
        assertEquals(key(2, 3) to key(4, 3), ends(Portion.Juz(2)))
        assertEquals(key(4, 1) to key(4, 3), ends(Portion.Surah(4)))
        assertEquals(key(1, 2) to key(3, 1), ends(Portion.Range(Ayah(1, 2), Ayah(3, 1))))
    }

    @Test
    fun an_end_has_its_surahs_name_and_its_page() = runAppTest {
        val found = assertIs<AppResult.Success<PortionInMushaf?>>(portions.of(Portion.Hizb(3))).value
        assertEquals(PlaceInMushaf(key(2, 3), "سورة 2", page = 6), found?.from)
        assertEquals(PlaceInMushaf(key(3, 3), "سورة 3", page = 9), found?.to)
        assertEquals(Portion.Hizb(3), found?.portion)
    }

    @Test
    fun what_the_quran_does_not_have_is_answered_with_nothing() = runAppTest {
        assertNull(ends(Portion.Hizb(9)))
        assertNull(ends(Portion.Juz(5)))
        assertNull(ends(Portion.Surah(5)))
        assertNull(ends(Portion.Range(Ayah(1, 1), Ayah(1, 4))), "one end that is no ayah is enough")
        assertNull(assertIs<AppResult.Success<PlaceInMushaf?>>(portions.placeOf(Ayah(2, 0))).value)
        assertNull(assertIs<AppResult.Success<PlaceInMushaf?>>(portions.placeOf(Ayah(9, 1))).value)
    }

    @Test
    fun a_quran_that_cannot_be_read_is_a_failure_and_not_nothing() = runAppTest {
        val broken = LivePortions(SmallMushaf(readable = false), content)
        assertIs<AppError>(assertIs<AppResult.Failure>(broken.of(Portion.Surah(1))).error)
        assertIs<AppResult.Failure>(broken.placeOf(Ayah(1, 1)))
    }
}
