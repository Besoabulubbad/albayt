package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.model.WordRange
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
import app.albayt.core.quran.SearchTerm
import app.albayt.core.quran.SmartResult
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

class QuranHubTest {

    private val surahs = listOf(
        Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
        Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
    )

    /** يا أيها الذين آمنوا: the simple text has four words, the Mushaf three (the call is joined), then the marker. */
    private val call = AyahKey(2, 104)
    private val callAyah = Ayah(
        call,
        16,
        listOf("يَٰٓأَيُّهَا", "ٱلَّذِينَ", "ءَامَنُوا۟", "١٠٤").mapIndexed { i, text ->
            QuranWord(i, call, i + 1, "", text, isAyahEnd = i == 3)
        },
        "يا أيها الذين آمنوا",
    )

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) = AppResult.Success(
            if (key == call) callAyah else Ayah(key, 1, emptyList(), "بسم الله الرحمن الرحيم"),
        )
        override suspend fun surahs() = AppResult.Success(surahs)
        override suspend fun position(key: AyahKey) =
            AppResult.Success(AyahPosition(key, key.ayah, 1, 1, 1, false))
    }

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun hizbs() = AppResult.Success(
            (1..4).map { n ->
                val start = n * 10
                // The four quarters of a hizb start at its own start and two, four and six ayahs later.
                Hizb(
                    n,
                    (n + 1) / 2,
                    AyahKey(2, start),
                    AyahKey(2, start + 9),
                    (0..6 step 2).map { AyahKey(2, start + it) },
                )
            },
        )
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
    }

    private class Search : QuranSearch {
        override suspend fun prepare() = Unit

        val manualQueries = mutableListOf<ManualQuery>()
        override suspend fun words(query: String, limit: Int): AppResult<SearchResult> = error("unused")
        override suspend fun jump(text: String, pageWords: Set<String>, surahWords: Set<String>): AppResult<Jump?> =
            error("unused")
        override suspend fun advanced(query: SearchQuery, limit: Int): AppResult<GroupedResults> = error("unused")
        override suspend fun surahs(query: String): AppResult<List<Surah>> = error("unused")
        override suspend fun smart(text: String, scope: SearchScope, typing: Boolean, everyCount: Boolean) =
            AppResult.Success(SmartResult.NOTHING)
        override suspend fun manual(query: ManualQuery): AppResult<ManualResult> {
            manualQueries += query
            return AppResult.Success(ManualResult(emptyList(), null, emptyList()))
        }
        override suspend fun reference(text: String, words: ReferenceWords): AppResult<Reference?> =
            AppResult.Success(if (text == "٢:١٠٤") Reference.Ayah(AyahKey(2, 104)) else null)
    }

    private class History : SearchHistoryRepository {
        val saved = MutableStateFlow<List<SearchQuery>>(emptyList())
        override fun recent(): Flow<List<SearchQuery>> = saved
        override suspend fun record(query: SearchQuery) {
            saved.value = listOf(query) + saved.value
        }
        override suspend fun remove(query: SearchQuery) {
            saved.value = saved.value - query
        }
        override suspend fun clear() {
            saved.value = emptyList()
        }
    }

    private val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))

    @Test
    fun the_index_has_every_hizb_and_a_juz_for_each_odd_hizb() = runAppTest {
        val index = (GetQuranIndex(quran, content)() as AppResult.Success).value
        assertEquals(listOf(1, 2, 3, 4), index.hizbs.map { it.number })
        assertEquals(listOf(1, 2), index.juz.map { it.number })
        assertEquals(listOf(10, 30), index.juz.map { it.firstPage }, "a juz opens where its first hizb does")
        assertEquals("البقرة", index.juz.first().surahName)
        assertEquals(2, index.juz.first().surah)
        assertEquals(surahs, index.surahs)
    }

    /** Q1: الجزء ١ opens with الفاتحة, so its band is over it; ٢ and ٣ start inside البقرة, so theirs follow it. */
    @Test
    fun the_surah_list_has_a_band_where_each_juz_starts() {
        val juz = listOf(
            IndexPart(1, 1, 1, "الفاتحة", 1),
            IndexPart(2, 22, 2, "البقرة", 142),
            IndexPart(3, 42, 2, "البقرة", 253),
        )
        val list = QuranIndex(surahs, juz, hizbs = emptyList(), quarters = emptyList()).surahList
        assertEquals(
            listOf("juz 1", "الفاتحة", "البقرة", "juz 2", "juz 3"),
            list.map { entry ->
                when (entry) {
                    is SurahListEntry.JuzStart -> "juz ${entry.juz.number}"
                    is SurahListEntry.Chapter -> entry.surah.name
                }
            },
        )
    }

    /** Q1b: under each juz's band its two hizbs, each in four quarters, each with the page it begins on. */
    @Test
    fun the_juz_list_has_each_juz_with_its_two_hizbs_in_quarters() = runAppTest {
        val index = (GetQuranIndex(quran, content)() as AppResult.Success).value
        assertEquals(16, index.quarters.size, "four hizbs, four quarters each")
        assertEquals(
            listOf("juz 1") + listOf(10, 12, 14, 16, 20, 22, 24, 26).map { "البقرة $it" } +
                listOf("juz 2") + listOf(30, 32, 34, 36, 40, 42, 44, 46).map { "البقرة $it" },
            index.juzList.map { entry ->
                when (entry) {
                    is JuzListEntry.Band -> "juz ${entry.juz.number}"
                    is JuzListEntry.Quarter -> "${entry.quarter.surahName} ${entry.quarter.ayah}"
                }
            },
        )
        val quarters = index.juzList.filterIsInstance<JuzListEntry.Quarter>().map { it.quarter }
        assertEquals(listOf(1, 1, 1, 1, 2, 2, 2, 2), quarters.take(8).map { it.hizb })
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), quarters.take(8).map { it.part })
        // The fake Quran prints each ayah on the page of its number.
        assertEquals(quarters.map { it.ayah }, quarters.map { it.firstPage }, "a quarter opens on its ayah's page")
    }

    @Test
    fun a_highlight_on_the_joined_call_lights_the_one_mushaf_word_that_shows_it() = runAppTest {
        val searchText = SearchQuranText(Search(), quran, History(), TestDispatcherProvider())
        // Content words 1–2 («يا أيها») are Mushaf word 1; content word 3 («الذين») is Mushaf word 2.
        val found = (searchText.show(listOf(AyahHit(call, listOf(WordRange(call, 1, 3))))) as AppResult.Success)
            .value.single()
        assertEquals(setOf(0, 1), found.highlighted)
        assertEquals("البقرة", found.surahName)
        // As ordinary text the same range is the ayah's own first three words, and the verse is whole.
        assertEquals(setOf(0, 1, 2), found.marked.lit)
        assertEquals(found.ayah.tanzilText.split(' '), found.marked.words)
        assertEquals(found.marked, found.bare, "the fake's text has no marks to hide")
    }

    @Test
    fun each_step_chip_is_the_manual_search_with_its_forms() = runAppTest {
        val search = Search()
        val searchText = SearchQuranText(search, quran, History(), TestDispatcherProvider())
        SearchLevel.entries.forEach { searchText.atLevel("صبر", it) }
        assertEquals(
            listOf(
                WordsMatch.Phrase to WordForms.AsTyped,
                WordsMatch.All to WordForms.AsTyped,
                WordsMatch.All to WordForms.AllForms,
                WordsMatch.All to WordForms.Root,
                WordsMatch.All to WordForms.Root,
            ),
            search.manualQueries.map { it.words to it.forms },
        )
    }

    @Test
    fun a_typed_reference_is_found_and_recent_searches_are_kept_newest_first() = runAppTest {
        val history = History()
        val searchText = SearchQuranText(Search(), quran, history, TestDispatcherProvider())
        val outcome = (searchText.smart("٢:١٠٤", typing = false, words) as AppResult.Success).value
        assertEquals(TypedPlace.Verse(AyahKey(2, 104)), outcome.place)
        assertEquals("البقرة", outcome.placeSurah)
        searchText.remember("الصبر")
        searchText.remember("الحمد")
        assertEquals(listOf("الحمد", "الصبر"), searchText.recent().first())
        assertEquals(listOf(SearchTerm("الحمد")), history.saved.value.first().terms)
    }

    @Test
    fun forgetting_one_recent_search_leaves_the_others_and_takes_every_kept_search_that_reads_as_it() = runAppTest {
        val history = History()
        val searchText = SearchQuranText(Search(), quran, history, TestDispatcherProvider())
        searchText.remember("الصبر")
        // The same words kept another way, as a search of one surah: the list shows the two as one line.
        history.record(SearchQuery(listOf(SearchTerm("الصبر")), SearchScope.Surah(2)))
        searchText.remember("الحمد")
        assertEquals(listOf("الحمد", "الصبر"), searchText.recent().first())

        searchText.forget("الصبر")
        assertEquals(listOf("الحمد"), searchText.recent().first())
        assertEquals(1, history.saved.value.size, "nothing that reads as it is left under it")
    }
}
