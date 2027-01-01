package app.albayt.feature.shelf

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Findings
import app.albayt.core.domain.RootNotes
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.testing.underTheNet
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.SectionNaming
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * A study arranged, what is concluded in it, and the note on a root (design v10 Q9 to Q9e, C4), over the real use
 * cases, with everything kept in memory and a small Quran.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // one study and everything done in it: the fakes are shared by every test
class StudyPageTest {

    private val noon = Instant.parse("2027-01-02T12:00:00Z")
    private val clock = ShelfClock(noon)
    private val collections = ShelfCollections(noon)
    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, collections)
    private val look = VerseListLook(AppSettings(ShelfPrefs()), ShelfFonts())
    private val sent = RecordingSink()
    private val partsKept =
        StudyPartsInMemory({ collections.named() }) { id, key -> collections.addAll(id, listOf(key)) }
    private val parts = StudyParts(partsKept, actions)
    private val findingsKept = FindingsInMemory(noon) { collections.named() }
    private val rootsKept = RootNotesInMemory(noon)
    private val findings by lazy { Findings(verses(quran), findingsKept, actions, TestDispatcherProvider()) }
    private val roots by lazy { RootNotes(rootsKept, TestDispatcherProvider()) }
    private val words = StudyWordsInMemory()
    private val first = StudyWord.Form("صَبْر", "صبر")
    private val second = StudyWord.Form("شُكْر", "شكر")
    private val search = StudyWord.Search(StudySearch(SoughtWord("الصبر")))
    private val shelf by lazy {
        val known =
            FewWords(
                mapOf(
                    first to listOf(WordRange(sabr, 1, 1)),
                    second to listOf(WordRange(mulk, 1, 1)),
                    search to listOf(WordRange(sabr, 1, 1)),
                ),
            )
        Shelf(quran, collections, actions, ShelfNotes(), words, known, parts, findings)
    }

    private val sabr = AyahKey(2, 153)
    private val kursi = AyahKey(2, 255)
    private val mulk = AyahKey(67, 1)

    /** Where a page's ViewModel is held, as the app holds one for each page of its history: clearing it closes them. */
    private val held = ViewModelStore()

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    private suspend fun study(vararg keys: AyahKey, name: String = "الصبر"): String {
        actions.newCollection(name, keys.toList())
        return actions.studies().first().first { it.name == name }.id
    }

    private fun TestScope.page(id: String) = CollectionViewModel(
        id,
        shelf,
        parts,
        findings,
        look,
        clock,
        Analytics(sent),
        StudyDoor(open = true),
    ).also { idle() }

    private fun TestScope.finding(studyId: String, id: String = "f1"): FindingViewModel {
        val factory = viewModelFactory {
            initializer { FindingViewModel(studyId, id, findings, look, clock, Analytics(sent)) }
        }
        return ViewModelProvider.create(held, factory)["finding:$id", FindingViewModel::class].also { idle() }
    }

    private val CollectionViewModel.open get() = assertNotNull(state.value.collection.dataOrNull)
    private val FindingViewModel.open get() = assertNotNull(state.value.finding.dataOrNull)

    private fun TestScope.arrange(page: CollectionViewModel, vararg what: StudyArranging) {
        what.forEach { page.onIntent(CollectionIntent.Arrange(it)) }
        idle()
    }

    private fun named(name: String) = arrayOf(
        StudyArranging.Naming(SectionNaming.Typed(name)),
        StudyArranging.Naming(SectionNaming.Done),
    )

    private fun groups(page: CollectionViewModel) =
        page.open.groups.map { group -> group.section?.name to group.verses.map { it.ayah.key } }

    // ---- Sections

    @Test
    fun an_ayah_filed_from_its_menu_stands_under_its_section_and_those_in_none_come_last() = runAppTest {
        val page = page(study(sabr, kursi, mulk))
        // With no section yet, the way into one is to name it.
        arrange(page, StudyArranging.AskFile(kursi))
        assertIs<StudyAsked.NameSection>(page.state.value.asked)
        arrange(page, *named("آية الكرسي"))
        assertNull(page.state.value.asked)
        assertEquals(listOf("آية الكرسي" to listOf(kursi), null to listOf(sabr, mulk)), groups(page))

        // Now there are sections to choose from, and an ayah may stand in several.
        arrange(page, StudyArranging.AskFile(kursi))
        assertEquals(StudyAsked.File(kursi), page.state.value.asked)
        arrange(page, StudyArranging.File(SectionPressed.New), *named("التوحيد"))
        assertNull(page.state.value.asked, "made, and the ayah stands in it")
        assertEquals(
            listOf("آية الكرسي" to listOf(kursi), "التوحيد" to listOf(kursi), null to listOf(sabr, mulk)),
            groups(page),
        )
        arrange(page, StudyArranging.AskFile(kursi), StudyArranging.File(SectionPressed.New))
        arrange(page, StudyArranging.Naming(SectionNaming.Closed))
        assertEquals(StudyAsked.File(kursi), page.state.value.asked, "left without a name, the sheet is there again")
        arrange(page, StudyArranging.File(SectionPressed.None))
        assertEquals(
            setOf(sabr, kursi, mulk),
            groups(page).last().second.toSet(),
            "out of both, and in the study still",
        )
    }

    @Test
    fun a_section_s_name_is_taken_once_and_a_deleted_section_leaves_its_ayahs() = runAppTest {
        val page = page(study(sabr, kursi))
        arrange(page, StudyArranging.NewSection, *named("الصبر"))
        arrange(page, StudyArranging.NewSection, StudyArranging.Naming(SectionNaming.Typed("الصبر")))
        val asked = assertIs<StudyAsked.NameSection>(page.state.value.asked)
        assertTrue(asked.name.taken)
        assertFalse(asked.name.usable)
        arrange(page, StudyArranging.Naming(SectionNaming.Closed))
        assertNull(page.state.value.asked)

        val section = page.open.sections.single()
        arrange(page, StudyArranging.Rename(section))
        assertEquals("الصبر", assertIs<StudyAsked.NameSection>(page.state.value.asked).name.text)
        arrange(page, *named("الصبر والصلاة"))
        assertEquals("الصبر والصلاة", page.open.sections.single().name)

        arrange(page, StudyArranging.AskDelete(section))
        assertEquals(1, page.open.sections.size, "nothing goes before the answer")
        arrange(page, StudyArranging.Delete)
        assertEquals(emptyList(), page.open.sections)
        assertEquals(listOf(sabr, kursi), page.open.verses.map { it.ayah.key })
    }

    @Test
    fun an_ayah_moves_past_the_ones_it_is_shown_with() = runAppTest {
        val id = study(sabr, kursi, mulk)
        val page = page(id)
        arrange(page, StudyArranging.AskFile(sabr), *named("قسم"))
        arrange(page, StudyArranging.AskFile(mulk), StudyArranging.File(SectionPressed.In("s1", filed = true)))
        assertEquals("قسم" to listOf(sabr, mulk), groups(page).first())
        page.onIntent(CollectionIntent.Move(AyahInStudy(mulk, "s1"), down = false))
        idle()
        assertEquals("قسم" to listOf(mulk, sabr), groups(page).first(), "past its neighbour in the section")
    }

    @Test
    fun a_section_that_cannot_be_kept_keeps_its_sheet_and_says_why() = runAppTest {
        val page = page(study(sabr))
        partsKept.full = true
        underTheNet { arrange(page, StudyArranging.NewSection, *named("قسم")) }
        assertEquals(Cause.Storage, assertIs<StudyAsked.NameSection>(page.state.value.asked).name.failed)
        partsKept.full = false
        arrange(page, *named("قسم"))
        assertNull(page.state.value.asked)
        assertEquals(1, page.open.sections.size)
    }

    // ---- The question, the ties, the words

    @Test
    fun the_question_is_asked_changed_and_taken_away() = runAppTest {
        val page = page(study(sabr))
        arrange(page, StudyArranging.AskQuestion, StudyArranging.QuestionTyped("كيف يأتي الأمر بالصبر؟"))
        assertNull(page.open.question, "what is typed is kept when it is done")
        arrange(page, StudyArranging.QuestionDone)
        assertEquals("كيف يأتي الأمر بالصبر؟", page.open.question)
        arrange(page, StudyArranging.AskQuestion)
        assertEquals("كيف يأتي الأمر بالصبر؟", assertIs<StudyAsked.Question>(page.state.value.asked).text)
        arrange(page, StudyArranging.QuestionTyped("  "), StudyArranging.QuestionDone)
        assertNull(page.open.question)
    }

    @Test
    fun two_studies_are_tied_from_one_side_and_shown_on_both() = runAppTest {
        val patience = study(sabr)
        val thanks = study(kursi, name = "الشكر")
        val page = page(patience)
        arrange(page, StudyArranging.AskTie)
        val asked = assertIs<StudyAsked.Tie>(page.state.value.asked)
        assertEquals(listOf("الشكر" to false), asked.others?.map { (study, tied) -> study.name to tied })
        arrange(page, StudyArranging.Tie(thanks, tied = true))
        assertEquals(
            listOf(true),
            assertIs<StudyAsked.Tie>(page.state.value.asked).others?.map { it.second },
            "the sheet stays, and says so",
        )
        assertEquals(listOf("الشكر"), page.open.tied.map { it.name })
        assertEquals(listOf("الصبر"), page(thanks).open.tied.map { it.name })
        page.onIntent(CollectionIntent.OpenTied(thanks))
        assertEquals(CollectionEffect.Navigate(CollectionKey(thanks)), page.effects.first())
    }

    @Test
    fun a_word_is_moved_and_is_taken_out_after_its_question() = runAppTest {
        val id = study()
        words.setKept(id, first, kept = true)
        words.setKept(id, second, kept = true)
        val page = page(id)
        assertEquals(StudyPart.Words, page.state.value.part)
        arrange(page, StudyArranging.OpenWordMenu(second), StudyArranging.MoveWord(second, down = false))
        assertEquals(listOf<StudyWord>(second, first), page.open.words.map { it.word })
        arrange(page, StudyArranging.AskTakeOut(second))
        assertEquals(2, page.open.words.size)
        arrange(page, StudyArranging.TakeOut)
        assertEquals(listOf<StudyWord>(first), page.open.words.map { it.word })
    }

    @Test
    fun while_the_study_is_closed_a_word_opens_nothing_and_a_kept_search_its_list() = runAppTest {
        val id = study()
        words.setKept(id, first, kept = true)
        words.setKept(id, search, kept = true)
        val locked = MutableStateFlow(true)
        val door = StudyDoor(open = true, locked)
        val page = CollectionViewModel(id, shelf, parts, findings, look, clock, Analytics(sent), door).also { idle() }
        assertTrue(page.state.value.locked)
        val effects = mutableListOf<CollectionEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { page.effects.collect { effects += it } }
        page.open.words.forEach { page.onIntent(CollectionIntent.OpenWord(it)) }
        idle()
        assertEquals(listOf<CollectionEffect>(CollectionEffect.Navigate(StudyFoundKey(search.search.code))), effects)
        locked.value = false
        idle()
        assertFalse(page.state.value.locked)
        page.onIntent(CollectionIntent.OpenWord(page.open.words.first()))
        idle()
        assertEquals(CollectionEffect.Navigate(StudyWordKey(first.code)), effects.last())
    }

    // ---- A finding

    @Test
    fun a_new_finding_is_kept_as_it_is_typed_and_shows_on_the_study() = runAppTest {
        val id = study(sabr)
        val page = page(id)
        page.onIntent(CollectionIntent.NewFinding)
        val key = assertIs<FindingKey>(assertIs<CollectionEffect.Navigate>(page.effects.first()).key)
        assertEquals(id, key.studyId)
        val finding = finding(id, key.id)
        assertEquals("الصبر", finding.open.study)
        assertNull(finding.state.value.written)
        finding.onIntent(FindingIntent.Typed("جاء الصبر"))
        assertEquals(emptyList(), page.open.findings, "a moment after the key")
        idle()
        assertEquals(listOf("جاء الصبر"), page.open.findings.map { it.words })
        assertNotNull(finding.state.value.written)
        assertEquals(1, page.state.value.findings.size)
    }

    @Test
    fun what_is_typed_in_one_visit_replaces_the_words_once_and_an_earlier_wording_comes_back() = runAppTest {
        val id = study(sabr)
        finding(id).apply { onIntent(FindingIntent.Typed("الأولى")) }
        idle()
        held.clear()
        clock.at = noon + 1.days
        findingsKept.now = clock.at
        val finding = finding(id)
        listOf("الثا", "الثان", "الثانية").forEach {
            finding.onIntent(FindingIntent.Typed(it))
            idle()
        }
        assertEquals(listOf("الأولى"), finding.open.earlier.map { it.words }, "once for the visit, not for each key")
        finding.onIntent(FindingIntent.OpenWordings)
        assertIs<FindingSheet.Wordings>(finding.state.value.over)
        finding.onIntent(FindingIntent.BringBack(finding.open.earlier.single()))
        idle()
        assertNull(finding.state.value.over)
        assertEquals("الأولى", finding.state.value.text)
        assertEquals("الأولى", finding.open.words)
        assertTrue("الثانية" in finding.open.earlier.map { it.words }, "the words it replaced are not lost")
    }

    @Test
    fun what_was_typed_right_before_an_earlier_wording_is_brought_back_is_kept_first() = runAppTest {
        val id = study(sabr)
        finding(id).apply { onIntent(FindingIntent.Typed("الأولى")) }
        idle()
        held.clear()
        val finding = finding(id)
        finding.onIntent(FindingIntent.Typed("الثانية"))
        idle()
        finding.onIntent(FindingIntent.Typed("الثانية وزيادة"))
        finding.onIntent(FindingIntent.BringBack(finding.open.earlier.single()))
        idle()
        assertEquals("الأولى", finding.open.words)
        assertTrue("الثانية وزيادة" in finding.open.earlier.map { it.words })
    }

    @Test
    fun a_finding_left_at_once_is_kept_and_one_with_nothing_in_it_is_none() = runAppTest {
        val id = study(sabr)
        finding(id).onIntent(FindingIntent.Typed("كتبت ثم خرجت"))
        held.clear()
        idle()
        assertEquals("كتبت ثم خرجت", findingsKept.finding("f1").first()?.words)
        finding(id, "f2")
        held.clear()
        idle()
        assertNull(findingsKept.finding("f2").first(), "a page that was only opened keeps nothing")
    }

    @Test
    fun it_rests_on_ayahs_of_the_study_and_a_press_means_a_word_or_no_more() = runAppTest {
        val id = study(sabr, kursi)
        val finding = finding(id)
        finding.onIntent(FindingIntent.AddAyah)
        assertEquals(FindingEffect.Navigate(FindingAyahsKey(id, "f1")), finding.effects.first())
        val choose = FindingAyahsViewModel(id, "f1", shelf, findings, look, Analytics(sent)).also { idle() }
        assertEquals(listOf(sabr, kursi), choose.state.value.ayahs.dataOrNull?.map { it.ayah.key })
        choose.onIntent(FindingAyahsIntent.Press(kursi))
        idle()
        assertEquals(setOf(kursi), choose.state.value.chosen)
        assertEquals(listOf(kursi), finding.open.ayahs.map { it.verse.ayah.key })

        finding.onIntent(FindingIntent.Mean(kursi, 1))
        idle()
        assertEquals(setOf(1), finding.open.ayahs.single().verse.highlighted)
        finding.onIntent(FindingIntent.Mean(kursi, 1))
        idle()
        assertEquals(emptySet(), finding.open.ayahs.single().verse.highlighted)

        // Taken out of the study, the ayah stays under the finding.
        actions.setCollected(listOf(kursi), id, collected = false)
        idle()
        assertEquals(1, finding.open.ayahs.size)
        finding.onIntent(FindingIntent.Lift(kursi))
        idle()
        assertEquals(emptyList(), finding.open.ayahs)
        choose.onIntent(FindingAyahsIntent.Press(sabr))
        idle()
        choose.onIntent(FindingAyahsIntent.Press(sabr))
        idle()
        assertEquals(emptySet(), choose.state.value.chosen, "a second press takes it out")
    }

    @Test
    fun a_full_phone_is_said_under_the_field_and_the_words_stay() = runAppTest {
        val finding = finding(study(sabr))
        findingsKept.full = true
        finding.onIntent(FindingIntent.Typed("لا تضيع"))
        idle()
        assertEquals(FindingFailure.Keep, finding.state.value.failed)
        assertEquals(Cause.Storage, finding.state.value.failedBy)
        assertEquals("لا تضيع", finding.state.value.text)
        findingsKept.full = false
        finding.onIntent(FindingIntent.TryAgain)
        idle()
        assertNull(finding.state.value.failed)
        assertEquals("لا تضيع", finding.open.words)
    }

    @Test
    fun a_deleted_finding_closes_its_page_and_is_not_kept_again_as_it_closes() = runAppTest {
        val finding = finding(study(sabr))
        finding.onIntent(FindingIntent.Typed("تُحذف"))
        idle()
        finding.onIntent(FindingIntent.Typed("تُحذف الآن"))
        finding.onIntent(FindingIntent.Delete)
        idle()
        assertEquals(FindingEffect.Back, finding.effects.first())
        held.clear()
        advanceTimeBy(AsTyped.AFTER * 2)
        idle()
        assertNull(findingsKept.finding("f1").first())
    }

    @Test
    fun the_page_of_a_finding_closes_with_its_study() = runAppTest {
        val id = study(sabr)
        val finding = finding(id)
        finding.onIntent(FindingIntent.Typed("شيء"))
        idle()
        shelf.delete(id)
        idle()
        assertEquals(FindingEffect.Back, finding.effects.first())
    }

    // ---- The study as text

    @Test
    fun the_study_leaves_as_text_whole_with_every_ayah_between_its_brackets() = runAppTest {
        val id = study(sabr, kursi)
        parts.ask(id, "ما الصبر؟")
        parts.newSection(id, "الأمر به", sabr)
        val finding = finding(id)
        finding.onIntent(FindingIntent.Typed("خلاصة واحدة"))
        idle()
        findings.restOn("f1", id, listOf(kursi))
        val page = page(id)
        page.onIntent(CollectionIntent.Export)
        idle()
        val given = assertIs<CollectionEffect.Export>(page.effects.first())
        val labels = StudyLabels("الآيات", "الخلاصات", "بلا قسم") { "${it.ayah.key}" }
        val verse = "\uFD3F كلمة من الآية \uFD3E"
        assertEquals(
            listOf(
                "الصبر\nما الصبر؟",
                "الخلاصات",
                "خلاصة واحدة",
                "$verse\n[2:255]",
                "الأمر به",
                "$verse\n[2:153]",
                "بلا قسم",
                "$verse\n[2:255]",
            ).joinToString("\n\n"),
            studyText(given.study, given.findings, labels),
        )
    }

    // ---- The note on a root

    private fun TestScope.root(root: String = "صبر"): RootNoteViewModel {
        val factory = viewModelFactory { initializer { RootNoteViewModel(root, roots, Analytics(sent)) } }
        return ViewModelProvider.create(held, factory)["root:$root", RootNoteViewModel::class].also { idle() }
    }

    @Test
    fun a_root_s_note_is_kept_as_typed_when_left_and_goes_when_deleted() = runAppTest {
        val page = root()
        assertTrue(page.state.value.open)
        assertFalse(page.state.value.kept)
        page.onIntent(NoteIntent.Typed("الحبس"))
        idle()
        assertTrue(page.state.value.kept)
        page.onIntent(NoteIntent.Typed("الحبس والمنع"))
        held.clear()
        idle()
        assertEquals("الحبس والمنع", rootsKept.note("صبر").first()?.words)
        val again = root()
        assertEquals("الحبس والمنع", again.state.value.text)
        again.onIntent(NoteIntent.AskDelete)
        again.onIntent(NoteIntent.AnswerDelete(delete = true))
        idle()
        assertEquals(NoteEffect.Back, again.effects.first())
        held.clear()
        idle()
        assertNull(rootsKept.note("صبر").first())
    }

    @Test
    fun nothing_of_a_study_s_arranging_is_counted() = runAppTest {
        val page = page(study(sabr))
        arrange(page, StudyArranging.NewSection, *named("قسم"))
        arrange(page, StudyArranging.AskQuestion, StudyArranging.QuestionTyped("سؤال"), StudyArranging.QuestionDone)
        finding(page.open.id).onIntent(FindingIntent.Typed("خلاصة"))
        idle()
        assertEquals(emptyList(), sent.events)
        assertIs<ScreenState.Content<*>>(page.state.value.collection)
    }
}
