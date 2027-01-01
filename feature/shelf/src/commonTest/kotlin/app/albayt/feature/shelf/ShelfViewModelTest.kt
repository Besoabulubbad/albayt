package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Findings
import app.albayt.core.domain.Shelf
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.StudyParts
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.testing.underTheNet
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** «المرجعيات» (design v10 Q1c, E1) over the real use cases, collections kept in memory and a small Quran. */
class ShelfViewModelTest {

    /** Noon on Friday 25 December 2026, UTC. */
    private val noon = Instant.parse("2026-12-25T12:00:00Z")
    private val collections = ShelfCollections(noon)
    private val quran = ShelfQuran()
    private val actions = AyahActions(quran, collections)
    private val clock = ShelfClock(noon)
    private val notes = ShelfNotes(noon)
    private val sent = RecordingSink()

    private val sabr = AyahKey(2, 153)

    private fun TestScope.viewModel(door: StudyDoor? = null): ShelfViewModel {
        val parts = StudyParts(StudyPartsInMemory(), actions)
        val findings = Findings(verses(quran), FindingsInMemory(), actions, TestDispatcherProvider())
        val shelf = Shelf(quran, collections, actions, notes, StudyWordsInMemory(), FewWords(), parts, findings)
        val model = ShelfViewModel(shelf, clock, Analytics(sent), door)
        testScheduler.advanceUntilIdle()
        return model
    }

    private fun TestScope.idle() = testScheduler.advanceUntilIdle()

    private val ShelfViewModel.shown: ShelfShown get() = assertNotNull(state.value.shelf.dataOrNull)

    @Test
    fun with_nothing_kept_the_shelf_is_empty_and_its_button_opens_the_mushaf_where_it_was_left() = runAppTest {
        val model = viewModel()
        assertEquals(ScreenState.Empty, model.state.value.shelf)
        model.onIntent(ShelfIntent.OpenMushaf)
        // A key that names no page and no verse: the reader opens where the reading was left, or on its first page.
        assertEquals(ShelfEffect.Navigate(MushafKey()), model.effects.first())
        assertEquals(listOf(EMPTY), sent.events, "the empty shelf is a dead end, and its button is not counted")
    }

    @Test
    fun where_the_study_is_open_the_tools_are_there_with_nothing_kept_and_each_opens_its_page() = runAppTest {
        assertFalse(viewModel().state.value.tools)
        val model = viewModel(StudyDoor(open = true))
        assertEquals(ScreenState.Empty, model.state.value.shelf)
        assertTrue(model.state.value.tools)
        model.onIntent(ShelfIntent.OpenSearch)
        assertEquals(ShelfEffect.Navigate(StudySearchStartKey), model.effects.first())
        model.onIntent(ShelfIntent.OpenCompare)
        assertEquals(ShelfEffect.Navigate(StudyCompareKey()), model.effects.first())
        model.onIntent(ShelfIntent.OpenAlike)
        assertEquals(ShelfEffect.Navigate(StudyAlikeKey), model.effects.first())
    }

    @Test
    fun a_bookmark_shows_with_its_page_and_its_day_and_opens_the_mushaf_at_its_ayah() = runAppTest {
        actions.toggleSaved(sabr)
        val model = viewModel()
        assertEquals(
            listOf(ShelfBookmark(sabr, sabr, "البقرة", page = 153, day = KeptDay.Today)),
            model.shown.bookmarks,
        )
        assertEquals(emptyList(), model.shown.collections)
        model.onIntent(ShelfIntent.OpenBookmark(sabr))
        assertEquals(ShelfEffect.Navigate(MushafKey(verseKey = "2:153")), model.effects.first())
        assertEquals(listOf("shelf_open_item{kind=bookmark}"), sent.events)
    }

    @Test
    fun ayahs_kept_together_are_one_row_and_the_last_kept_comes_first() = runAppTest {
        (1..5).forEach { actions.toggleSaved(AyahKey(67, it)) }
        collections.now = noon + 3.minutes
        actions.toggleSaved(sabr)
        clock.at = noon + 2.days
        val model = viewModel()
        val friday = KeptDay.Weekday(DayOfWeek.FRIDAY)
        assertEquals(
            listOf(
                ShelfBookmark(sabr, sabr, "البقرة", 153, friday),
                ShelfBookmark(AyahKey(67, 1), AyahKey(67, 5), "الملك", 1, friday),
            ),
            model.shown.bookmarks,
        )
    }

    @Test
    fun the_shelf_follows_what_is_kept_while_it_is_open() = runAppTest {
        val model = viewModel()
        actions.toggleSaved(sabr)
        idle()
        assertEquals(listOf(sabr), model.shown.bookmarks.map { it.first })
        actions.toggleSaved(sabr)
        idle()
        assertEquals(ScreenState.Empty, model.state.value.shelf, "the last bookmark taken off: the empty shelf again")
        assertEquals(listOf(EMPTY), sent.events, "empty twice in one visit is said once")
    }

    @Test
    fun a_collection_made_here_comes_first_and_is_counted_never_by_its_name() = runAppTest {
        actions.newCollection("الصبر", listOf(sabr))
        val model = viewModel()
        model.onIntent(ShelfIntent.NewCollection(asking = true))
        assertEquals(TypedName(), model.state.value.naming)
        model.onIntent(ShelfIntent.NameTyped("  آيات الدعاء "))
        model.onIntent(ShelfIntent.NameDone)
        idle()
        assertNull(model.state.value.naming, "the sheet closes")
        assertEquals(listOf("آيات الدعاء", "الصبر"), model.shown.collections.map { it.collection.name })
        assertEquals(listOf(0, 1), model.shown.collections.map { it.collection.verseCount })
        assertEquals(listOf("collection_create{count=2-5}"), sent.events)
    }

    @Test
    fun a_name_another_collection_has_cannot_be_given_and_a_name_stops_at_forty_characters() = runAppTest {
        actions.newCollection("الصبر", listOf(sabr))
        val model = viewModel()
        model.onIntent(ShelfIntent.NewCollection(asking = true))
        model.onIntent(ShelfIntent.NameTyped(" الصبر"))
        assertEquals(true, model.state.value.naming?.taken)
        model.onIntent(ShelfIntent.NameDone)
        idle()
        assertNotNull(model.state.value.naming, "the sheet stays")
        assertEquals(1, model.shown.collections.size)

        model.onIntent(ShelfIntent.NameTyped("م".repeat(60)))
        assertEquals(40, model.state.value.naming?.text?.length)
        model.onIntent(ShelfIntent.NameTyped("   "))
        assertEquals(false, model.state.value.naming?.usable, "a name in which nothing shows")
        model.onIntent(ShelfIntent.NameDone)
        idle()
        assertEquals(1, model.shown.collections.size)
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun leaving_the_sheet_makes_nothing_and_what_was_typed_is_gone_with_it() = runAppTest {
        actions.toggleSaved(sabr)
        val model = viewModel()
        model.onIntent(ShelfIntent.NewCollection(asking = true))
        model.onIntent(ShelfIntent.NameTyped("الصبر"))
        model.onIntent(ShelfIntent.NewCollection(asking = false))
        assertNull(model.state.value.naming)
        model.onIntent(ShelfIntent.NameTyped("الصبر"))
        assertNull(model.state.value.naming, "a key that arrives after the sheet closed opens nothing")
        model.onIntent(ShelfIntent.NewCollection(asking = true))
        assertEquals(TypedName(), model.state.value.naming)
        assertEquals(emptyList(), model.shown.collections)
    }

    @Test
    fun a_card_opens_its_collection_and_is_counted() = runAppTest {
        actions.newCollection("الصبر", listOf(sabr))
        val model = viewModel()
        val id = model.shown.collections.single().collection.id
        model.onIntent(ShelfIntent.OpenCollection(id))
        assertEquals(ShelfEffect.Navigate(CollectionKey(id)), model.effects.first())
        assertEquals(listOf("shelf_open_item{kind=collection}"), sent.events)
    }

    @Test
    fun the_notes_are_rows_with_their_place_their_first_line_and_their_day_the_last_changed_first() = runAppTest {
        notes.now = noon - 1.days
        notes.put(NotePlace.of(sabr), "ملاحظة الأمس\nوسطرها الثاني")
        notes.now = noon
        notes.put(NotePlace(67, 1, 5), "على أول الملك")
        val model = viewModel()
        assertEquals(
            listOf(
                ShelfNote(NotePlace(67, 1, 5), "الملك", "على أول الملك", KeptDay.Today),
                ShelfNote(NotePlace.of(sabr), "البقرة", "ملاحظة الأمس", KeptDay.Yesterday),
            ),
            model.shown.notes,
        )
        assertEquals(6, model.shown.notedAyahs, "five ayahs of الملك and one of البقرة")
        // A note alone is something kept: the shelf is not empty though nothing has a bookmark.
        assertEquals(emptyList(), model.shown.bookmarks)
        assertEquals(emptyList(), sent.events, "a shelf with a note on it is no dead end")
    }

    @Test
    fun a_note_s_row_opens_its_page_and_is_counted_by_its_kind_alone() = runAppTest {
        notes.put(NotePlace(67, 1, 5), "على أول الملك")
        val model = viewModel()
        model.onIntent(ShelfIntent.OpenNote(NotePlace(67, 1, 5)))
        assertEquals(ShelfEffect.Navigate(NoteKey(surah = 67, fromAyah = 1, toAyah = 5)), model.effects.first())
        assertEquals(listOf("shelf_open_item{kind=note}"), sent.events)
    }

    @Test
    fun a_note_written_changed_or_deleted_elsewhere_is_followed_on_the_shelf() = runAppTest {
        actions.toggleSaved(sabr)
        val model = viewModel()
        assertEquals(emptyList(), model.shown.notes)
        notes.put(NotePlace.of(sabr), "أولى")
        idle()
        assertEquals(listOf("أولى"), model.shown.notes.map { it.firstLine })
        notes.put(NotePlace.of(sabr), "ثانية")
        idle()
        assertEquals(listOf("ثانية"), model.shown.notes.map { it.firstLine })
        notes.delete(NotePlace.of(sabr))
        idle()
        assertEquals(emptyList(), model.shown.notes)
        assertEquals(0, model.shown.notedAyahs)
    }

    @Test
    fun the_last_note_deleted_leaves_the_shelf_empty_again() = runAppTest {
        notes.put(NotePlace.of(sabr), "وحيدة")
        val model = viewModel()
        assertEquals(1, model.shown.notes.size)
        notes.delete(NotePlace.of(sabr))
        idle()
        assertEquals(ScreenState.Empty, model.state.value.shelf)
        assertEquals(listOf(EMPTY), sent.events)
    }

    @Test
    fun notes_that_cannot_be_read_are_the_shelf_s_error() = runAppTest {
        actions.toggleSaved(sabr)
        notes.broken = true
        val model = viewModel()
        assertIs<ScreenState.Error>(model.state.value.shelf)
        notes.broken = false
        model.onIntent(ShelfIntent.Retry)
        idle()
        assertEquals(listOf(sabr), model.shown.bookmarks.map { it.first })
    }

    @Test
    fun a_shelf_that_cannot_be_read_says_so_and_is_read_again_when_asked() = runAppTest {
        actions.toggleSaved(sabr)
        quran.broken = true
        val model = viewModel()
        assertIs<ScreenState.Error>(model.state.value.shelf)
        model.onIntent(ShelfIntent.Retry)
        idle()
        assertIs<ScreenState.Error>(model.state.value.shelf)
        assertEquals(listOf(ERROR), sent.events, "once in a visit, however often it is tried again")
        quran.broken = false
        model.onIntent(ShelfIntent.Retry)
        idle()
        assertEquals(listOf(sabr), model.shown.bookmarks.map { it.first })
        assertEquals(listOf(ERROR), sent.events, "a shelf with something on it is no dead end")

        // The same visit can meet the other dead end too: each is said once.
        actions.toggleSaved(sabr)
        idle()
        assertEquals(ScreenState.Empty, model.state.value.shelf)
        assertEquals(listOf(ERROR, EMPTY), sent.events)
    }

    @Test
    fun the_kept_data_failing_is_an_error_too_and_is_read_again_when_asked() = runAppTest {
        actions.toggleSaved(sabr)
        collections.broken = true
        val model = viewModel()
        assertIs<ScreenState.Error>(model.state.value.shelf)
        assertEquals(listOf(ERROR), sent.events)
        collections.broken = false
        model.onIntent(ShelfIntent.Retry)
        idle()
        assertTrue(model.shown.bookmarks.isNotEmpty())
    }

    @Test
    fun a_new_visit_of_the_shelf_says_its_dead_end_again() = runAppTest {
        viewModel()
        viewModel()
        assertEquals(listOf(EMPTY, EMPTY), sent.events, "the index closed and opened again is another visit")
    }

    @Test
    fun a_collection_that_cannot_be_kept_stays_in_its_sheet_with_its_name_and_why() = runAppTest {
        actions.toggleSaved(sabr)
        val model = viewModel()
        model.onIntent(ShelfIntent.NewCollection(asking = true))
        model.onIntent(ShelfIntent.NameTyped("الشكر"))
        collections.full = true
        underTheNet {
            model.onIntent(ShelfIntent.NameDone)
            idle()
        }
        assertEquals(TypedName("الشكر", failed = Cause.Storage), model.state.value.naming)
        assertTrue(assertNotNull(model.state.value.naming).usable, "the same press tries again")
        assertIs<ScreenState.Content<ShelfShown>>(model.state.value.shelf, "the shelf under it stays")

        // The next letter takes the line away, and with room the collection is made.
        model.onIntent(ShelfIntent.NameTyped("الشكر والصبر"))
        assertNull(assertNotNull(model.state.value.naming).failed)
        collections.full = false
        model.onIntent(ShelfIntent.NameDone)
        idle()
        assertNull(model.state.value.naming)
        assertEquals(listOf("الشكر والصبر"), model.shown.collections.map { it.collection.name })
    }

    private companion object {
        const val EMPTY = "screen_state{screen_name=shelf, state=empty}"
        const val ERROR = "screen_state{screen_name=shelf, state=error}"
    }
}
