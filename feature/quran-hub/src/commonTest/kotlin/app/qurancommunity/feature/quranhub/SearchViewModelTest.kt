package app.qurancommunity.feature.quranhub

import app.cash.turbine.test
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.data.SearchHistoryRepository
import app.qurancommunity.core.domain.AdvancedSearch
import app.qurancommunity.core.domain.FormsRule
import app.qurancommunity.core.domain.GetQuranIndex
import app.qurancommunity.core.domain.PlaceWords
import app.qurancommunity.core.domain.SearchLevel
import app.qurancommunity.core.domain.SearchPlace
import app.qurancommunity.core.domain.SearchQuranText
import app.qurancommunity.core.domain.WordsRule
import app.qurancommunity.core.model.Ayah
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.AyahPosition
import app.qurancommunity.core.model.Diyaa
import app.qurancommunity.core.model.Door
import app.qurancommunity.core.model.Hizb
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Slide
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.model.WordRange
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.quran.AyahMatch
import app.qurancommunity.core.quran.ContentReader
import app.qurancommunity.core.quran.GroupedResults
import app.qurancommunity.core.quran.Jump
import app.qurancommunity.core.quran.ManualQuery
import app.qurancommunity.core.quran.ManualResult
import app.qurancommunity.core.quran.QuranReader
import app.qurancommunity.core.quran.QuranSearch
import app.qurancommunity.core.quran.Reference
import app.qurancommunity.core.quran.ReferenceWords
import app.qurancommunity.core.quran.SearchQuery
import app.qurancommunity.core.quran.SearchResult
import app.qurancommunity.core.quran.SearchScope
import app.qurancommunity.core.quran.SearchStep
import app.qurancommunity.core.quran.SmartResult
import app.qurancommunity.core.quran.WordForms
import app.qurancommunity.core.quran.WordsMatch
import app.qurancommunity.core.testing.TestDispatcherProvider
import app.qurancommunity.core.testing.runAppTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class SearchViewModelTest {

    private val key = AyahKey(1, 2)

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), "الحمد لله رب العالمين"))
        override suspend fun surahs() = AppResult.Success(listOf(Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1)))
        override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 562, 29, 57, 1, false))
    }

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun hizbs() = AppResult.Success(
            listOf(Hizb(57, 29, AyahKey(1, 1), AyahKey(1, 7), emptyList()), Hizb(58, 29, key, key, emptyList())),
        )
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
    }

    private class Search : QuranSearch {
        override suspend fun prepare() = Unit

        val smartCalls = mutableListOf<Pair<String, Boolean>>()
        val manual = mutableListOf<ManualQuery>()
        var reference: Reference? = null
        private val found = AyahMatch(AyahKey(1, 2), listOf(WordRange(AyahKey(1, 2), 1, 1)))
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
        ): AppResult<SmartResult> {
            smartCalls += text to typing
            val counts = mapOf(SearchStep.AsWritten to 1, SearchStep.AllWords to 2)
            if (reference is Reference.Ayah) return AppResult.Success(SmartResult.NOTHING)
            return AppResult.Success(SmartResult(SearchStep.AsWritten, listOf(found), counts, 1, false, emptyList()))
        }
        override suspend fun manual(query: ManualQuery): AppResult<ManualResult> {
            manual += query
            return AppResult.Success(ManualResult(listOf(found, found.copy(key = AyahKey(1, 3))), null, emptyList()))
        }
        override suspend fun reference(text: String, words: ReferenceWords): AppResult<Reference?> =
            AppResult.Success(reference)
    }

    private class History : SearchHistoryRepository {
        val saved = MutableStateFlow<List<SearchQuery>>(emptyList())
        override fun recent(): Flow<List<SearchQuery>> = saved
        override suspend fun record(query: SearchQuery) {
            saved.value = listOf(query) + saved.value
        }
        override suspend fun clear() {
            saved.value = emptyList()
        }
    }

    private val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))

    private fun viewModel(search: Search, history: History = History()) = SearchViewModel(
        initialQuery = null,
        words = words,
        search = SearchQuranText(search, quran, history, TestDispatcherProvider()),
        getIndex = GetQuranIndex(quran, content),
    )

    @Test
    fun every_letter_searches_at_once_and_submitting_keeps_it_in_the_recent_searches() = runAppTest {
        val search = Search()
        val history = History()
        val model = viewModel(search, history)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.runCurrent()
        assertEquals("الحمد" to true, search.smartCalls.single(), "no pause before it")
        assertEquals(SearchLevel.AsWritten, model.state.value.level)
        assertEquals(setOf(0), model.state.value.shown.single().highlighted)

        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertEquals("الحمد" to false, search.smartCalls.last(), "submitting runs it as finished")
        assertEquals(listOf("الحمد"), model.state.value.recent)
    }

    @Test
    fun the_wider_reading_of_the_simple_search_is_one_tap_away() = runAppTest {
        val search = Search()
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.ShowLevel(SearchLevel.AllWords))
        testScheduler.advanceUntilIdle()
        assertEquals(WordForms.AsTyped, search.manual.single().forms)
        assertEquals(SearchLevel.AllWords, model.state.value.level)
        assertEquals(2, model.state.value.hits.size)
    }

    @Test
    fun a_typed_verse_is_shown_and_the_search_key_opens_it() = runAppTest {
        val search = Search().apply { reference = Reference.Ayah(AyahKey(1, 2)) }
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("1:2"))
        testScheduler.advanceUntilIdle()
        assertEquals(AyahKey(1, 2), model.state.value.quickAyah?.ayah?.key)

        model.onIntent(SearchIntent.ToggleAdvanced)
        testScheduler.advanceUntilIdle()
        assertEquals(AyahKey(1, 2), model.state.value.quickAyah?.ayah?.key, "in the advanced search too")
        assertEquals(emptyList(), search.manual)
        model.effects.test {
            model.onIntent(SearchIntent.Submit)
            assertEquals(SearchEffect.Navigate(MushafKey(verseKey = "1:2")), awaitItem())
        }
    }

    @Test
    fun the_advanced_search_runs_with_the_reader_s_choices_until_they_leave_it() = runAppTest {
        val search = Search()
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.ToggleAdvanced)
        testScheduler.advanceUntilIdle()
        assertEquals(WordForms.AllForms, search.manual.last().forms, "it opens on every form of the words")

        val choices = AdvancedSearch(forms = FormsRule.Root, words = WordsRule.Any, exclude = "رب")
        model.onIntent(SearchIntent.Choose(choices))
        model.onIntent(SearchIntent.ChoosePlace(SearchPlace.Juz(3)))
        testScheduler.advanceUntilIdle()
        val asked = ManualQuery("الحمد", WordsMatch.Any, WordForms.Root, SearchScope.Juz(3), exclude = "رب")
        assertEquals(asked, search.manual.last())
        assertEquals(2, model.state.value.hits.size)

        model.onIntent(SearchIntent.ToggleAdvanced)
        assertFalse(model.state.value.panelOpen)
        assertEquals(FormsRule.Root, model.state.value.advanced?.forms, "the choices stay when the panel closes")
        model.onIntent(SearchIntent.LeaveAdvanced)
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.advanced)
        assertEquals("الحمد" to true, search.smartCalls.last(), "back to the simple search")
    }

    @Test
    fun a_typed_hizb_opens_the_mushaf_at_its_first_page() = runAppTest {
        val search = Search().apply { reference = Reference.Hizb(58) }
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("حزب ٥٨"))
        testScheduler.advanceUntilIdle()
        model.effects.test {
            model.onIntent(SearchIntent.OpenPlace)
            assertEquals(SearchEffect.Navigate(MushafKey(page = 562)), awaitItem())
        }
    }
}
