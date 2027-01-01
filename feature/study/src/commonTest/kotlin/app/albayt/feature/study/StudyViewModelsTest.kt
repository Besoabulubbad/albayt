package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.FindingVisit
import app.albayt.core.domain.Findings
import app.albayt.core.domain.KeptOfAyah
import app.albayt.core.domain.Notes
import app.albayt.core.domain.RootNotes
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.RootNoteKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.testing.underTheNet
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.SectionNaming
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The pages of «دراسة» (design v10 Q8, C1, C1b, C5) over the real use cases, with a small Quran and what a person
 * keeps in memory: what each shows, where each press leads, and what is kept of a walk. What has dispatchers is made
 * inside each test, so it keeps that test's time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelsTest {

    private val quran = KeptQuran()
    private val collections = KeptCollections()
    private val actions = AyahActions(quran, collections)
    private val settings = AppSettings(KeptPrefs())
    private val fonts = KeptFonts()
    private val look = VerseListLook(settings, fonts)
    private val kept = StudyWordsInMemory()
    private val noted = KeptNotes()
    private val notes by lazy { Notes(quran, noted, TestDispatcherProvider()) }
    private val sent = RecordingSink()

    /** «صَبْر» in fifty ayahs of البقرة and two of الملك, twice in the first; one other form of its root, once. */
    private val sabr = StudyWord.Form("صَبْر", "صبر")
    private val sabir = StudyWord.Form("صَابِر", "صبر")
    private val alone = StudyWord.Written("لَهُمْ")
    private val sabrPlaces = listOf(WordRange(AyahKey(2, 1), 1, 1), WordRange(AyahKey(2, 1), 3, 3)) +
        (2..50).map { WordRange(AyahKey(2, it), 2, 2) } + listOf(3, 4).map { WordRange(AyahKey(67, it), 1, 1) }
    private val study = FewWords(
        mapOf(
            sabr to sabrPlaces,
            sabir to listOf(WordRange(AyahKey(2, 1), 2, 2)),
            alone to listOf(WordRange(AyahKey(114, 6), 1, 1)),
        ),
    )
    private val studying by lazy { Studying(quran, study, verses(quran), actions, kept) }
    private val clock = StudyClock(Instant.parse("2027-01-02T12:00:00Z"))
    private val partsKept = StudyPartsInMemory(
        { collections.named() },
    ) { id, key -> collections.addAll(id, listOf(key)) }
    private val parts = StudyParts(partsKept, actions)
    private val findings by lazy {
        Findings(verses(quran), FindingsInMemory(clock.at) { collections.named() }, actions, TestDispatcherProvider())
    }
    private val rootNotes by lazy { RootNotes(RootNotesInMemory(), TestDispatcherProvider()) }

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    private fun TestScope.ayahPage(key: AyahKey, alike: Boolean = false) =
        AyahStudyViewModel(
            StudyAyahKey(key.surah, key.ayah, alike),
            studying,
            actions,
            parts,
            KeptOfAyah(notes, actions, parts, findings),
            clock,
            look,
            Analytics(sent),
        ).also { idle() }

    private fun TestScope.wordPage(word: StudyWord) = wordPage(word.code)
    private fun TestScope.wordPage(code: String) =
        WordStudyViewModel(code, studying, actions, rootNotes, look, Analytics(sent)).also { idle() }

    private fun TestScope.walk(word: StudyWord, studyId: String? = null) =
        WalkViewModel(StudyWalkKey(word.code, studyId), studying, actions, notes, parts, look, Analytics(sent))
            .also { idle() }

    private val AyahStudyViewModel.studied get() = assertNotNull(state.value.ayah.dataOrNull)
    private val WordStudyViewModel.studied get() = assertNotNull(state.value.word.dataOrNull)
    private val WalkViewModel.stands get() = assertNotNull(state.value.place.dataOrNull)

    private suspend fun study(name: String = "الصبر"): String {
        actions.newCollection(name, emptyList())
        return actions.studies().first().first { it.name == name }.id
    }

    // Q8

    @Test
    fun an_ayah_opens_whole_with_its_words_and_its_page_s_font() = runAppTest {
        val model = ayahPage(AyahKey(2, 1))
        assertEquals(AyahKey(2, 1), model.studied.verse.ayah.key)
        assertEquals(listOf(sabr, sabir, sabr), model.studied.words.map { it.word }, "every word, a repeated one too")
        assertEquals(mapOf<Int, PageFont>(1 to PageFont.Fallback), model.state.value.fonts)
        assertEquals(0, model.state.value.around, "the ayah alone until «السياق» is pressed")
        assertNull(model.state.value.context)
        assertEquals(emptyList(), sent.events, "nothing of what is studied is counted")
    }

    @Test
    fun the_arrows_turn_to_the_next_ayah_in_the_same_page_and_keep_the_context() = runAppTest {
        val model = ayahPage(AyahKey(113, 4))
        model.onIntent(AyahStudyIntent.Around)
        idle()
        assertEquals(1, model.state.value.around)
        model.onIntent(AyahStudyIntent.Turn(assertNotNull(model.studied.after)))
        idle()
        assertEquals(AyahKey(113, 5), model.studied.verse.ayah.key)
        assertEquals(listOf(3, 4), model.state.value.context?.before?.map { it.ayah.key.ayah })
        assertEquals(emptyList(), model.state.value.context?.after, "never of another surah")
        model.onIntent(AyahStudyIntent.Turn(assertNotNull(model.studied.after)))
        idle()
        assertEquals(AyahKey(114, 1), model.studied.verse.ayah.key, "past the surah's end")
        model.onIntent(AyahStudyIntent.Around)
        assertEquals(2, model.state.value.around)
        model.onIntent(AyahStudyIntent.Around)
        assertEquals(0, model.state.value.around)
        model.onIntent(AyahStudyIntent.Back)
        assertEquals(AyahStudyEffect.Back, model.effects.first())
    }

    @Test
    fun a_word_opens_its_page_and_the_note_and_the_bookmark_are_the_ayah_s() = runAppTest {
        val model = ayahPage(AyahKey(2, 1))
        model.onIntent(AyahStudyIntent.OpenWord(sabir))
        assertEquals(AyahStudyEffect.Navigate(StudyWordKey(sabir.code)), model.effects.first())
        model.onIntent(AyahStudyIntent.OpenNote)
        assertEquals(AyahStudyEffect.Navigate(NoteKey(2, 1, 1)), model.effects.first())
        model.onIntent(AyahStudyIntent.Bookmark)
        idle()
        assertTrue(model.state.value.saved)
        model.onIntent(AyahStudyIntent.Turn(AyahKey(2, 2)))
        idle()
        assertEquals(false, model.state.value.saved, "the next ayah has its own")
    }

    @Test
    fun an_ayah_goes_in_a_study_and_out_of_it_and_a_new_study_is_made_with_it() = runAppTest {
        val key = AyahKey(2, 1)
        val id = study()
        val model = ayahPage(key)
        model.onIntent(AyahStudyIntent.ToStudy)
        idle()
        assertEquals(listOf("الصبر"), model.state.value.pick?.studies?.map { it.name })
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(setOf(id), model.state.value.pick?.holding)
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(emptySet(), model.state.value.pick?.holding)

        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Naming(asking = true)))
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Typed("الصبر")))
        idle()
        assertEquals(true, model.state.value.pick?.name?.taken)
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Typed("الشكر")))
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Named))
        idle()
        assertEquals(false, model.state.value.pick?.naming)
        assertEquals(1, model.state.value.pick?.holding?.size, "the new study holds the ayah")
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Closed))
        idle()
        assertNull(model.state.value.pick)
    }

    @Test
    fun an_ayah_that_cannot_be_read_says_so_and_is_read_again() = runAppTest {
        study.broken = true
        val model = ayahPage(AyahKey(2, 1))
        assertIs<ScreenState.Error>(model.state.value.ayah)
        assertNotNull(model.state.value.problem)
        assertEquals(1, sent.events.size, "counted, with nothing of the ayah")
        study.broken = false
        model.onIntent(AyahStudyIntent.Retry)
        idle()
        assertEquals(AyahKey(2, 1), model.studied.verse.ayah.key)
        assertNull(model.state.value.problem)
    }

    // C1, C1b

    @Test
    fun a_word_has_its_counts_at_once_and_its_ayahs_as_the_list_comes_to_them() = runAppTest {
        val model = wordPage(sabr)
        assertEquals(53, model.studied.places.places.size)
        assertEquals(52, model.studied.places.ayahs.size, "two places of one ayah are one row")
        assertEquals((0..5).toSet(), model.state.value.shown.keys)
        assertEquals(setOf(0, 2), model.state.value.shown.getValue(0).highlighted, "both its places are lit")
        model.onIntent(WordStudyIntent.Near(0))
        idle()
        assertEquals((0..39).toSet(), model.state.value.shown.keys)
        val read = quran.ayahsRead
        model.onIntent(WordStudyIntent.Near(3))
        idle()
        assertEquals(read, quran.ayahsRead, "a step is read once")
        model.onIntent(WordStudyIntent.Near(51))
        idle()
        assertEquals((0..51).toSet(), model.state.value.shown.keys)
    }

    @Test
    fun the_sheet_of_the_surahs_takes_the_list_to_an_ayah_that_is_already_read() = runAppTest {
        val model = wordPage(sabr)
        model.onIntent(WordStudyIntent.Surahs(open = true))
        assertTrue(model.state.value.surahs)
        model.onIntent(WordStudyIntent.ToSurah(67))
        idle()
        assertEquals(false, model.state.value.surahs)
        assertEquals(WordStudyEffect.GoTo(50), model.effects.first())
        assertEquals(AyahKey(67, 3), model.state.value.shown[50]?.ayah?.key)
    }

    @Test
    fun the_whole_root_is_its_forms_and_the_foot_is_about_what_is_shown() = runAppTest {
        val model = wordPage(sabr)
        assertEquals(listOf(sabr to 53, sabir to 1), model.studied.root?.forms?.map { it.word to it.places })
        model.onIntent(WordStudyIntent.Walk)
        assertEquals(WordStudyEffect.Navigate(StudyWalkKey(sabr.code)), model.effects.first())
        model.onIntent(WordStudyIntent.Part(wholeRoot = true))
        model.onIntent(WordStudyIntent.Walk)
        val root = StudyWord.Root("صبر")
        assertEquals(WordStudyEffect.Navigate(StudyWalkKey(root.code)), model.effects.first())
        model.onIntent(WordStudyIntent.OpenWord(sabir))
        assertEquals(WordStudyEffect.Navigate(StudyWordKey(sabir.code)), model.effects.first())
        model.onIntent(WordStudyIntent.OpenAyah(AyahKey(67, 3)))
        assertEquals(WordStudyEffect.Navigate(MushafKey(verseKey = "67:3")), model.effects.first())

        val id = study()
        model.onIntent(WordStudyIntent.ToStudy)
        idle()
        model.onIntent(WordStudyIntent.Picked(StudyPicked.In(id)))
        idle()
        assertEquals(listOf<StudyWord>(root), kept.words(id).first().map { it.word })
    }

    @Test
    fun a_root_s_own_page_opens_on_its_forms() = runAppTest {
        val model = wordPage(StudyWord.Root("صبر"))
        assertTrue(model.state.value.wholeRoot)
        assertEquals(54, model.studied.places.places.size)
    }

    @Test
    fun the_list_is_in_the_form_the_person_chose_and_a_text_form_asks_for_no_font() = runAppTest {
        settings.setTextForm(TextForm.Bare)
        val model = wordPage(sabr)
        assertEquals(TextForm.Bare, model.state.value.form)
        assertEquals(emptyList(), fonts.asked)
        settings.setTextForm(TextForm.Printed)
        idle()
        assertEquals((1..6).toList(), fonts.asked, "the pages of the ayahs in hand")
    }

    @Test
    fun a_word_the_data_does_not_know_says_so() = runAppTest {
        assertNotNull(wordPage("").state.value.problem)
        assertNotNull(wordPage(StudyWord.Form("كَلِمَة", null)).state.value.problem)
    }

    // C5

    @Test
    fun a_walk_from_a_word_s_page_begins_at_the_first_place_and_goes_no_further_than_its_ends() = runAppTest {
        val model = walk(sabr)
        assertEquals(1, model.stands.number)
        assertEquals(setOf(0), model.stands.verse.highlighted, "this place alone is lit")
        assertEquals(listOf(2, 3), model.stands.context.after.map { it.ayah.key.ayah })
        model.onIntent(WalkIntent.Earlier)
        idle()
        assertEquals(1, model.stands.number)
        model.onIntent(WalkIntent.Later)
        idle()
        assertEquals(2, model.stands.number)
        assertEquals(setOf(2), model.stands.verse.highlighted, "the second place of the same ayah")
        repeat(60) { model.onIntent(WalkIntent.Later) }
        idle()
        assertEquals(53, model.stands.number)
        assertEquals(AyahKey(67, 4), model.stands.verse.ayah.key)
    }

    @Test
    fun a_walk_of_a_study_is_kept_step_by_step_and_goes_on_where_it_stopped() = runAppTest {
        val id = study()
        kept.setKept(id, sabr, kept = true)
        val model = walk(sabr, id)
        assertNull(kept.words(id).first().single().stoppedAt, "looking keeps nothing")
        repeat(3) { model.onIntent(WalkIntent.Later) }
        idle()
        assertEquals(sabrPlaces[3], kept.words(id).first().single().stoppedAt)
        assertEquals(4, walk(sabr, id).stands.number)
        kept.stopAt(id, sabr, sabrPlaces.last())
        assertEquals(1, walk(sabr, id).stands.number, "one at its end begins again")
        assertEquals(sabrPlaces.last(), kept.words(id).first().single().stoppedAt, "and is still finished")
    }

    @Test
    fun a_step_that_cannot_be_kept_is_said_over_the_walk_which_goes_on() = runAppTest {
        val id = study()
        kept.setKept(id, sabr, kept = true)
        val model = walk(sabr, id)
        val said = mutableListOf<Cause>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { Problems.unanswered.collect { said += it } }
        idle()
        kept.full = true
        underTheNet {
            model.onIntent(WalkIntent.Later)
            idle()
        }
        assertEquals(listOf<Cause>(Cause.Storage), said)
        assertEquals(2, model.stands.number, "the page is not taken")
        assertNull(model.state.value.problem)
    }

    @Test
    fun what_is_kept_about_the_ayah_shows_and_changes_with_it() = runAppTest {
        val id = study()
        noted.put(NotePlace(2, 2, 2), "سطر أول\nوثانٍ")
        actions.setCollected(listOf(AyahKey(2, 2)), id, collected = true)
        val model = walk(sabir)
        assertNull(model.state.value.note)
        assertEquals(emptyList(), model.state.value.studies)
        val second = walk(sabr)
        repeat(2) { second.onIntent(WalkIntent.Later) }
        idle()
        assertEquals("سطر أول", second.state.value.note)
        assertEquals(listOf("الصبر"), second.state.value.studies)
        second.onIntent(WalkIntent.Later)
        idle()
        assertNull(second.state.value.note, "the next ayah has none")
        assertEquals(emptyList(), second.state.value.studies)
    }

    @Test
    fun the_menu_leads_to_every_place_and_to_the_mushaf() = runAppTest {
        val model = walk(sabr)
        model.onIntent(WalkIntent.Menu(open = true))
        model.onIntent(WalkIntent.AllPlaces)
        assertEquals(WalkEffect.Navigate(StudyWordKey(sabr.code)), model.effects.first())
        assertEquals(false, model.state.value.menu)
        model.onIntent(WalkIntent.OpenMushaf)
        assertEquals(WalkEffect.Navigate(MushafKey(verseKey = "2:1")), model.effects.first())
        model.onIntent(WalkIntent.OpenNote)
        assertEquals(WalkEffect.Navigate(NoteKey(2, 1, 1)), model.effects.first())
        model.onIntent(WalkIntent.Around)
        assertEquals(2, model.state.value.around, "one from the start, then two")
    }

    @Test
    fun a_place_that_cannot_be_read_is_read_again_where_it_was() = runAppTest {
        val model = walk(sabr)
        quran.broken = true
        model.onIntent(WalkIntent.Later)
        idle()
        assertIs<ScreenState.Error>(model.state.value.place)
        quran.broken = false
        model.onIntent(WalkIntent.Retry)
        idle()
        assertEquals(2, model.stands.number)
    }

    // ---- What the person has of an ayah, and where it stands in their studies

    @Test
    fun an_ayah_s_page_gathers_the_note_the_studies_and_the_findings_that_are_the_person_s() = runAppTest {
        val key = AyahKey(2, 1)
        val model = ayahPage(key)
        assertEquals(true, model.state.value.mine?.kept?.isEmpty)
        val id = study()
        parts.newSection(id, "الأمر به", key)
        notes.keep(NotePlace(2, 1, 1), "ملاحظتي")
        findings.keep("f1", id, "خلاصة", FindingVisit("f1", ""))
        findings.restOn("f1", id, listOf(key))
        idle()
        val mine = assertNotNull(model.state.value.mine)
        assertEquals("ملاحظتي", mine.kept.note)
        assertEquals(listOf("الصبر" to listOf("الأمر به")), mine.kept.studies.map { it.name to it.sections })
        assertEquals(listOf("خلاصة"), mine.kept.findings.map { it.words })
        assertEquals(KeptDay.Today, mine.days["f1"])
        model.onIntent(AyahStudyIntent.OpenFinding(id, "f1"))
        assertEquals(AyahStudyEffect.Navigate(FindingKey(id, "f1")), model.effects.first())
        model.onIntent(AyahStudyIntent.OpenStudy(id))
        assertEquals(AyahStudyEffect.Navigate(CollectionKey(id)), model.effects.first())

        model.onIntent(AyahStudyIntent.Turn(AyahKey(2, 2)))
        idle()
        assertEquals(true, model.state.value.mine?.kept?.isEmpty, "the next ayah has its own")
    }

    @Test
    fun an_ayah_is_filed_under_a_study_s_sections_from_the_study_sheet() = runAppTest {
        val key = AyahKey(2, 1)
        val id = study()
        parts.newSection(id, "الأمر به")
        val model = ayahPage(key)
        model.onIntent(AyahStudyIntent.ToStudy)
        idle()
        val section = assertNotNull(model.state.value.pick).sections.getValue(id).single()
        assertEquals(key, model.state.value.pick?.ayah)
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Section(id, SectionPressed.In(section.id, filed = true))))
        idle()
        assertEquals(setOf(id), model.state.value.pick?.holding, "an ayah in a section is in its study")
        assertEquals(setOf(key), model.state.value.pick?.sections?.getValue(id)?.single()?.ayahs)
        model.onIntent(AyahStudyIntent.Picked(StudyPicked.Section(id, SectionPressed.None)))
        idle()
        assertEquals(emptySet(), model.state.value.pick?.sections?.getValue(id)?.single()?.ayahs)
        assertEquals(setOf(id), model.state.value.pick?.holding, "out of the section, and in the study still")
    }

    @Test
    fun a_walk_begun_in_a_study_files_each_ayah_as_it_is_met() = runAppTest {
        assertNull(walk(sabr).state.value.study, "a walk of its own files nothing")
        val id = study()
        val model = walk(sabr, id)
        assertEquals("الصبر", model.state.value.study?.name)
        val met = model.stands.verse.ayah.key
        model.onIntent(WalkIntent.Section(SectionPressed.New))
        model.onIntent(WalkIntent.Naming(SectionNaming.Typed("الأمر به")))
        idle()
        assertEquals(true, model.state.value.study?.naming?.usable)
        model.onIntent(WalkIntent.Naming(SectionNaming.Done))
        idle()
        val made = assertNotNull(model.state.value.study).sections.single()
        assertNull(model.state.value.study?.naming)
        assertEquals(setOf(met), made.ayahs)
        model.onIntent(WalkIntent.Section(SectionPressed.New))
        model.onIntent(WalkIntent.Naming(SectionNaming.Typed("الأمر به")))
        idle()
        assertEquals(true, model.state.value.study?.naming?.taken, "no two alike in a study")
        model.onIntent(WalkIntent.Naming(SectionNaming.Closed))
        model.onIntent(WalkIntent.Section(SectionPressed.None))
        idle()
        assertEquals(emptySet(), model.state.value.study?.sections?.single()?.ayahs)
    }

    @Test
    fun what_the_person_wrote_on_a_root_stands_on_the_page_of_its_words() = runAppTest {
        val model = wordPage(sabr)
        assertNull(model.state.value.rootNote)
        rootNotes.keep("صبر", "الحبس والمنع")
        idle()
        assertEquals("الحبس والمنع", model.state.value.rootNote)
        model.onIntent(WordStudyIntent.Show(WordPart.Language))
        assertEquals(WordPart.Language, model.state.value.part)
        model.onIntent(WordStudyIntent.OpenRootNote)
        assertEquals(WordStudyEffect.Navigate(RootNoteKey("صبر")), model.effects.first())
        assertNull(wordPage(alone).state.value.rootNote, "a word with no root has no such note")
    }
}
