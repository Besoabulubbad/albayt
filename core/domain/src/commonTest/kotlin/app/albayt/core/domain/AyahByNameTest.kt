package app.albayt.core.domain

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.GroupedResults
import app.albayt.core.quran.Jump
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.ManualResult
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.Reference
import app.albayt.core.quran.ReferenceWords
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchResult
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.SmartResult
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The first ayah of each kind of place, over a small Quran; that it is the right one of all of them is proven over the
 * whole Quran in the app's own tests (`AyahByNameOverTheQuranTest`).
 */
class AyahByNameTest {

    private val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))
    private val search = Names()
    private val quran = Quran()

    private fun find(dispatchers: TestDispatcherProvider) =
        FirstAyahOfAPlace(words, search, quran, GetQuranIndex(quran, quran), dispatchers)

    private suspend fun FirstAyahOfAPlace.named(place: Reference?): AyahKey? {
        search.place = AppResult.Success(place)
        return (this("ما كُتب", inSurah = 2) as AppResult.Success).value
    }

    @Test
    fun each_kind_of_place_is_the_first_ayah_of_it() = runAppTest { dispatchers ->
        val find = find(dispatchers)
        assertEquals(AyahKey(2, 153), find.named(Reference.Ayah(AyahKey(2, 153))))
        assertEquals(AyahKey(2, 142), find.named(Reference.Ayahs(AyahKey(2, 142), AyahKey(2, 150))))
        assertEquals(AyahKey(2, 1), find.named(Reference.Surah(2)))
        assertEquals(AyahKey(2, 5), find.named(Reference.Page(3)), "past the name of the surah and its basmala")
        assertEquals(AyahKey(1, 1), find.named(Reference.Juz(1)))
        assertEquals(AyahKey(2, 142), find.named(Reference.Juz(2)))
        assertEquals(AyahKey(2, 75), find.named(Reference.Hizb(2)))
    }

    @Test
    fun what_was_typed_and_the_apps_own_words_are_what_is_read() = runAppTest { dispatchers ->
        val find = find(dispatchers)
        find.named(null)
        assertEquals("ما كُتب" to ReferenceWords(words.page, words.juz, words.hizb, words.surah), search.asked)
    }

    @Test
    fun words_that_name_no_place_name_no_ayah() = runAppTest { dispatchers ->
        val find = find(dispatchers)
        assertEquals(null, find.named(null))
    }

    @Test
    fun a_number_by_itself_is_an_ayah_of_the_surah_that_is_recited_and_never_a_page() = runAppTest { dispatchers ->
        val find = find(dispatchers)
        // The search has it for a page: it is not asked.
        search.place = AppResult.Success(Reference.Page(3))
        suspend fun ayah(text: String, surah: Int?) = (find(text, surah) as AppResult.Success).value
        for (typed in listOf("١٥٣", "153", " ١٥٣ ", "۱۵۳")) assertEquals(AyahKey(2, 153), ayah(typed, surah = 2), typed)
        assertEquals(AyahKey(1, 7), ayah("٧", surah = 1))
        for (typed in listOf("٠", "٨", "٢٨٦", "99999999999999999999")) assertEquals(null, ayah(typed, surah = 1), typed)
        assertEquals(null, ayah("٧", surah = null), "none is recited")
        assertEquals(null, search.asked)
        assertEquals(AyahKey(2, 5), ayah("صفحة ٧", surah = 1), "a page is named as one")
    }

    @Test
    fun what_could_not_be_read_is_told_and_is_no_place_that_is_not_there() = runAppTest { dispatchers ->
        val find = find(dispatchers)
        search.place = AppResult.Failure(AppError.Unexpected())
        assertIs<AppResult.Failure>(find("البقرة ١٥٣", inSurah = null))
        quran.broken = true
        for (place in listOf(Reference.Page(3), Reference.Juz(2), Reference.Hizb(2))) {
            search.place = AppResult.Success(place)
            assertIs<AppResult.Failure>(find("ما كُتب", inSurah = null), "$place")
        }
        assertIs<AppResult.Failure>(find("١٥٣", inSurah = 2))
    }

    private class Names : QuranSearch {
        var place: AppResult<Reference?> = AppResult.Success(null)
        var asked: Pair<String, ReferenceWords>? = null

        override suspend fun reference(text: String, words: ReferenceWords): AppResult<Reference?> {
            asked = text to words
            return place
        }

        override suspend fun prepare() = Unit
        override suspend fun words(query: String, limit: Int): AppResult<SearchResult> = error("unused")
        override suspend fun jump(text: String, pageWords: Set<String>, surahWords: Set<String>): AppResult<Jump?> =
            error("unused")
        override suspend fun advanced(query: SearchQuery, limit: Int): AppResult<GroupedResults> = error("unused")
        override suspend fun surahs(query: String): AppResult<List<Surah>> = error("unused")
        override suspend fun smart(
            text: String,
            scope: SearchScope,
            typing: Boolean,
            everyCount: Boolean,
            at: SearchStep?,
        ): AppResult<SmartResult> = error("unused")
        override suspend fun manual(query: ManualQuery): AppResult<ManualResult> = error("unused")
    }

    /** Page 3 opens with a surah's name and its basmala; the hizbs begin at 1:1, 2:75 and 2:142. */
    private class Quran : QuranReader, ContentReader {
        var broken = false

        private fun <T> read(value: T): AppResult<T> =
            if (broken) AppResult.Failure(AppError.Unexpected()) else AppResult.Success(value)

        override suspend fun page(number: Int) = read(
            MushafPage(
                number,
                listOf(
                    MushafLine.SurahTitle(1, surah = 2),
                    MushafLine.Basmala(2),
                    MushafLine.Words(3, false, listOf(word(AyahKey(2, 5)), word(AyahKey(2, 6)))),
                    MushafLine.Words(4, false, listOf(word(AyahKey(2, 7)))),
                ),
            ),
        )

        override suspend fun ayah(key: AyahKey): AppResult<Ayah> = error("unused")

        override suspend fun surahs() = read(
            listOf(
                Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
            ),
        )

        override suspend fun position(key: AyahKey) = read(AyahPosition(key, 1, 1, 1, 1, false))

        override suspend fun hizbs() = read(
            listOf(AyahKey(1, 1), AyahKey(2, 75), AyahKey(2, 142)).mapIndexed { at, start ->
                Hizb(at + 1, at / 2 + 1, start, start, listOf(start))
            },
        )

        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")

        private fun word(key: AyahKey) = QuranWord(1, key, 1, "", "كلمة", isAyahEnd = false)
    }
}
