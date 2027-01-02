package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.IndexPage
import app.albayt.core.designsystem.component.IndexTabs
import app.albayt.core.designsystem.component.SearchEntry
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.OpenNote
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.VerseCollection
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * «المرجعيات» in its states (design v10 Q1c, E1), one collection opened (Q9, in the three forms of ADR 0050), and
 * the page a note is written on (docs/specs/screens.md, "Notes"), in each of its states.
 *
 * The shelf is the index's third tab, and the index is another feature's screen, so here its list stands in the
 * design system's own index page under a head, a field and tabs written for the picture: what the pictures are
 * about is everything under the tabs. The two together, as the app draws them, are walked by `ShelfJourneyTest` in
 * `:app:shared`. Light and dark at 100, 130 and 200 %, also at 320 dp; the whole shelf and a collection also on a
 * phone on its side and on a tablet.
 */
internal val shelfSnapshots = listOf(
    // Q1c, with what is built of it: the collections as cards and the bookmarks, one of them a run kept together.
    SnapshotCase("shelf", fullMatrix = true, screen = SnapshotScreen.Page) { InTheIndex(ShelfUiState(shown(kept))) },
    // E1: nothing kept yet.
    SnapshotCase("shelf_empty", fullMatrix = true, screen = SnapshotScreen.Page) {
        InTheIndex(ShelfUiState(ScreenState.Empty))
    },
    // Where «دراسة» is open: its tools after the studies, and under the words of a shelf that holds nothing.
    SnapshotCase("shelf_tools", fullMatrix = true, screen = SnapshotScreen.Page) {
        InTheIndex(ShelfUiState(shown(kept), tools = true))
    },
    SnapshotCase("shelf_tools_locked", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept), tools = true, locked = true))
    },
    SnapshotCase("shelf_empty_tools", fullMatrix = true, screen = SnapshotScreen.Page) {
        InTheIndex(ShelfUiState(ScreenState.Empty, tools = true))
    },
    // One part empty while the other is not; an odd number of collections, one with a name that wraps.
    SnapshotCase("shelf_no_bookmarks", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept.copy(collections = three, bookmarks = emptyList()))))
    },
    SnapshotCase("shelf_no_collections", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept.copy(collections = emptyList()))))
    },
    // No note yet, while the rest is kept; and notes alone, with one of them only.
    SnapshotCase("shelf_no_notes", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept.copy(notes = emptyList(), notedAyahs = 0))))
    },
    SnapshotCase("shelf_notes_only", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(ShelfShown(emptyList(), emptyList(), kept.notes.take(1), notedAyahs = 1))))
    },
    // The wait of 400 ms before the blocks is the list's own; the picture is of the blocks once they show.
    SnapshotCase("shelf_loading") { InTheIndex(ShelfUiState(), blocks = true) },
    SnapshotCase("shelf_error", fullMatrix = true) {
        InTheIndex(ShelfUiState(ScreenState.Error(AppError.Unexpected())))
    },
    // «جديدة» asks for a name: before anything is typed, and a name another collection has.
    SnapshotCase("shelf_new_collection", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept), naming = TypedName()))
    },
    // Where «دراسة» is open, the sheet also asks what the study asks (Q9e).
    SnapshotCase("shelf_new_study", fullMatrix = true) {
        InTheIndex(ShelfUiState(shown(kept), naming = TypedName("الصلاة"), question = QUESTION, tools = true))
    },
    SnapshotCase("shelf_new_collection_taken") {
        InTheIndex(ShelfUiState(shown(kept), naming = TypedName("آيات الصبر", taken = true)))
    },

    // Q9's one collection, in the form the app starts with (the printed shape, here in Digital Khatt), and in the
    // two text forms.
    SnapshotCase("collection", fullMatrix = true, screen = SnapshotScreen.Page) { CollectionScreen(open, {}) },
    SnapshotCase("collection_marked", fullMatrix = true) {
        CollectionScreen(open.copy(form = TextForm.Marked), {})
    },
    SnapshotCase("collection_bare", fullMatrix = true) { CollectionScreen(open.copy(form = TextForm.Bare), {}) },
    SnapshotCase("collection_empty", fullMatrix = true, screen = SnapshotScreen.Page) {
        CollectionScreen(CollectionUiState(ScreenState.Content(sabr.copy(verses = emptyList()))), {})
    },
    SnapshotCase("collection_loading") { CollectionContent(CollectionUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("collection_error", fullMatrix = true) {
        val error = AppError.Unexpected()
        CollectionScreen(CollectionUiState(ScreenState.Error(error), problem = Problem.of(error)), {})
    },
    // Its words (Q9): each where its walk stopped, with the one to go on with over them; one walked to its end, and one
    // not walked yet; and none yet.
    SnapshotCase("study_words", fullMatrix = true, screen = SnapshotScreen.Page) {
        CollectionScreen(studying.copy(part = StudyPart.Words), {})
    },
    SnapshotCase("study_ayahs", fullMatrix = true) { CollectionScreen(studying, {}) },
    SnapshotCase("study_words_none", fullMatrix = true) {
        CollectionScreen(open.copy(part = StudyPart.Words, words = true), {})
    },
    // An ayah with a note of its own: its first line under it, one longer than its row and a short one.
    SnapshotCase("collection_notes", fullMatrix = true, screen = SnapshotScreen.Page) {
        CollectionScreen(CollectionUiState(ScreenState.Content(noted)), {})
    },
    SnapshotCase("collection_notes_bare") {
        CollectionScreen(CollectionUiState(ScreenState.Content(noted), form = TextForm.Bare), {})
    },
    // What opens over it: the page's menu, an ayah's menu (the middle one: it can go both ways), the renaming, and
    // the two questions.
    SnapshotCase("collection_menu", fullMatrix = true) {
        CollectionScreen(open.copy(menu = true), {}, reducedMotion = true)
    },
    SnapshotCase("collection_verse_menu", fullMatrix = true) {
        CollectionScreen(open.copy(clips = true, verseMenu = AyahInStudy(AyahKey(1, 5))), {}, reducedMotion = true)
    },
    SnapshotCase("collection_verse_menu_first") {
        CollectionScreen(open.copy(verseMenu = AyahInStudy(AyahKey(1, 2))), {}, reducedMotion = true)
    },
    SnapshotCase("collection_rename", fullMatrix = true) {
        CollectionScreen(open.copy(renaming = TypedName("آيات الصبر")), {}, reducedMotion = true)
    },
    SnapshotCase("collection_rename_taken") {
        CollectionScreen(open.copy(renaming = TypedName("الدعاء في القرآن", taken = true)), {}, reducedMotion = true)
    },
    // On a phone with no room: the name stays, with why under it.
    SnapshotCase("collection_rename_notKept", fullMatrix = true) {
        CollectionScreen(
            open.copy(renaming = TypedName("آيات الصبر", failed = Cause.Storage)),
            {},
            reducedMotion = true,
        )
    },
    SnapshotCase("collection_delete", fullMatrix = true) {
        CollectionScreen(open.copy(deleting = true), {}, reducedMotion = true)
    },
    SnapshotCase("collection_remove", fullMatrix = true) {
        CollectionScreen(open.copy(removing = AyahKey(1, 5)), {}, reducedMotion = true)
    },

    // The page a note is written on. A place with no note yet: the field is in use. One ayah with its note, in the
    // form the app starts with and in the two text forms; and a run of ayahs.
    SnapshotCase("note_new", fullMatrix = true, screen = SnapshotScreen.Page) { NoteScreen(note(one), {}) },
    SnapshotCase("note", fullMatrix = true, screen = SnapshotScreen.Page) { NoteScreen(note(one, WORDS), {}) },
    SnapshotCase("note_marked") { NoteScreen(note(one, WORDS).copy(form = TextForm.Marked), {}) },
    SnapshotCase("note_bare") { NoteScreen(note(one, WORDS).copy(form = TextForm.Bare), {}) },
    SnapshotCase("note_run", fullMatrix = true, screen = SnapshotScreen.Page) { NoteScreen(note(run, WORDS), {}) },
    SnapshotCase("note_run_new") { NoteScreen(note(run), {}) },
    // Near the most a note may hold, and holding all of it.
    SnapshotCase("note_near") { NoteScreen(note(one, "م".repeat(NoteWords.NEAR_LIMIT + 50)), {}) },
    SnapshotCase("note_full", fullMatrix = true) { NoteScreen(note(one, "م".repeat(NoteWords.MAX_LENGTH)), {}) },
    // What opens over it: its menu, and the question before it is deleted.
    SnapshotCase("note_menu", fullMatrix = true) {
        NoteScreen(note(one, WORDS).copy(menu = true), {}, reducedMotion = true)
    },
    SnapshotCase("note_delete", fullMatrix = true) {
        NoteScreen(note(one, WORDS).copy(deleting = true), {}, reducedMotion = true)
    },
    // While it is read, a place that cannot be read, and words that could not be kept or a note not deleted.
    SnapshotCase("note_loading") { NoteContent(NoteUiState(), blocks = true, onIntent = {}) },
    SnapshotCase("note_error", fullMatrix = true) {
        NoteScreen(NoteUiState(ScreenState.Error(AppError.Unexpected())), {})
    },
    SnapshotCase("note_not_kept", fullMatrix = true) {
        NoteScreen(note(one, WORDS).copy(failed = NoteFailure.Keep), {})
    },
    SnapshotCase("note_not_kept_noRoom", fullMatrix = true) {
        NoteScreen(note(one, WORDS).copy(failed = NoteFailure.Keep, failedBy = Cause.Storage), {})
    },
    SnapshotCase("note_not_deleted") { NoteScreen(note(one, WORDS).copy(failed = NoteFailure.Delete), {}) },
)

private val changed = Instant.fromEpochMilliseconds(0)

private fun study(id: String, name: String, ayahs: Int, words: Int, day: KeptDay) = ShelfStudy(
    VerseCollection(id, name, isDefault = false, verseCount = ayahs, changedAt = changed, wordCount = words),
    day,
)

private val two = listOf(
    study("c1", "آيات الصبر", ayahs = 12, words = 2, KeptDay.Today),
    study("c2", "الدعاء في القرآن", ayahs = 8, words = 0, KeptDay.Weekday(DayOfWeek.FRIDAY)),
)

/** An odd number, so the last card stands alone; its name is long enough to wrap. */
private val october = KeptDay.Date(LocalDate(2026, 10, 3), false)
private val three = two + study("c3", "ما جاء في القرآن عن الشكر والحمد", ayahs = 1, words = 1, october)

/**
 * The board's two collections and two bookmarks (Q1c), then a bookmark of each other kind of day; and three notes:
 * on an ayah, with a first line longer than its row, on a run of ayahs, and on an ayah inside that run.
 */
private val kept = ShelfShown(
    collections = two,
    bookmarks = listOf(
        ShelfBookmark(AyahKey(2, 153), AyahKey(2, 153), "البقرة", 23, KeptDay.Today),
        ShelfBookmark(AyahKey(67, 1), AyahKey(67, 5), "الملك", 562, KeptDay.Weekday(DayOfWeek.FRIDAY)),
        ShelfBookmark(AyahKey(2, 255), AyahKey(2, 255), "البقرة", 42, KeptDay.Yesterday),
        ShelfBookmark(AyahKey(24, 35), AyahKey(24, 35), "النور", 354, KeptDay.Date(LocalDate(2026, 10, 3), false)),
        ShelfBookmark(AyahKey(112, 1), AyahKey(112, 4), "الإخلاص", 604, KeptDay.Date(LocalDate(2025, 12, 23), true)),
    ),
    notes = listOf(
        ShelfNote(NotePlace(2, 152, 152), "البقرة", LONG, KeptDay.Today),
        ShelfNote(NotePlace(67, 1, 5), "الملك", "ما تبدأ به السورة", KeptDay.Weekday(DayOfWeek.FRIDAY)),
        ShelfNote(NotePlace(67, 3, 3), "الملك", "عن الآية الثالثة وحدها", KeptDay.Date(LocalDate(2026, 10, 3), false)),
    ),
    notedAyahs = 6,
    words = true,
)

/** A note's first line, longer than the row it is shown in; and a note of several lines. */
private const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، وأكتب هنا ما فهمته منها وما أريد أن أتذكره في كل مرة"
internal const val QUESTION = "كيف تأتي الصلاة مع غيرها في القرآن؟"
private const val WORDS = "$LONG.\n\nوسطر بعد سطر فارغ ، كما كُتب."

/** The note's page over one ayah, and over a run of three that follow each other. */
private val one = OpenNote(NotePlace(1, 2, 2), "الفاتحة", ShelfSamples.one, words = null)
private val run = OpenNote(NotePlace(1, 5, 7), "الفاتحة", ShelfSamples.run, words = null)

/** The page of [place] with [words] in its field: none is a place with no note yet. */
private fun note(place: OpenNote, words: String? = null) = NoteUiState(
    note = ScreenState.Content(place.copy(words = words)),
    text = words.orEmpty(),
    kept = words != null,
)

private fun shown(shown: ShelfShown): ScreenState<ShelfShown> = ScreenState.Content(shown)

internal val sabr = OpenCollection("c1", "آيات الصبر", ShelfSamples.verses, otherNames = listOf("الدعاء في القرآن"))

private val open = CollectionUiState(ScreenState.Content(sabr))

internal val walked = StudyWordRow(StudyWord.Form("صَلَوٰة", "صلو"), places = 83, stoppedAt = 12)

/** The same, gathering from words too. */
internal val studying = CollectionUiState(
    collection = ScreenState.Content(
        sabr.copy(
            words = listOf(
                walked,
                StudyWordRow(StudyWord.Root("صبر"), places = 103, stoppedAt = 103),
                StudyWordRow(StudyWord.Form("صَابِر", "صبر"), places = 20, stoppedAt = null),
            ),
            goOn = walked,
        ),
    ),
    words = true,
)

/** The same collection with a note on its first ayah, longer than its row, and a short one on its last. */
private val noted = sabr.copy(notes = mapOf(AyahKey(1, 2) to LONG, AyahKey(1, 7) to "ملاحظة قصيرة"))

/**
 * The shelf's list where the app shows it: under the index's head, field and tabs, «المرجعيات» chosen. The three are
 * the design system's own pieces with the index's words written here for the picture.
 */
@Composable
private fun InTheIndex(state: ShelfUiState, blocks: Boolean = false) {
    val shelf = shelfList(state, blocks, onIntent = {}, reducedMotion = true)
    Box(Modifier.fillMaxSize()) {
        IndexPage(
            head = {
                TopBar(
                    title = "قُرآن",
                    back = TopBarBack("رجوع") {},
                    actions = listOf(TopBarAction(AppIcon.Menu, "خيارات أخرى", {})),
                )
            },
            field = { SearchEntry("ابحث ، أو اكتب سورة وآية", {}) },
            tabs = { IndexTabs(listOf("سورة", "الجزء", "المرجعيات"), selected = 2, onSelect = {}) },
            listState = rememberLazyListState(),
        ) {
            shelf.rows(this)
        }
        shelf.sheets()
    }
}
