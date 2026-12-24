package app.albayt.feature.quran

import app.albayt.core.common.AppResult
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.Change
import app.albayt.core.domain.FormsRule
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchPlace
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.TypedPlace
import app.albayt.core.domain.WordsRule
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafPage
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.MushafKey
import app.albayt.core.quran.AyahMatch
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
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

        /** What finds nothing. */
        var nothing: (ManualQuery) -> Boolean = { false }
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
            if (nothing(query)) return AppResult.Success(ManualResult(emptyList(), 0, emptyList()))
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
        override suspend fun remove(query: SearchQuery) {
            saved.value = saved.value - query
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
    fun a_typed_ayah_says_which_of_how_many_and_the_search_key_opens_it() = runAppTest {
        val search = Search().apply { reference = Reference.Ayah(AyahKey(1, 2)) }
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("1:2"))
        testScheduler.advanceUntilIdle()
        assertEquals(TypedPlace.Verse(AyahKey(1, 2)), model.state.value.answer?.place)
        assertEquals(PlaceFacts(ayahs = 7), model.state.value.placeFacts, "«الآية ٢ من ٧»")
        assertNull(model.state.value.level, "the place is all that was found")

        model.onIntent(SearchIntent.ToggleAdvanced)
        testScheduler.advanceUntilIdle()
        assertEquals(TypedPlace.Verse(AyahKey(1, 2)), model.state.value.answer?.place, "in the advanced search too")
        assertEquals(AyahKey(1, 2), model.state.value.hits.single().key, "its button counts the one ayah")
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
        assertTrue(model.state.value.panelOpen, "choosing leaves the choices open")
        assertEquals(asked, search.manual.last())
        assertEquals(2, model.state.value.hits.size)

        model.onIntent(SearchIntent.ToggleAdvanced)
        assertFalse(model.state.value.panelOpen)
        assertEquals(FormsRule.Root, model.state.value.advanced?.forms, "the choices stay when the panel closes")
        model.onIntent(SearchIntent.LeaveAdvanced)
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.advanced)
        assertEquals("الحمد" to false, search.smartCalls.last(), "back to the simple search")
    }

    @Test
    fun the_search_key_closes_the_choices_over_the_results() = runAppTest {
        val model = viewModel(Search())
        model.onIntent(SearchIntent.ToggleAdvanced)
        assertTrue(model.state.value.panelOpen)
        model.onIntent(SearchIntent.Type("الحمد"))
        assertFalse(model.state.value.panelOpen, "live results are under the field")
        model.onIntent(SearchIntent.ToggleAdvanced)
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertFalse(model.state.value.panelOpen)
        assertEquals(2, model.state.value.hits.size)
        assertEquals(listOf("الحمد"), model.state.value.recent)
    }

    @Test
    fun nothing_is_said_to_be_missing_until_typing_rests() = runAppTest {
        val search = Search().apply { nothing = { it.text != "الحمد" } }
        val model = viewModel(search)
        model.onIntent(SearchIntent.ToggleAdvanced)
        model.onIntent(SearchIntent.Type("الحم"))
        testScheduler.runCurrent()
        assertTrue(search.manual.last().typing, "the word may not be finished")
        assertTrue(model.state.value.hits.isEmpty() && model.state.value.searching, "not yet «لم نجد»")
        testScheduler.advanceUntilIdle()
        assertFalse(model.state.value.searching)
        assertFalse(search.manual.last().typing, "a rest is taken as finished")

        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        assertEquals(2, model.state.value.hits.size, "the next search finds")
    }

    @Test
    fun when_nothing_is_found_each_way_on_is_one_change_that_finds_something() = runAppTest {
        // Only the whole Quran, or without the exclusion, has it.
        val search = Search().apply {
            nothing = { it.scope != SearchScope.Quran && it.exclude.isNotEmpty() || it.words == WordsMatch.Any }
        }
        val model = viewModel(search)
        model.onIntent(SearchIntent.ToggleAdvanced)
        val choices = AdvancedSearch(place = SearchPlace.Chapter(1), exclude = "رب")
        model.onIntent(SearchIntent.Choose(choices))
        model.onIntent(SearchIntent.Type("الحمد"))
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        val ways = model.state.value.found?.ways.orEmpty()
        assertEquals(listOf(Change.Exclude, Change.Place), ways.map { it.change })
        assertEquals(listOf(2, 2), ways.map { it.ayahs })

        model.onIntent(SearchIntent.Take(ways.last()))
        testScheduler.advanceUntilIdle()
        assertEquals(choices.copy(place = SearchPlace.WholeQuran), model.state.value.advanced)
        assertEquals(2, model.state.value.hits.size)
    }

    @Test
    fun each_typed_place_says_where_it_is_as_the_index_has_it() = runAppTest {
        val search = Search()
        val model = viewModel(search)
        var typings = 0
        fun typed(reference: Reference): PlaceFacts? {
            search.reference = reference
            model.onIntent(SearchIntent.Type("مكان ${++typings}"))
            testScheduler.advanceUntilIdle()
            return model.state.value.placeFacts
        }
        assertEquals(PlaceFacts(ayahs = 7), typed(Reference.Ayahs(AyahKey(1, 2), AyahKey(1, 3))), "of the surah's 7")
        assertEquals(PlaceFacts(page = 1), typed(Reference.Surah(1)), "the surah's first page")
        assertEquals(PlaceFacts(page = 562), typed(Reference.Juz(29)), "where its first hizb opens")
        assertEquals(PlaceFacts(page = 562), typed(Reference.Hizb(58)))
        assertNull(typed(Reference.Page(255)), "a page has said its number")
        assertNull(typed(Reference.Juz(3)), "a place the index does not have says nothing more")

        search.reference = null
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.placeFacts, "words are no place")
    }

    @Test
    fun one_recent_search_is_forgotten_alone_and_the_clear_button_forgets_the_rest() = runAppTest {
        val history = History()
        val model = viewModel(Search(), history)
        listOf("الحمد", "رب", "العالمين").forEach { text ->
            model.onIntent(SearchIntent.Type(text))
            model.onIntent(SearchIntent.Submit)
            testScheduler.advanceUntilIdle()
        }
        assertEquals(listOf("العالمين", "رب", "الحمد"), model.state.value.recent)

        model.onIntent(SearchIntent.Forget("رب"))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("العالمين", "الحمد"), model.state.value.recent, "the others keep their order")
        assertEquals("العالمين", model.state.value.query, "what is in the field is not touched")

        model.onIntent(SearchIntent.Pick("الحمد"))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("الحمد", "العالمين"), model.state.value.recent, "picked again, it leads the list")

        model.onIntent(SearchIntent.ForgetRecent)
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), model.state.value.recent)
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
