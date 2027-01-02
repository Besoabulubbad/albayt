package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Change
import app.albayt.core.domain.FormsRule
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchPlace
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.TypedPlace
import app.albayt.core.domain.VerseFonts
import app.albayt.core.domain.VerseListLook
import app.albayt.core.domain.WordsRule
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.SearchDoor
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
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchViewModelTest {

    private val key = AyahKey(1, 2)

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) =
            AppResult.Success(Ayah(key, PAGE, emptyList(), "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"))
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

        /** The steps a chip asked for. */
        val steps = mutableListOf<SearchStep>()
        var reference: Reference? = null

        /** What finds nothing. */
        var nothing: (ManualQuery) -> Boolean = { false }

        /** Whether the search cannot be run at all. */
        var broken = false

        /** While set, a search throws it: a failure nothing in the page's code catches. */
        var breaks: Exception? = null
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
            at: SearchStep?,
        ): AppResult<SmartResult> {
            smartCalls += text to typing
            at?.let { steps += it }
            breaks?.let { throw it }
            if (broken) return AppResult.Failure(AppError.Unexpected())
            val counts = mapOf(SearchStep.AsWritten to 1, SearchStep.Attached to 1, SearchStep.AllWords to 2)
            if (reference is Reference.Ayah) return AppResult.Success(SmartResult.NOTHING)
            val other = AyahMatch(AyahKey(1, 3), listOf(WordRange(AyahKey(1, 3), 1, 1)))
            val ayahs = if (at == SearchStep.AllWords) listOf(found, other) else listOf(found)
            val step = at ?: SearchStep.Attached
            return AppResult.Success(SmartResult(step, ayahs, counts, places(at), false, emptyList()))
        }

        /** Each reading lights a number of places of its own. */
        private fun places(at: SearchStep?) = if (at == SearchStep.AsWritten) 1 else 2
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

        /** While set, the recent searches cannot be forgotten: forgetting throws what nothing catches. */
        var cannotForget = false

        override suspend fun clear() {
            check(!cannotForget) { "the recent searches cannot be forgotten" }
            saved.value = emptyList()
        }
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }

    /** The page fonts: none on the device until [arrive] brings one. */
    private class Fonts : VerseFonts {
        val asked = mutableListOf<Int>()
        private val here = MutableStateFlow<Map<Int, PageFont>>(emptyMap())
        override fun font(page: Int): Flow<PageFont> {
            asked += page
            return here.map { it[page] ?: PageFont.Fallback }.distinctUntilChanged()
        }
        fun arrive(page: Int): PageFont = PageFont.Exact(page, file = "p$page.ttf").also { here.value += page to it }
    }

    private val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))
    private val settings = AppSettings(Prefs())
    private val fonts = Fonts()
    private val sent = RecordingSink()

    private fun viewModel(search: Search, history: History = History(), from: SearchDoor? = SearchDoor.Index) =
        SearchViewModel(
            initialQuery = null,
            from = from,
            words = words,
            search = SearchQuranText(search, quran, history, TestDispatcherProvider()),
            getIndex = GetQuranIndex(quran, content),
            look = VerseListLook(settings, fonts),
            analytics = Analytics(sent),
        )

    @Test
    fun a_result_is_in_the_printed_shape_until_another_form_is_chosen_and_comes_with_its_page_s_font() =
        runAppTest {
            val model = viewModel(Search())
            model.onIntent(SearchIntent.Type("الحمد"))
            testScheduler.advanceUntilIdle()
            assertEquals(TextForm.Printed, model.state.value.form)
            assertEquals(PAGE, model.state.value.shown.single().ayah.page)
            assertEquals(mapOf<Int, PageFont>(PAGE to PageFont.Fallback), model.state.value.fonts)

            // The page's own font takes the fallback's place the moment it arrives.
            val own = fonts.arrive(PAGE)
            testScheduler.advanceUntilIdle()
            assertEquals(mapOf(PAGE to own), model.state.value.fonts)

            // Another search of the same page: its font is asked for once, however many results are on it.
            model.onIntent(SearchIntent.Type("الحمد لله"))
            testScheduler.advanceUntilIdle()
            assertEquals(listOf(PAGE), fonts.asked)
        }

    @Test
    fun a_result_as_text_is_the_whole_verse_with_the_same_word_lit_and_asks_for_no_font() = runAppTest {
        settings.setTextForm(TextForm.Bare)
        val model = viewModel(Search())
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        val found = model.state.value.shown.single()
        assertEquals(TextForm.Bare, model.state.value.form)
        // The same whole verse both ways, and the same word of it lit: the one the search named.
        assertEquals(listOf("الحمد", "لله", "رب", "العالمين"), found.bare.words)
        assertEquals("الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", found.marked.words.joinToString(" "))
        assertEquals(setOf(0), found.bare.lit)
        assertEquals(setOf(0), found.marked.lit)
        assertEquals(emptyList(), fonts.asked, "text needs no page font")

        settings.setTextForm(TextForm.Marked)
        testScheduler.advanceUntilIdle()
        assertEquals(TextForm.Marked, model.state.value.form)
        assertEquals(emptyList(), fonts.asked)
    }

    @Test
    fun choosing_the_printed_shape_over_results_brings_their_fonts_with_it() = runAppTest {
        settings.setTextForm(TextForm.Marked)
        val model = viewModel(Search())
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyMap(), model.state.value.fonts)
        settings.setTextForm(TextForm.Printed)
        testScheduler.advanceUntilIdle()
        assertEquals(TextForm.Printed, model.state.value.form)
        assertEquals(setOf(PAGE), model.state.value.fonts.keys)
    }

    @Test
    fun the_search_key_counts_the_query_once_and_typing_counts_nothing() = runAppTest {
        val model = viewModel(Search())
        "الحمد".indices.forEach { model.onIntent(SearchIntent.Type("الحمد".take(it + 1))) }
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), sent.events, "a letter is not a search")

        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        val search = "search{kind=text, results_bucket=1-10, from=index, step=attached}"
        assertEquals(listOf(search), sent.events)

        // The same words again, by the key and by leaving: it is still one search.
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.Back)
        assertEquals(listOf(search), sent.events)
        assertTrue(sent.events.none { "الحمد" in it }, "never the words")
    }

    @Test
    fun a_query_replaced_letter_by_letter_sends_nothing() = runAppTest {
        val model = viewModel(Search())
        listOf("الحمد", "الحم", "الح", "الحق", "الحقّ").forEach { text ->
            model.onIntent(SearchIntent.Type(text))
            testScheduler.advanceUntilIdle()
        }
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun emptying_the_field_after_its_results_were_shown_counts_what_was_in_it() = runAppTest {
        val model = viewModel(Search())
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.Type(""))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("search{kind=text, results_bucket=1-10, from=index, step=attached}"), sent.events)

        // The same words typed and emptied again while the search stays open are not counted again.
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.Type(""))
        assertEquals(1, sent.events.size)
    }

    @Test
    fun opening_a_result_counts_its_search_as_the_screen_showed_it_and_its_place_in_the_list() = runAppTest {
        val model = viewModel(Search(), from = SearchDoor.Reader)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.ShowLevel(SearchLevel.AllWords))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.OpenAyah("1:3"))
        val first = listOf(
            // The wider reading was on screen, with its two ayahs.
            "search{kind=text, results_bucket=1-10, from=reader, step=all_words}",
            "search_open_result{kind=text, rank=2-5}",
        )
        assertEquals(first, sent.events)

        // Coming back from the reader is not leaving: a second result is counted alone.
        model.onIntent(SearchIntent.OpenAyah("1:2"))
        assertEquals(first + "search_open_result{kind=text, rank=1}", sent.events)
        assertTrue(sent.events.none { "1:2" in it || "1:3" in it }, "never the verse")
    }

    @Test
    fun leaving_with_words_in_the_field_counts_them_and_an_empty_field_counts_nothing() = runAppTest {
        val nothing = viewModel(Search())
        nothing.onIntent(SearchIntent.Back)
        assertEquals(emptyList(), sent.events)

        val model = viewModel(Search().apply { reference = Reference.Ayah(AyahKey(1, 2)) })
        model.onIntent(SearchIntent.Type("1:2"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.Back)
        assertEquals(listOf("search{kind=reference, results_bucket=1-10, from=index}"), sent.events)
    }

    @Test
    fun a_typed_place_and_a_surah_s_name_are_counted_as_what_they_are_and_their_row_as_the_first_result() =
        runAppTest {
            val search = Search().apply { reference = Reference.Hizb(58) }
            val model = viewModel(search)
            model.onIntent(SearchIntent.Type("حزب ٥٨"))
            testScheduler.advanceUntilIdle()
            model.onIntent(SearchIntent.OpenPlace)
            testScheduler.advanceUntilIdle()
            val place = listOf(
                "search{kind=reference, results_bucket=1-10, from=index}",
                "search_open_result{kind=reference, rank=1}",
            )
            assertEquals(place, sent.events)

            sent.events.clear()
            search.reference = Reference.Surah(1)
            model.onIntent(SearchIntent.Type("الفاتحة"))
            model.onIntent(SearchIntent.Submit)
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("search{kind=surah, results_bucket=1-10, from=index}"), sent.events)
        }

    @Test
    fun a_place_opened_by_the_search_key_is_counted_like_a_tap_on_its_row() = runAppTest {
        val model = viewModel(Search().apply { reference = Reference.Ayah(AyahKey(1, 2)) })
        model.onIntent(SearchIntent.Type("1:2"))
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertEquals(
            listOf(
                "search{kind=reference, results_bucket=1-10, from=index}",
                "search_open_result{kind=reference, rank=1}",
            ),
            sent.events,
        )
    }

    @Test
    fun the_advanced_search_is_counted_as_its_own_kind_with_each_choice_that_is_set() = runAppTest {
        val search = Search().apply { nothing = { it.words == WordsMatch.Phrase } }
        val model = viewModel(search)
        model.onIntent(SearchIntent.ToggleAdvanced)
        model.onIntent(SearchIntent.Type("الحمد"))
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("search{kind=advanced, results_bucket=1-10, from=index}"), sent.events, "no choice set")

        // Three choices are changed in the panel, and the panel is closed over what they find: nothing.
        sent.events.clear()
        model.onIntent(SearchIntent.ToggleAdvanced)
        model.onIntent(SearchIntent.Choose(AdvancedSearch(words = WordsRule.Phrase)))
        model.onIntent(SearchIntent.Choose(AdvancedSearch(words = WordsRule.Phrase, exclude = "رب")))
        model.onIntent(SearchIntent.Choose(AdvancedSearch(WordsRule.Phrase, exclude = "رب", exactMarks = true)))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), sent.events, "a press in the panel is not a search")
        model.onIntent(SearchIntent.ToggleAdvanced)
        assertEquals(
            listOf(
                "search{kind=advanced, results_bucket=0, from=index}",
                "search_option{option=words}",
                "search_option{option=exclude}",
                "search_option{option=marks}",
            ),
            sent.events,
        )
    }

    @Test
    fun a_search_that_cannot_be_run_is_counted_as_the_screen_s_error_once_and_not_as_a_search() = runAppTest {
        val model = viewModel(Search().apply { broken = true })
        listOf("الحمد", "رب").forEach { text ->
            model.onIntent(SearchIntent.Type(text))
            model.onIntent(SearchIntent.Submit)
            testScheduler.advanceUntilIdle()
        }
        model.onIntent(SearchIntent.Back)
        assertTrue(model.state.value.failed)
        assertEquals(
            listOf("screen_state{screen_name=search, state=error}", "problem{kind=unexpected, part=search}"),
            sent.events,
            "where people stop, once in a visit; and why, once in a run. Never the words",
        )
    }

    @Test
    fun a_search_that_cannot_be_run_says_why_and_says_more_when_trying_again_fails() = runAppTest {
        val search = Search().apply { broken = true }
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem, "the cause's line, its button")
        // «أعد المحاولة» is the search's own key.
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertEquals(Problem.NeedsPerson(Cause.Unexpected, again = true), model.state.value.problem)
        search.broken = false
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.problem, "a search that answered says no failure")
        assertTrue(model.state.value.shown.isNotEmpty())
    }

    @Test
    fun a_search_that_throws_what_nothing_caught_shows_the_unexpected_words_and_does_not_end_the_app() = runAppTest {
        val search = Search().apply { breaks = IllegalStateException("the index cannot be read") }
        val model = viewModel(search)
        expectingFailure { failures ->
            model.onIntent(SearchIntent.Type("الحمد"))
            testScheduler.advanceUntilIdle()
            val handed = failures.seen.map { it.message }
            assertEquals(listOf(search.breaks?.message), handed, "handed to the one place, once")
        }
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem)
        assertEquals(
            listOf("screen_state{screen_name=search, state=error}", "problem{kind=unexpected, part=search}"),
            sent.events,
        )
        search.breaks = null
        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.problem)
        assertTrue(model.state.value.shown.isNotEmpty(), "«أعد المحاولة» searches again")
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun with_nothing_in_the_field_a_failure_is_the_shell_s_to_say_and_the_page_sends_nothing() = runAppTest {
        val history = History().apply { cannotForget = true }
        val heard = mutableListOf<Cause>()
        val shell = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val model = viewModel(Search(), history)
        expectingFailure {
            model.onIntent(SearchIntent.ForgetRecent)
            testScheduler.advanceUntilIdle()
        }
        assertNull(model.state.value.problem, "the page shows its recent searches: it has no place for the words")
        assertEquals(listOf(Cause.Unexpected), heard, "so the shell says them, over the page")
        assertEquals(emptyList(), sent.events, "and the problem is counted where it is said")
        shell.cancel()
    }

    @Test
    fun a_search_opened_through_no_door_that_is_known_counts_neither_its_queries_nor_the_results_opened() =
        runAppTest {
            val search = Search()
            val model = viewModel(search, from = null)
            model.onIntent(SearchIntent.Type("الحمد"))
            model.onIntent(SearchIntent.Submit)
            testScheduler.advanceUntilIdle()
            model.onIntent(SearchIntent.OpenAyah("1:2"))
            assertEquals(emptyList(), sent.events, "an opened result is never counted without its search")

            // Nor the row of a place that was typed.
            search.reference = Reference.Hizb(58)
            model.onIntent(SearchIntent.Type("حزب ٥٨"))
            testScheduler.advanceUntilIdle()
            model.onIntent(SearchIntent.OpenPlace)
            testScheduler.advanceUntilIdle()
            model.onIntent(SearchIntent.Back)
            assertEquals(emptyList(), sent.events)
        }

    @Test
    fun every_letter_searches_at_once_and_submitting_keeps_it_in_the_recent_searches() = runAppTest {
        val search = Search()
        val history = History()
        val model = viewModel(search, history)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.runCurrent()
        assertEquals("الحمد" to true, search.smartCalls.single(), "no pause before it")
        assertEquals(SearchLevel.Attached, model.state.value.level, "with what is attached to it")
        assertEquals(setOf(0), model.state.value.shown.single().highlighted)

        model.onIntent(SearchIntent.Submit)
        testScheduler.advanceUntilIdle()
        assertEquals("الحمد" to false, search.smartCalls.last(), "submitting runs it as finished")
        assertEquals(listOf("الحمد"), model.state.value.recent)
    }

    @Test
    fun the_word_as_typed_is_one_tap_away_and_says_its_own_places() = runAppTest {
        val search = Search()
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        assertEquals(2, model.state.value.places)
        model.onIntent(SearchIntent.ShowLevel(SearchLevel.AsWritten))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(SearchStep.AsWritten), search.steps)
        assertEquals(SearchLevel.AsWritten, model.state.value.level)
        assertEquals(1, model.state.value.places)

        // The next word is answered with what is attached to it again.
        model.onIntent(SearchIntent.Type("الحمد لله"))
        testScheduler.advanceUntilIdle()
        assertEquals(SearchLevel.Attached, model.state.value.level)
    }

    @Test
    fun the_wider_reading_of_the_simple_search_is_one_tap_away() = runAppTest {
        val search = Search()
        val model = viewModel(search)
        model.onIntent(SearchIntent.Type("الحمد"))
        testScheduler.advanceUntilIdle()
        model.onIntent(SearchIntent.ShowLevel(SearchLevel.AllWords))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(SearchStep.AllWords), search.steps)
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

    private companion object {
        /** The page the fake Quran prints every ayah on. */
        const val PAGE = 1
    }
}
