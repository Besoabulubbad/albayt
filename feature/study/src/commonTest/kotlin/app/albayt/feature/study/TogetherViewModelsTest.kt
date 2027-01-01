package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ComparedSide
import app.albayt.core.domain.Findings
import app.albayt.core.domain.KeptOfAyah
import app.albayt.core.domain.Notes
import app.albayt.core.domain.RootNotes
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.StudySearching
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.FoundForm
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.Neighbour
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.Neighbours
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyah
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.quran.StudyFound
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Words together (design v10 C3, Q8b, Q1c, Q7e): what each page reads, opens and keeps. */
@OptIn(ExperimentalCoroutinesApi::class)
class TogetherViewModelsTest {
    private val quran = KeptQuran()
    private val actions = AyahActions(quran, KeptCollections())
    private val look = VerseListLook(AppSettings(KeptPrefs()), KeptFonts())
    private val kept = StudyWordsInMemory()
    private val sent = RecordingSink()
    private val sabr = StudyWord.Form("صَبْر", "صبر")
    private val salah = StudyWord.Form("صَلَوٰة", "صلو")
    private fun at(ayah: Int, first: Int = 1, last: Int = first) = WordRange(AyahKey(2, ayah), first, last)

    private val before = StudyWord.Beside(sabr, WordSide.Before, Neighbour.Word(salah))
    private val opens = StudyWord.Beside(sabr, WordSide.Before, Neighbour.Edge)
    private val run = StudyWord.Run(at(3, 1, 3))
    private val like = (10..40).map { SimilarAyah(AyahKey(2, it), 4, listOf(at(it, 1, 3))) }
    private val study = FewWords(
        places = mapOf(sabr to (1..9).map { at(it, 2) }, run to listOf(at(3, 1, 3), at(5, 1, 3))),
        together = FewTogether(
            neighbours = mapOf(
                sabr to
                    Neighbours(listOf(NeighbourCount(before, 6), NeighbourCount(opens, 3)), emptyList(), emptyList()),
            ),
            alike = mapOf(
                AyahKey(2, 3) to SimilarAyahs(listOf(at(3, 1, 3)), like),
                AyahKey(2, 4) to SimilarAyahs(listOf(at(4, 2, 3)), like.take(1)),
            ),
            runs = (1..30).map { SharedRun(StudyWord.Run(at(it, 1, 3)), 2) },
        ),
    )
    private val studying by lazy { Studying(quran, study, verses(quran), actions, kept) }

    private val rootNotes by lazy { RootNotes(RootNotesInMemory(), TestDispatcherProvider()) }

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    private fun TestScope.ayahPage(key: StudyAyahKey): AyahStudyViewModel {
        val parts = StudyParts(StudyPartsInMemory(), actions)
        val findings = Findings(verses(quran), FindingsInMemory(), actions, TestDispatcherProvider())
        val mine = KeptOfAyah(Notes(quran, KeptNotes(), TestDispatcherProvider()), actions, parts, findings)
        val clock = StudyClock(Instant.parse("2027-01-02T12:00:00Z"))
        return AyahStudyViewModel(key, studying, actions, parts, mine, clock, look, Analytics(sent)).also { idle() }
    }

    // C3

    @Test
    fun a_word_s_neighbours_come_with_its_page_and_each_opens_its_places() = runAppTest {
        val model = WordStudyViewModel(sabr.code, studying, actions, rootNotes, look, Analytics(sent)).also { idle() }
        assertEquals(2, model.state.value.word.dataOrNull?.neighbours?.before?.size)
        model.onIntent(WordStudyIntent.Show(WordPart.Beside))
        assertEquals(WordPart.Beside, model.state.value.part)
        model.onIntent(WordStudyIntent.OpenSide(WordSide.Before))
        assertEquals(WordStudyEffect.Navigate(StudyBesideKey(sabr.code, "before")), model.effects.first())

        val all = BesideViewModel(StudyBesideKey(sabr.code, "before"), studying, Analytics(sent)).also { idle() }
        assertEquals(listOf(6, 3), all.state.value.rows.dataOrNull?.map { it.count })
        all.onIntent(BesideIntent.Open(before))
        assertEquals(BesideEffect.Navigate(StudyWordKey(before.code)), all.effects.first())
        assertEquals(emptyList(), sent.events, "nothing of what is studied is counted")
    }

    @Test
    fun a_list_of_neighbours_that_cannot_be_read_says_so_and_is_read_again() = runAppTest {
        study.broken = true
        val model = BesideViewModel(StudyBesideKey(sabr.code, "before"), studying, Analytics(sent)).also { idle() }
        assertIs<ScreenState.Error>(model.state.value.rows)
        assertNotNull(model.state.value.problem)
        study.broken = false
        model.onIntent(BesideIntent.Retry)
        idle()
        assertEquals(2, model.state.value.rows.dataOrNull?.size)
        assertNull(model.state.value.problem)
        val nothing = BesideViewModel(StudyBesideKey("nothing", "before"), studying, Analytics(sent)).also { idle() }
        assertNotNull(nothing.state.value.problem, "a word that is none")
    }

    // Q8b

    @Test
    fun the_ayahs_like_an_ayah_are_read_when_they_are_asked_for_and_as_they_are_scrolled_to() = runAppTest {
        val model = ayahPage(StudyAyahKey(2, 3))
        assertNull(model.state.value.alike)
        model.onIntent(AyahStudyIntent.Part(AyahPart.Alike))
        idle()
        val alike = assertNotNull(model.state.value.alike)
        assertEquals(31, alike.ayahs.size)
        assertEquals((0..2).toSet(), alike.card.highlighted, "what is shared is lit in the ayah itself")
        assertEquals((0..5).toSet(), model.state.value.shown.keys)
        model.onIntent(AyahStudyIntent.Near(0))
        idle()
        assertEquals((0..30).toSet(), model.state.value.shown.keys)
        model.onIntent(AyahStudyIntent.OpenAlike(AyahKey(2, 10)))
        assertEquals(AyahStudyEffect.Navigate(StudyAyahKey(2, 10, alike = true)), model.effects.first())
    }

    @Test
    fun the_part_stays_open_as_the_arrows_turn_and_each_ayah_has_its_own_like() = runAppTest {
        val model = ayahPage(StudyAyahKey(2, 3, alike = true))
        idle()
        assertEquals(AyahPart.Alike, model.state.value.part)
        assertEquals(31, model.state.value.alike?.ayahs?.size)
        model.onIntent(AyahStudyIntent.Turn(AyahKey(2, 4)))
        idle()
        assertEquals(1, model.state.value.alike?.ayahs?.size)
        assertEquals(AyahKey(2, 4), model.state.value.alike?.card?.ayah?.key)
        assertEquals(setOf(0), model.state.value.shown.keys)
        model.onIntent(AyahStudyIntent.Turn(AyahKey(2, 5)))
        idle()
        assertEquals(0, model.state.value.alike?.ayahs?.size, "an ayah like no other")
        model.onIntent(AyahStudyIntent.Part(AyahPart.Words))
        model.onIntent(AyahStudyIntent.Turn(AyahKey(2, 4)))
        idle()
        assertNull(model.state.value.alike, "not read while its part is closed")
    }

    // «الآيات المتشابهة»

    @Test
    fun the_shared_runs_are_read_as_they_are_scrolled_to_and_a_study_keeps_the_ayahs_of_one() = runAppTest {
        val model = AlikeViewModel(studying, look, Analytics(sent)).also { idle() }
        assertEquals(30, model.state.value.runs.dataOrNull?.size)
        assertEquals((0..2).toSet(), model.state.value.shown.getValue(0).highlighted)
        model.onIntent(AlikeIntent.Near(29))
        idle()
        assertEquals((0..29).toSet(), model.state.value.shown.keys)
        model.onIntent(AlikeIntent.Open(run))
        assertEquals(AlikeEffect.Navigate(StudyWordKey(run.code)), model.effects.first())

        actions.newCollection("الأمر", emptyList())
        val id = actions.studies().first().first { it.name == "الأمر" }.id
        val page = WordStudyViewModel(run.code, studying, actions, rootNotes, look, Analytics(sent)).also { idle() }
        page.onIntent(WordStudyIntent.ToStudy)
        idle()
        page.onIntent(WordStudyIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(2, actions.studies().first().single { it.id == id }.verseCount)
        assertEquals(emptyList(), kept.words(id).first(), "a run is a way to ayahs, not a word of a study")
    }

    @Test
    fun runs_that_cannot_be_read_say_so_and_are_read_again() = runAppTest {
        study.broken = true
        val model = AlikeViewModel(studying, look, Analytics(sent)).also { idle() }
        assertIs<ScreenState.Error>(model.state.value.runs)
        study.broken = false
        model.onIntent(AlikeIntent.Retry)
        idle()
        assertEquals(30, model.state.value.runs.dataOrNull?.size)
    }

    // Q7e

    /** «الصلاة» is in ayahs 1 to 30 and «الزكاة» in 25 to 40, one place in each. */
    private val searches = FewSearches(FoundGroups(listOf(FoundForm(listOf(salah), listOf(at(1)))), emptyList())) {
        fun ayahs(text: String): Set<Int> = when (text) {
            "الصلاة" -> (1..30).toSet()
            "الزكاة" -> (25..40).toSet()
            else -> emptySet()
        }
        var found = ayahs(it.first.text)
        it.added.forEach { added -> found = found intersect ayahs(added.word.text) }
        it.without?.let { left -> found = found - ayahs(left.text) }
        if (found.isEmpty()) StudyFound.NOTHING else foundAt(found.sorted().map { ayah -> at(ayah) })
    }

    private fun TestScope.compare(opened: String? = null) =
        CompareViewModel(
            opened,
            StudySearching(searches, quran, actions, kept),
            studying,
            actions,
            look,
            Analytics(sent),
        )
            .also { idle() }

    private fun CompareViewModel.sizes() = ComparedSide.entries.map { state.value.compared?.ayahs?.get(it) }

    @Test
    fun two_words_are_compared_once_both_are_typed_and_part_the_ayahs_in_three() = runAppTest {
        val model = compare()
        assertTrue(model.state.value.isMissing)
        model.onIntent(CompareIntent.TypeFirst("الصلاة"))
        idle()
        assertNull(model.state.value.compared, "one word has nothing to be compared with")
        assertEquals(emptyList(), searches.asked)
        model.onIntent(CompareIntent.TypeSecond("الزكاة"))
        idle()
        val compared = assertNotNull(model.state.value.compared)
        assertEquals(listOf(30, 16), listOf(compared.first.ayahs, compared.second.ayahs))
        assertEquals(listOf<Int?>(6, 24, 10), model.sizes())
        assertEquals(6, model.state.value.found.counts.dataOrNull?.ayahs, "«معًا» is open")
        model.onIntent(CompareIntent.Show(ComparedSide.Second))
        idle()
        assertEquals(10, model.state.value.found.counts.dataOrNull?.ayahs)
        assertEquals((31..36).toSet(), model.state.value.found.shown.values.map { it.ayah.key.ayah }.toSet())
        model.onIntent(CompareIntent.TypeSecond(""))
        idle()
        assertNull(model.state.value.compared)
        assertEquals(emptyList(), model.state.value.found.lines)
        assertTrue(sent.events.none { "الصلاة" in it }, "no event says what was compared")
    }

    @Test
    fun one_way_is_taken_for_both_words_and_the_page_is_found_again_as_it_stood() = runAppTest {
        val model = compare()
        model.onIntent(CompareIntent.TypeFirst("الصلاة"))
        model.onIntent(CompareIntent.TypeSecond("الزكاة"))
        idle()
        model.onIntent(CompareIntent.Choose(open = true))
        idle()
        assertEquals(listOf<Int?>(30, 16), model.state.value.ways?.map { it.places[WordWay.Root] })
        model.onIntent(CompareIntent.Take(WordWay.Root))
        idle()
        assertEquals(
            listOf(WordWay.Root, WordWay.Root),
            listOf(model.state.value.first.way, model.state.value.second.way),
        )
        val again = compare(model.state.value.search.code)
        assertEquals(model.state.value.search, again.state.value.search)
        assertEquals(listOf<Int?>(6, 24, 10), again.sizes())
    }

    @Test
    fun a_name_opens_its_word_and_one_that_gathers_several_opens_what_it_finds() = runAppTest {
        val model = compare()
        model.onIntent(CompareIntent.TypeFirst("الصلاة"))
        model.onIntent(CompareIntent.TypeSecond("الزكاة"))
        idle()
        drop(model)
        model.onIntent(CompareIntent.OpenFirst)
        assertEquals(CompareEffect.Navigate(StudyWordKey(salah.code)), model.effects.first())
        model.onIntent(CompareIntent.Take(WordWay.AsTyped))
        idle()
        drop(model)
        model.onIntent(CompareIntent.OpenSecond)
        val alone = StudySearch(model.state.value.second)
        assertEquals(CompareEffect.Navigate(StudyFoundKey(alone.code)), model.effects.first())
    }

    /** The word that the list goes to its top, once for each list that was shown. */
    private suspend fun drop(model: CompareViewModel) = assertEquals(CompareEffect.ToList, model.effects.first())

    @Test
    fun an_open_list_is_looked_at_kept_and_walked_as_a_result_is() = runAppTest {
        val model = compare()
        model.onIntent(CompareIntent.TypeFirst("الصلاة"))
        model.onIntent(CompareIntent.TypeSecond("الزكاة"))
        idle()
        drop(model)
        model.onIntent(CompareIntent.InList(FoundIntent.OpenAyah(AyahKey(2, 25))))
        assertEquals(CompareEffect.Navigate(MushafKey(verseKey = "2:25")), model.effects.first())
        actions.newCollection("الصلاة", emptyList())
        val id = actions.studies().first().first { it.name == "الصلاة" }.id
        model.onIntent(CompareIntent.InList(FoundIntent.KeepSearch))
        idle()
        model.onIntent(CompareIntent.InList(FoundIntent.Picked(StudyPicked.In(id))))
        idle()
        val search = ComparedSide.Together.of(model.state.value.first, model.state.value.second)
        assertEquals(listOf<StudyWord>(StudyWord.Search(search)), kept.words(id).first().map { it.word })
        assertEquals(listOf("الصلاة"), model.state.value.found.keptIn)
        model.onIntent(CompareIntent.Show(ComparedSide.First))
        idle()
        assertEquals(emptyList(), model.state.value.found.keptIn, "the next list is another search")
    }

    @Test
    fun a_list_with_no_ayah_is_empty_and_what_cannot_be_read_is_read_again() = runAppTest {
        val model = compare()
        model.onIntent(CompareIntent.TypeFirst("الصلاة"))
        model.onIntent(CompareIntent.TypeSecond("الصلاة"))
        idle()
        model.onIntent(CompareIntent.Show(ComparedSide.First))
        idle()
        assertEquals(ScreenState.Empty, model.state.value.found.counts)
        searches.broken = true
        model.onIntent(CompareIntent.TypeSecond("الزكاة"))
        idle()
        assertNotNull(model.state.value.problem)
        searches.broken = false
        model.onIntent(CompareIntent.Retry)
        idle()
        assertNull(model.state.value.problem)
        assertEquals(24, model.state.value.found.counts.dataOrNull?.ayahs)
    }
}
