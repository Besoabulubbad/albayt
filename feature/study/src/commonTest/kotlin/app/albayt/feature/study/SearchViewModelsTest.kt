package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.StudySearching
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.FoundForm
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.FoundShape
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.quran.StudyFound
import app.albayt.core.quran.StudyMatch
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The advanced search's pages (design v10 Q7a, Q7, Q7b, Q7c) over the real use cases, with an engine that finds what
 * each test says: what the engine itself finds is proven over the whole Quran (docs/testing/search.md).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelsTest {

    private val quran = KeptQuran()
    private val actions = AyahActions(quran, KeptCollections())
    private val look = VerseListLook(AppSettings(KeptPrefs()), KeptFonts())
    private val kept = StudyWordsInMemory()
    private val sent = RecordingSink()

    /** Fifty ayahs of البقرة, the first of them twice, and two of الملك. */
    private val places = listOf(WordRange(AyahKey(2, 1), 1, 1), WordRange(AyahKey(2, 1), 3, 3)) +
        (2..50).map { WordRange(AyahKey(2, it), 2, 2) } + listOf(3, 4).map { WordRange(AyahKey(67, it), 1, 1) }
    private val salah = StudyWord.Form("صَلَوٰة", "صلو")
    private val musalli = StudyWord.Form("مُصَلِّين", "صلو")
    private val groups = FoundGroups(
        forms = listOf(FoundForm(listOf(salah), places.drop(1)), FoundForm(listOf(musalli), places.take(1))),
        shapes = listOf(FoundShape("صلوة", places)),
    )

    /** What a search finds here: nothing once it asks for «الصيام» too, or for its second word right after. */
    private val searches = FewSearches(groups, listOf(MushafWriting("الصلوة", 58))) { search ->
        val nowhere = (search.first.way == WordWay.AsDrawn && search.first.text != "الصلوة") ||
            search.added.any { it.word.text == "الصيام" || it.tie == WordTie.RightAfter }
        if (search.first.isBlank || nowhere) StudyFound.NOTHING else foundAt(places)
    }
    private val searching by lazy { StudySearching(searches, quran, actions, kept) }
    private val studying by lazy { Studying(quran, FewWords(), verses(quran), actions, kept) }

    /** «٢:٥» is the ayah it says, and a number alone is an ayah of the surah it is asked in. */
    private val byName = AyahByName { text, surah ->
        val numbers = text.split(":").mapNotNull { it.trim().toIntOrNull() }
        val key = when (numbers.size) {
            2 -> AyahKey(numbers[0], numbers[1])
            1 -> surah?.let { AyahKey(it, numbers[0]) }
            else -> null
        }
        AppResult.Success(key)
    }

    private val one = StudySearch(SoughtWord("الصلاة"))

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()
    private fun TestScope.start() = SearchStartViewModel(searching, Analytics(sent)).also { idle() }
    private fun TestScope.conditions(opened: String? = null) =
        ConditionsViewModel(opened, searching, byName, Analytics(sent)).also { idle() }
    private fun TestScope.found(search: StudySearch = one) = found(search.code)
    private fun TestScope.found(code: String) =
        FoundViewModel(code, searching, studying, actions, look, Analytics(sent)).also { idle() }

    private suspend fun study(name: String = "الصلاة"): String {
        actions.newCollection(name, emptyList())
        return actions.studies().first().first { it.name == name }.id
    }

    private val FoundViewModel.counts get() = assertNotNull(state.value.counts.dataOrNull)
    private val FoundViewModel.verses get() = state.value.lines.filterIsInstance<FoundLine.Verse>()

    // Q7a

    @Test
    fun each_way_to_begin_opens_the_conditions_already_set_for_it() = runAppTest {
        val model = start()
        assertEquals(ScreenState.Empty, model.state.value.kept)
        SearchStart.entries.forEach { begin ->
            model.onIntent(SearchStartIntent.Start(begin))
            assertEquals(SearchStartEffect.Navigate(StudySearchKey(begin.search.code)), model.effects.first())
        }
        model.onIntent(SearchStartIntent.Compare)
        assertEquals(SearchStartEffect.Navigate(StudyCompareKey()), model.effects.first())
        val together = conditions(SearchStart.Together.search.code).state.value.search
        assertEquals(1, together.added.size, "the second word's card is there to be typed in")
        assertEquals(WordWay.AsTyped, conditions(SearchStart.Phrase.search.code).state.value.search.first.way)
    }

    @Test
    fun a_kept_search_says_what_it_finds_today_and_one_run_again_comes_first() = runAppTest {
        val id = study()
        val other = one.copy(area = SearchArea.Juz(1))
        kept.setKept(id, StudyWord.Search(one), kept = true)
        kept.setKept(id, StudyWord.Search(other), kept = true)
        val model = start()
        val rows = assertNotNull(model.state.value.kept.dataOrNull)
        assertEquals(listOf("الصلاة", "الصلاة"), rows.map { it.studyName })
        assertEquals(listOf(52, 53), rows.first().let { listOf(it.ayahs, it.places) })
        kept.now = Instant.fromEpochMilliseconds(9_000)
        model.onIntent(SearchStartIntent.Run(rows.last()))
        idle()
        assertEquals(SearchStartEffect.Navigate(StudyFoundKey(rows.last().search.code)), model.effects.first())
        assertEquals(rows.last().search, model.state.value.kept.dataOrNull?.first()?.search)
    }

    // Q7, Q7b

    @Test
    fun the_button_counts_what_the_conditions_find_once_the_typing_pauses() = runAppTest {
        val model = conditions()
        assertNull(model.state.value.found)
        "الصلاة".indices.forEach { end ->
            model.onIntent(ConditionsIntent.Type(WordAt.First, "الصلاة".take(end + 1)))
            advanceTimeBy(50)
        }
        assertEquals(emptyList(), searches.asked, "nothing is counted between two letters")
        idle()
        assertEquals(listOf(one), searches.asked)
        assertEquals(52, model.state.value.found)
        model.onIntent(ConditionsIntent.Show)
        assertEquals(ConditionsEffect.Navigate(StudyFoundKey(one.code)), model.effects.first())
        // Nothing of the search is in what is counted.
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun a_word_is_added_tied_and_taken_out_and_an_empty_one_is_no_condition() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.AddWord)
        idle()
        assertEquals(52, model.state.value.found, "a card with nothing in it changes nothing")
        model.onIntent(ConditionsIntent.Type(WordAt.Added(0), "الزكاة"))
        model.onIntent(ConditionsIntent.Sheet(ConditionSheet.Tie(0)))
        model.onIntent(ConditionsIntent.Tie(0, WordTie.RightAfter))
        idle()
        assertEquals(listOf(AddedWord(SoughtWord("الزكاة"), WordTie.RightAfter)), model.state.value.search.added)
        assertNull(model.state.value.sheet, "a choice closes its sheet")
        assertEquals(0, model.state.value.found)
        model.onIntent(ConditionsIntent.RemoveWord(0))
        idle()
        assertEquals(one, model.state.value.search)
        assertEquals(52, model.state.value.found)
    }

    @Test
    fun each_way_of_a_word_has_its_count_and_the_mushaf_s_writing_is_one_press_away() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.Sheet(ConditionSheet.Ways(WordAt.First)))
        idle()
        val ways = assertNotNull(model.state.value.ways)
        assertEquals(0, ways.places[WordWay.AsDrawn])
        assertEquals(53, ways.places[WordWay.AllForms])
        assertNull(ways.places[WordWay.Marked], "no mark was typed")
        assertEquals(listOf(MushafWriting("الصلوة", 53)), ways.writings, "with what a press of it finds")
        model.onIntent(ConditionsIntent.TakeDrawn(WordAt.First, "الصلوة"))
        idle()
        assertEquals(SoughtWord("الصلوة", WordWay.AsDrawn), model.state.value.search.first)
        model.onIntent(ConditionsIntent.Take(WordAt.First, WordWay.Root))
        idle()
        assertEquals(WordWay.Root, model.state.value.search.first.way)
        assertEquals(ConditionSheet.Ways(WordAt.First), model.state.value.sheet, "the ways stay to be compared")
    }

    @Test
    fun the_word_left_out_is_typed_in_its_sheet_and_its_ways_are_counted_as_it_is_typed() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.Sheet(ConditionSheet.Without))
        idle()
        assertEquals(emptyMap(), model.state.value.ways?.places)
        model.onIntent(ConditionsIntent.Type(WordAt.Without, "الصوم"))
        idle()
        assertEquals(53, model.state.value.ways?.places?.get(WordWay.AllForms))
        assertEquals(SoughtWord("الصوم"), model.state.value.search.without)
    }

    @Test
    fun surahs_are_chosen_together_and_the_last_one_taken_out_is_the_whole_quran_again() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.TurnSurah(67))
        model.onIntent(ConditionsIntent.TurnSurah(2))
        assertEquals(SearchArea.Surahs(setOf(2, 67)), model.state.value.search.area)
        model.onIntent(ConditionsIntent.TurnSurah(67))
        model.onIntent(ConditionsIntent.TurnSurah(2))
        assertEquals(SearchArea.WholeQuran, model.state.value.search.area)
    }

    @Test
    fun from_an_ayah_to_an_ayah_is_taken_in_the_mushaf_s_order_whichever_was_typed_first() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.Sheet(ConditionSheet.Ayahs))
        model.onIntent(ConditionsIntent.TypeAyahs("2:9", "nothing"))
        idle()
        assertNull(model.state.value.ayahs.toKey)
        model.onIntent(ConditionsIntent.KeepAyahs)
        assertEquals(SearchArea.WholeQuran, model.state.value.search.area, "one ayah is no range")
        model.onIntent(ConditionsIntent.TypeAyahs("2:9", "4"))
        idle()
        model.onIntent(ConditionsIntent.KeepAyahs)
        assertEquals(SearchArea.Ayahs(AyahKey(2, 4), AyahKey(2, 9)), model.state.value.search.area)
        assertNull(model.state.value.sheet)
    }

    @Test
    fun conditions_that_cannot_be_counted_say_so_and_are_counted_again() = runAppTest {
        searches.broken = true
        val model = conditions(one.code)
        assertNotNull(model.state.value.problem)
        searches.broken = false
        model.onIntent(ConditionsIntent.Retry)
        idle()
        assertNull(model.state.value.problem)
        assertEquals(52, model.state.value.found)
        assertEquals(one, model.state.value.search, "what was typed is still there")
    }

    @Test
    fun the_simple_search_takes_the_first_word_with_it() = runAppTest {
        val model = conditions(one.code)
        model.onIntent(ConditionsIntent.Simple)
        assertEquals(ConditionsEffect.Simple("الصلاة"), model.effects.first())
        val empty = conditions()
        empty.onIntent(ConditionsIntent.Simple)
        assertEquals(ConditionsEffect.Simple(null), empty.effects.first())
    }

    // Q7c

    @Test
    fun the_whole_result_is_counted_at_once_and_its_ayahs_are_read_as_the_list_comes_to_them() = runAppTest {
        val model = found()
        assertEquals(FoundCounts(ayahs = 52, places = 53, surahs = 2), model.counts)
        assertEquals(52, model.state.value.lines.size)
        assertEquals(FoundPart.SCREENFUL, model.state.value.shown.size)
        assertEquals(2, model.verses.first().hit.ranges.size, "both places of one ayah are lit in it")
        model.onIntent(FoundIntent.Near(30))
        idle()
        assertTrue(model.verses.subList(30, 45).all { it.hit in model.state.value.shown })
    }

    @Test
    fun the_same_result_is_looked_at_by_surah_by_form_and_by_writing() = runAppTest {
        val model = found()
        model.onIntent(FoundIntent.Look(FoundLook.BySurah))
        idle()
        assertEquals(
            listOf(
                FoundLine.Part(PartName.Surah(2), 50, open = false),
                FoundLine.Part(PartName.Surah(67), 2, open = false),
            ),
            model.state.value.lines,
        )
        assertEquals(FoundEffect.ToTop, model.effects.first())
        model.onIntent(FoundIntent.Turn(PartName.Surah(67)))
        assertEquals(listOf(AyahKey(67, 3), AyahKey(67, 4)), model.verses.map { it.hit.key })

        model.onIntent(FoundIntent.Look(FoundLook.ByForm))
        idle()
        val forms = model.state.value.lines.filterIsInstance<FoundLine.Part>()
        assertEquals(listOf(52, 1), forms.map { it.count }, "the places of the two forms are all of them")
        // The ayah that has both forms is lit, under each, at that form's own place.
        model.onIntent(FoundIntent.Turn(forms.last().name))
        assertEquals(listOf(places.first()), model.verses.single().hit.ranges)

        model.onIntent(FoundIntent.Look(FoundLook.ByShape))
        idle()
        assertEquals(FoundLine.Part(PartName.Shape("صلوة"), 53, open = true), model.state.value.lines.first())
        assertEquals(52, model.verses.size, "a heading by itself is open")
        model.onIntent(FoundIntent.Look(FoundLook.InOrder))
        idle()
        assertEquals(52, model.verses.size)
    }

    @Test
    fun an_ayah_shown_beside_another_stands_on_its_own_side_of_it() = runAppTest {
        val (two, three, four) = listOf(2, 3, 4).map { WordRange(AyahKey(2, it), 1, 1) }
        val beside = FewSearches {
            val (before, match, after) = listOf(two, three, four).map { foundAt(listOf(it)).ayahs.single().match }
            StudyFound(listOf(StudyMatch(match, listOf(before, after))), listOf(three))
        }
        val model = FoundViewModel(
            one.code,
            StudySearching(beside, quran, actions, kept),
            studying,
            actions,
            look,
            Analytics(sent),
        ).also { idle() }
        assertEquals(listOf(Beside.Before, null, Beside.After), model.verses.map { it.beside })
        assertEquals(1, model.counts.ayahs, "what is shown beside an ayah is not counted")
    }

    @Test
    fun the_search_itself_is_kept_in_a_study_and_the_page_says_where() = runAppTest {
        val id = study()
        val model = found()
        model.onIntent(FoundIntent.Keep(asking = true))
        assertTrue(model.state.value.keeping)
        model.onIntent(FoundIntent.KeepSearch)
        idle()
        model.onIntent(FoundIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(listOf<StudyWord>(StudyWord.Search(one)), kept.words(id).first().map { it.word })
        assertEquals(listOf("الصلاة"), model.state.value.keptIn)
        model.onIntent(FoundIntent.Walk)
        assertEquals(
            FoundEffect.Navigate(StudyWalkKey(StudyWord.Search(one).code)),
            model.effects.first(),
        )
    }

    @Test
    fun its_ayahs_go_in_a_study_together_and_only_they_come_out_again() = runAppTest {
        val id = study()
        actions.setCollected(listOf(AyahKey(2, 7)), id, true)
        val model = found()
        model.onIntent(FoundIntent.KeepAyahs)
        idle()
        model.onIntent(FoundIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(52, actions.studies().first().single { it.id == id }.verseCount)
        assertEquals(setOf(id), model.state.value.pick?.holding)
        model.onIntent(FoundIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(1, actions.studies().first().single { it.id == id }.verseCount, "the one it had before stays")
    }

    @Test
    fun a_search_that_finds_nothing_offers_the_nearest_ones_that_do() = runAppTest {
        val model = found(one.copy(added = listOf(AddedWord(SoughtWord("الزكاة"), WordTie.RightAfter))))
        assertEquals(ScreenState.Empty, model.state.value.counts)
        val looser = model.state.value.looser
        assertTrue(looser.isNotEmpty() && looser.all { it.ayahs > 0 })
        model.onIntent(FoundIntent.Take(looser.first()))
        assertEquals(FoundEffect.Replace(StudyFoundKey(looser.first().search.code)), model.effects.first())
    }

    @Test
    fun a_result_that_cannot_be_read_says_so_and_is_read_again_and_a_code_of_nothing_is_gone() = runAppTest {
        searches.broken = true
        val model = found()
        assertIs<ScreenState.Error>(model.state.value.counts)
        searches.broken = false
        model.onIntent(FoundIntent.Retry)
        idle()
        assertEquals(52, model.counts.ayahs)
        assertNull(found("nothing").state.value.search)
        assertTrue(sent.events.none { "الصلاة" in it }, "no event says what was searched for")
    }
}
