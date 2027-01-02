package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Findings
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import app.albayt.core.testing.underTheNet
import app.albayt.core.ui.NamedLine
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ShellLines
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Instant

/** One collection opened (design v10 Q9) over the real use cases, collections kept in memory and a small Quran. */
class CollectionViewModelTest {

    private val collections = ShelfCollections(Instant.parse("2026-12-25T12:00:00Z"))
    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, collections)
    private val settings = AppSettings(ShelfPrefs())
    private val fonts = ShelfFonts()
    private val notes = ShelfNotes()
    private val sent = RecordingSink()

    private val sabr = AyahKey(2, 153)
    private val kursi = AyahKey(2, 255)
    private val mulk = AyahKey(67, 1)

    /** «الصبر» holding [keys] in this order, and beside it «الدعاء», empty. */
    private suspend fun collection(vararg keys: AyahKey): String {
        actions.newCollection("الصبر", keys.toList())
        actions.newCollection("الدعاء", emptyList())
        return actions.collections().first().first().id
    }

    private val patience = StudyWord.Form("صَبْر", "صبر")
    private val rare = StudyWord.Form("كَوْثَر", "كثر")
    private val words = StudyWordsInMemory()
    private val study = FewWords(
        mapOf(
            patience to listOf(WordRange(sabr, 1, 1), WordRange(kursi, 2, 2), WordRange(mulk, 1, 1)),
            rare to listOf(WordRange(mulk, 2, 2)),
        ),
    )

    private fun TestScope.viewModel(id: String, door: StudyDoor? = StudyDoor(open = true)): CollectionViewModel {
        val parts = StudyParts(StudyPartsInMemory(), actions)
        val findings = Findings(verses(quran), FindingsInMemory(), actions, TestDispatcherProvider())
        val shelf = Shelf(quran, collections, actions, notes, words, study, parts, findings)
        val look = VerseListLook(settings, fonts)
        val clock = ShelfClock(Instant.parse("2026-12-25T12:00:00Z"))
        val model = CollectionViewModel(id, shelf, parts, findings, look, clock, Analytics(sent), door)
        testScheduler.advanceUntilIdle()
        return model
    }

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    private val CollectionViewModel.open: OpenCollection get() = assertNotNull(state.value.collection.dataOrNull)
    private val CollectionViewModel.order: List<AyahKey> get() = open.verses.map { it.ayah.key }

    @Test
    fun it_opens_with_its_name_and_its_ayahs_in_the_person_s_order() = runAppTest {
        val model = viewModel(collection(kursi, sabr))
        assertEquals("الصبر", model.open.name)
        assertEquals(listOf(kursi, sabr), model.order, "the order they were put in, not the Mushaf's")
        assertEquals(listOf("الدعاء"), model.open.otherNames)
        assertEquals(emptyList(), sent.events, "opening a collection sends nothing of its own")
    }

    @Test
    fun an_ayah_is_in_the_printed_shape_with_its_page_s_font_in_hand_before_it_shows() = runAppTest {
        val model = viewModel(collection(sabr, kursi))
        assertEquals(TextForm.Printed, model.state.value.form)
        assertEquals(mapOf(153 to PageFont.Fallback, 255 to PageFont.Fallback), model.state.value.fonts)
        assertEquals(listOf(153, 255), fonts.asked, "each page's font is followed once")
        val arrived = fonts.arrive(255)
        idle()
        assertSame(arrived, model.state.value.fonts[255], "a font that arrives later takes the fallback's place")
    }

    @Test
    fun the_form_chosen_in_the_settings_is_the_form_here_and_a_text_form_asks_for_no_font() = runAppTest {
        settings.setTextForm(TextForm.Bare)
        val model = viewModel(collection(sabr))
        assertEquals(TextForm.Bare, model.state.value.form)
        assertEquals(emptyList(), fonts.asked)
        settings.setTextForm(TextForm.Printed)
        idle()
        assertEquals(TextForm.Printed, model.state.value.form, "a page that is open changes its form at once")
        assertEquals(listOf(153), fonts.asked)
    }

    @Test
    fun an_ayah_opens_the_mushaf_at_itself() = runAppTest {
        val model = viewModel(collection(sabr))
        model.onIntent(CollectionIntent.OpenAyah(sabr))
        assertEquals(CollectionEffect.Navigate(MushafKey(verseKey = "2:153")), model.effects.first())
        assertEquals(emptyList(), sent.events, "which ayah is opened is never counted")
    }

    @Test
    fun an_ayah_that_has_a_note_of_its_own_shows_its_first_line_and_follows_it() = runAppTest {
        notes.put(NotePlace.of(kursi), "ملاحظتي على آية الكرسي\nوسطر آخر")
        // A note on a run that holds an ayah of the collection is the run's, and is not shown on the ayah.
        notes.put(NotePlace(2, 150, 153), "على آيات الصبر")
        val model = viewModel(collection(sabr, kursi))
        assertEquals(mapOf(kursi to "ملاحظتي على آية الكرسي"), model.open.notes)

        notes.put(NotePlace.of(sabr), "كُتبت والصفحة مفتوحة")
        idle()
        assertEquals(setOf(sabr, kursi), model.open.notes.keys)
        notes.delete(NotePlace.of(kursi))
        idle()
        assertEquals(mapOf(sabr to "كُتبت والصفحة مفتوحة"), model.open.notes)
        assertEquals(listOf(sabr, kursi), model.order, "a note changes nothing of the collection's own")
    }

    @Test
    fun a_note_s_line_and_the_menu_s_note_both_open_the_ayah_s_note_and_nothing_is_counted() = runAppTest {
        val model = viewModel(collection(sabr, kursi))
        model.onIntent(CollectionIntent.OpenNote(kursi))
        assertEquals(CollectionEffect.Navigate(NoteKey(surah = 2, fromAyah = 255, toAyah = 255)), model.effects.first())

        // From the menu, also for an ayah that has no note yet: the page opens to write one, and the menu closes.
        model.onIntent(CollectionIntent.VerseMenu(AyahInStudy(sabr)))
        model.onIntent(CollectionIntent.OpenNote(sabr))
        assertNull(model.state.value.verseMenu)
        assertEquals(CollectionEffect.Navigate(NoteKey(surah = 2, fromAyah = 153, toAyah = 153)), model.effects.first())
        assertEquals(emptyList(), sent.events, "which ayah's note is opened is never counted")
    }

    @Test
    fun a_clip_of_an_ayah_opens_from_its_menu_and_the_menu_closes() = runAppTest {
        val model = viewModel(collection(sabr, kursi))
        model.onIntent(CollectionIntent.VerseMenu(AyahInStudy(kursi)))
        model.onIntent(CollectionIntent.MakeClip(kursi))
        assertNull(model.state.value.verseMenu)
        assertEquals(CollectionEffect.Navigate(ClipKey(surah = 2, from = 255, to = 255)), model.effects.first())
    }

    @Test
    fun an_ayah_moves_one_place_from_its_menu_and_the_menu_closes() = runAppTest {
        val model = viewModel(collection(sabr, kursi, mulk))
        model.onIntent(CollectionIntent.VerseMenu(AyahInStudy(mulk)))
        assertEquals(AyahInStudy(mulk), model.state.value.verseMenu)
        model.onIntent(CollectionIntent.Move(AyahInStudy(mulk), down = false))
        assertNull(model.state.value.verseMenu)
        idle()
        assertEquals(listOf(sabr, mulk, kursi), model.order)
        model.onIntent(CollectionIntent.Move(AyahInStudy(sabr), down = true))
        idle()
        assertEquals(listOf(mulk, sabr, kursi), model.order)
        model.onIntent(CollectionIntent.VerseMenu(AyahInStudy(sabr)))
        model.onIntent(CollectionIntent.VerseMenu(null))
        assertNull(model.state.value.verseMenu, "left without choosing")
        assertEquals(listOf(mulk, sabr, kursi), model.order)
    }

    @Test
    fun taking_an_ayah_out_asks_first_and_leaves_its_bookmark() = runAppTest {
        actions.toggleSaved(sabr)
        val model = viewModel(collection(sabr, kursi))
        model.onIntent(CollectionIntent.VerseMenu(AyahInStudy(sabr)))
        model.onIntent(CollectionIntent.AskRemove(sabr))
        assertNull(model.state.value.verseMenu, "the question takes the menu's place")
        assertEquals(sabr, model.state.value.removing)
        idle()
        assertEquals(listOf(sabr, kursi), model.order, "nothing is taken out before the answer")

        model.onIntent(CollectionIntent.AnswerRemove(remove = false))
        idle()
        assertNull(model.state.value.removing)
        assertEquals(listOf(sabr, kursi), model.order, "«أبقِها» keeps it")

        model.onIntent(CollectionIntent.AskRemove(sabr))
        model.onIntent(CollectionIntent.AnswerRemove(remove = true))
        idle()
        assertEquals(listOf(kursi), model.order)
        assertTrue(actions.saved(sabr).first(), "its bookmark stays")
    }

    @Test
    fun the_last_ayah_taken_out_leaves_an_empty_collection_open() = runAppTest {
        val model = viewModel(collection(sabr))
        model.onIntent(CollectionIntent.AskRemove(sabr))
        model.onIntent(CollectionIntent.AnswerRemove(remove = true))
        idle()
        assertEquals(emptyList(), model.order)
        assertEquals("الصبر", model.open.name)
        assertEquals(listOf(EMPTY), sent.events, "the page now shows its empty words: counted as what it shows")
    }

    @Test
    fun a_collection_made_with_no_ayah_opens_empty_and_its_button_opens_the_mushaf() = runAppTest {
        collection()
        val empty = actions.collections().first().last().id
        val model = viewModel(empty)
        assertEquals("الدعاء", model.open.name)
        assertEquals(emptyList(), model.order)
        model.onIntent(CollectionIntent.OpenMushaf)
        assertEquals(CollectionEffect.Navigate(MushafKey()), model.effects.first())
        assertEquals(listOf(EMPTY), sent.events, "an empty collection is a dead end, and its button is not counted")

        // Renamed while empty, it is shown again: the same visit says it once.
        model.onIntent(CollectionIntent.Rename(asking = true))
        model.onIntent(CollectionIntent.NameTyped("آيات الدعاء"))
        model.onIntent(CollectionIntent.NameDone)
        idle()
        assertEquals("آيات الدعاء", model.open.name)
        assertEquals(listOf(EMPTY), sent.events)
    }

    @Test
    fun renaming_starts_from_the_name_it_has_and_keeps_the_name_typed() = runAppTest {
        val model = viewModel(collection(sabr))
        model.onIntent(CollectionIntent.Menu(open = true))
        model.onIntent(CollectionIntent.Rename(asking = true))
        assertFalse(model.state.value.menu, "the sheet takes the menu's place")
        assertEquals(TypedName("الصبر"), model.state.value.renaming)
        model.onIntent(CollectionIntent.NameTyped("آيات  الصبر "))
        model.onIntent(CollectionIntent.NameDone)
        idle()
        assertNull(model.state.value.renaming, "the sheet closes")
        assertEquals("آيات الصبر", model.open.name)
        assertEquals(emptyList(), sent.events, "a name is never counted")
    }

    @Test
    fun a_name_another_collection_has_is_refused_and_its_own_name_is_not() = runAppTest {
        val model = viewModel(collection(sabr))
        model.onIntent(CollectionIntent.Rename(asking = true))
        model.onIntent(CollectionIntent.NameTyped("الدعاء"))
        assertEquals(true, model.state.value.renaming?.taken)
        model.onIntent(CollectionIntent.NameDone)
        idle()
        assertNotNull(model.state.value.renaming, "the sheet stays")
        assertEquals("الصبر", model.open.name)

        model.onIntent(CollectionIntent.NameTyped("الصبر"))
        assertEquals(false, model.state.value.renaming?.taken, "the name it has is no one else's")
        model.onIntent(CollectionIntent.NameTyped("م".repeat(60)))
        assertEquals(40, model.state.value.renaming?.text?.length)
        model.onIntent(CollectionIntent.Rename(asking = false))
        assertNull(model.state.value.renaming)
        assertEquals("الصبر", model.open.name, "leaving the sheet renames nothing")
    }

    @Test
    fun deleting_asks_first_closes_the_page_and_leaves_the_bookmarks() = runAppTest {
        actions.toggleSaved(sabr)
        val id = collection(sabr, kursi)
        val model = viewModel(id)
        model.onIntent(CollectionIntent.Menu(open = true))
        model.onIntent(CollectionIntent.AskDelete)
        assertFalse(model.state.value.menu)
        assertTrue(model.state.value.deleting)
        model.onIntent(CollectionIntent.AnswerDelete(delete = false))
        idle()
        assertFalse(model.state.value.deleting)
        assertEquals(listOf(sabr, kursi), model.order, "«أبقِها» keeps it")

        model.onIntent(CollectionIntent.AskDelete)
        model.onIntent(CollectionIntent.AnswerDelete(delete = true))
        idle()
        assertEquals(CollectionEffect.Back, model.effects.first(), "its page closes")
        assertEquals(listOf("الدعاء"), actions.collections().first().map { it.name })
        assertTrue(actions.saved(sabr).first(), "the bookmark of its ayah stays")
    }

    @Test
    fun a_collection_that_is_no_longer_there_closes_its_page() = runAppTest {
        val model = viewModel("a collection deleted before the app was killed")
        assertEquals(CollectionEffect.Back, model.effects.first())
        assertEquals(ScreenState.Loading, model.state.value.collection, "nothing of it is drawn")
    }

    @Test
    fun a_collection_that_cannot_be_read_says_so_once_and_is_read_again_when_asked() = runAppTest {
        val id = collection(sabr)
        quran.broken = true
        val model = viewModel(id)
        assertIs<ScreenState.Error>(model.state.value.collection)
        model.onIntent(CollectionIntent.Retry)
        idle()
        assertIs<ScreenState.Error>(model.state.value.collection)
        assertEquals(
            listOf("screen_state{screen_name=collection, state=error}", "problem{kind=unexpected, part=shelf}"),
            sent.events,
            "the dead end once in a visit, and why once in a run",
        )
        quran.broken = false
        model.onIntent(CollectionIntent.Retry)
        idle()
        assertEquals(listOf(sabr), model.order)
    }

    @Test
    fun a_collection_that_cannot_be_read_says_why_and_says_more_when_trying_again_fails() = runAppTest {
        val id = collection(sabr)
        quran.broken = true
        val model = viewModel(id)
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem, "the cause's line, its button")
        model.onIntent(CollectionIntent.Retry)
        idle()
        assertEquals(Problem.NeedsPerson(Cause.Unexpected, again = true), model.state.value.problem)
        quran.broken = false
        model.onIntent(CollectionIntent.Retry)
        idle()
        assertNull(model.state.value.problem, "a collection that shows says no failure")
    }

    @Test
    fun work_that_throws_what_nothing_caught_shows_the_unexpected_words_and_does_not_end_the_app() = runAppTest {
        val model = viewModel(collection(sabr))
        fonts.breaks = IllegalStateException("the font's file does not read")
        expectingFailure { failures ->
            fonts.arrive(153)
            idle()
            val handed = failures.seen.map { it.message }
            assertEquals(listOf(fonts.breaks?.message), handed, "handed to the one place, once")
        }
        assertIs<ScreenState.Error>(model.state.value.collection)
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), model.state.value.problem)
        assertEquals(
            listOf("screen_state{screen_name=collection, state=error}", "problem{kind=unexpected, part=shelf}"),
            sent.events,
        )
        // «أعد المحاولة» reads the collection anew, as it was left.
        fonts.breaks = null
        model.onIntent(CollectionIntent.Retry)
        idle()
        assertEquals(listOf(sabr), model.order)
        assertNull(model.state.value.problem)
    }

    @Test
    fun back_leaves_the_page() = runAppTest {
        val model = viewModel(collection(sabr))
        model.onIntent(CollectionIntent.Back)
        assertEquals(CollectionEffect.Back, model.effects.first())
    }

    @Test
    fun a_new_name_that_cannot_be_kept_stays_in_its_sheet_and_the_page_stays_under_it() = runAppTest {
        val model = viewModel(collection(sabr, kursi))
        model.onIntent(CollectionIntent.Rename(asking = true))
        model.onIntent(CollectionIntent.NameTyped("آيات الصبر"))
        collections.full = true
        underTheNet {
            model.onIntent(CollectionIntent.NameDone)
            idle()
        }
        assertEquals(TypedName("آيات الصبر", failed = Cause.Storage), model.state.value.renaming)
        assertEquals("الصبر", model.open.name)
        collections.full = false
        model.onIntent(CollectionIntent.NameDone)
        idle()
        assertNull(model.state.value.renaming)
        assertEquals("آيات الصبر", model.open.name)
    }

    @Test
    fun a_change_that_cannot_be_kept_is_said_over_the_page_which_stays_as_it_was() = runAppTest {
        val model = viewModel(collection(sabr, kursi))
        val said = mutableListOf<Cause>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { Problems.unanswered.collect { said += it } }
        val gone = mutableListOf<NamedLine>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { ShellLines.said.collect { gone += it } }
        idle()
        collections.full = true
        underTheNet {
            model.onIntent(CollectionIntent.Move(AyahInStudy(sabr), down = true))
            idle()
            model.onIntent(CollectionIntent.AnswerDelete(delete = true))
            idle()
        }
        assertEquals(listOf(Cause.Storage, Cause.Storage), said)
        assertNull(model.state.value.problem, "the page is not taken")
        assertEquals(listOf(sabr, kursi), model.order)

        // Deleted by the person here, its page closes without a word.
        collections.full = false
        model.onIntent(CollectionIntent.AnswerDelete(delete = true))
        idle()
        assertEquals(CollectionEffect.Back, model.effects.first())
        assertEquals(emptyList(), gone)
    }

    @Test
    fun a_collection_found_gone_closes_its_page_and_says_so_where_it_returns() = runAppTest {
        val gone = mutableListOf<NamedLine>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { ShellLines.said.collect { gone += it } }
        idle()
        val model = viewModel("c99")
        assertEquals(CollectionEffect.Back, model.effects.first())
        idle()
        assertEquals(listOf(NamedLine.CollectionGone), gone)
    }

    private companion object {
        const val EMPTY = "screen_state{screen_name=collection, state=empty}"
    }

    @Test
    fun a_study_with_words_opens_on_them_and_the_part_is_the_person_s_from_then_on() = runAppTest {
        val id = collection(sabr)
        words.setKept(id, patience, kept = true)
        val model = viewModel(id)
        assertEquals(StudyPart.Words, model.state.value.part)
        assertEquals(listOf(StudyWordRow(patience, 3, null)), model.open.words)
        model.onIntent(CollectionIntent.Show(StudyPart.Ayahs))
        words.setKept(id, rare, kept = true)
        idle()
        assertEquals(StudyPart.Ayahs, model.state.value.part, "a change of the study does not turn the page")
        assertEquals(2, model.open.words.size)
    }

    @Test
    fun a_study_with_no_word_opens_on_its_ayahs() = runAppTest {
        assertEquals(StudyPart.Ayahs, viewModel(collection(sabr)).state.value.part)
    }

    @Test
    fun a_word_s_row_goes_on_with_its_walk_and_a_word_with_one_place_opens_its_page() = runAppTest {
        val id = collection()
        words.setKept(id, patience, kept = true)
        words.setKept(id, rare, kept = true)
        val model = viewModel(id)
        model.onIntent(CollectionIntent.OpenWord(model.open.words.first()))
        assertEquals(CollectionEffect.Navigate(StudyWalkKey(patience.code, id)), model.effects.first())
        model.onIntent(CollectionIntent.OpenWord(model.open.words.last()))
        assertEquals(CollectionEffect.Navigate(StudyWordKey(rare.code)), model.effects.first())
        model.onIntent(CollectionIntent.AddWord)
        assertEquals(CollectionEffect.Navigate(MushafSearchKey()), model.effects.first())
    }

    @Test
    fun where_the_study_is_closed_its_page_is_of_ayahs_alone() = runAppTest {
        val id = collection(sabr)
        words.setKept(id, patience, kept = true)
        listOf(null, StudyDoor(open = false)).forEach { door ->
            val model = viewModel(id, door)
            assertEquals(StudyPart.Ayahs, model.state.value.part)
            assertEquals(false, model.state.value.words, "no word is spoken of")
        }
    }
}
