package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.VerseCollection
import app.albayt.core.ui.ScreenState
import kotlinx.datetime.DayOfWeek
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The shelf's list (design v10 Q1c, E1) read and pressed as a screen reader and a finger do: what each row says as
 * one button, what each press asks for, and that every target is whole.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ShelfRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<ShelfIntent>()

    private val collections = listOf(
        VerseCollection("c1", "آيات الصبر", isDefault = false, verseCount = 12, changedAt = Instant.DISTANT_PAST),
        VerseCollection("c2", "الدعاء في القرآن", isDefault = false, verseCount = 2, changedAt = Instant.DISTANT_PAST),
    )
    private val bookmarks = listOf(
        ShelfBookmark(AyahKey(2, 153), AyahKey(2, 153), "البقرة", 23, KeptDay.Today),
        ShelfBookmark(AyahKey(67, 1), AyahKey(67, 5), "الملك", 562, KeptDay.Weekday(DayOfWeek.FRIDAY)),
    )
    private val notes = listOf(
        ShelfNote(NotePlace(2, 152, 152), "البقرة", LONG, KeptDay.Today),
        ShelfNote(NotePlace(67, 10, 12), "الملك", "على ثلاث آيات", KeptDay.Yesterday),
    )
    private val kept = ShelfUiState(ScreenState.Content(ShelfShown(collections, bookmarks, notes, notedAyahs = 6)))

    private var state by mutableStateOf(ShelfUiState())
    private var composed = false

    /** Shows [next]: the first time on a new screen, afterwards as a change of the screen that is there. */
    private fun show(next: ShelfUiState) {
        state = next
        if (!composed) {
            composed = true
            compose.setContent {
                AppTheme {
                    val shelf = shelfList(state, blocks = false, onIntent = { sent += it }, reducedMotion = true)
                    Box {
                        LazyColumn { shelf.rows(this) }
                        shelf.sheets()
                    }
                }
            }
        }
        compose.waitForIdle()
        sent.clear()
    }

    @Test
    fun a_bookmark_is_one_button_that_says_where_it_is_and_when_and_opens_at_its_ayah() {
        show(kept)
        val row = compose.onNode(hasText("البقرة ١٥٣") and clickable)
        row.assert(hasText("الصفحة ٢٣ ، اليوم")).assertHeightIsAtLeast(TARGET)
        row.performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenBookmark(AyahKey(2, 153))), sent)
    }

    @Test
    fun ayahs_kept_together_are_one_row_in_the_board_s_words_that_opens_at_the_first() {
        show(kept)
        val row = compose.onNode(hasText("الملك ١ إلى ٥") and clickable)
        row.assert(hasText("الصفحة ٥٦٢ ، الجمعة"))
        row.performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenBookmark(AyahKey(67, 1))), sent)
    }

    @Test
    fun a_collection_s_card_says_its_name_and_how_many_ayahs_it_holds_and_opens_it() {
        show(kept)
        val card = compose.onNode(hasText("آيات الصبر") and clickable)
        card.assert(hasText("١٢ آية")).assertHeightIsAtLeast(TARGET)
        compose.onNode(hasText("الدعاء في القرآن") and clickable).assert(hasText("آيتان")).performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenCollection("c2")), sent)
    }

    @Test
    fun the_two_cards_stand_side_by_side_the_first_at_the_start() {
        show(kept)
        val first = compose.onNode(hasText("آيات الصبر") and clickable).getUnclippedBoundsInRoot()
        val second = compose.onNode(hasText("الدعاء في القرآن") and clickable).getUnclippedBoundsInRoot()
        assertEquals(first.top, second.top)
        // Right to left: the start is at the right.
        assertTrue(second.right <= first.left, "the first card is at the right: $first, $second")
    }

    @Test
    fun the_way_to_a_new_collection_is_beside_its_heading() {
        show(kept)
        val heading = compose.onNodeWithText("مجموعاتي للدراسة").getUnclippedBoundsInRoot()
        val new = compose.onNode(hasText("جديدة") and clickable)
        val button = new.getUnclippedBoundsInRoot()
        // Right to left: the heading starts at the right, and the way on ends the same line at the left.
        assertTrue(button.right <= heading.right && button.top < heading.bottom, "$heading, $button")
        new.performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.NewCollection(asking = true)), sent)
    }

    @Test
    fun what_is_not_built_is_not_drawn() {
        show(kept)
        // The chips, the rows of «ادرس» and the «الكل» beside «علاماتي» wait for their places.
        listOf("الكل", "العلامات", "المجموعات", "الملاحظات", "ادرس", "الآيات المتشابهة", "البحث المتقدّم")
            .forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
    }

    @Test
    fun the_notes_are_the_third_part_under_the_bookmarks_with_their_count_in_the_board_s_words() {
        show(kept)
        val bookmarks = compose.onNodeWithText("علاماتي").getUnclippedBoundsInRoot()
        val heading = compose.onNodeWithText("ملاحظاتي")
        heading.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertTrue(heading.getUnclippedBoundsInRoot().top > bookmarks.bottom, "under the bookmarks")
        compose.onNodeWithText("ملاحظتان على ٦ آيات ، لك وحدك").assertExists()
    }

    @Test
    fun the_count_says_one_two_few_and_many_as_arabic_does() {
        fun counted(notes: Int, ayahs: Int): ShelfUiState {
            val rows = List(notes) { this.notes.first().copy(place = NotePlace(2, it + 1, it + 1)) }
            return kept.copy(shelf = ScreenState.Content(ShelfShown(collections, bookmarks, rows, ayahs)))
        }
        show(counted(1, 1))
        compose.onNodeWithText("ملاحظة واحدة على آية واحدة ، لك وحدك").assertExists()
        show(counted(2, 2))
        compose.onNodeWithText("ملاحظتان على آيتين ، لك وحدك").assertExists()
        show(counted(7, 5))
        compose.onNodeWithText("٧ ملاحظات على ٥ آيات ، لك وحدك").assertExists()
        show(counted(12, 30))
        compose.onNodeWithText("١٢ ملاحظة على ٣٠ آية ، لك وحدك").assertExists()
    }

    @Test
    fun a_note_is_one_button_that_says_its_place_its_first_line_and_its_day_and_opens_its_page() {
        show(kept)
        val row = compose.onNode(hasText("البقرة ١٥٢") and clickable)
        row.assert(hasText(LONG)).assert(hasText("اليوم")).assertHeightIsAtLeast(TARGET)
        row.performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenNote(NotePlace(2, 152, 152))), sent)
    }

    @Test
    fun a_note_on_a_run_of_ayahs_is_named_as_the_board_names_a_run() {
        show(kept)
        val row = compose.onNode(hasText("الملك ١٠ إلى ١٢") and clickable)
        row.assert(hasText("على ثلاث آيات")).assert(hasText("أمس"))
        row.performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenNote(NotePlace(67, 10, 12))), sent)
    }

    @Test
    fun a_long_first_line_makes_its_row_no_taller_than_a_short_one() {
        show(kept)
        val long = compose.onNode(hasText("البقرة ١٥٢") and clickable).getUnclippedBoundsInRoot()
        val short = compose.onNode(hasText("على ثلاث آيات") and clickable).getUnclippedBoundsInRoot()
        assertEquals(short.bottom - short.top, long.bottom - long.top, "the first line is kept to one line")
    }

    @Test
    fun the_empty_shelf_says_the_board_s_words_and_its_button_opens_the_mushaf() {
        show(ShelfUiState(ScreenState.Empty))
        compose.onNodeWithText("لا شيء هنا بعد").assertExists()
        compose.onNodeWithText("علّم آية أو اكتب ملاحظة ، فتجدها هنا.").assertExists()
        compose.onAllNodesWithText("ملاحظاتي").assertCountEquals(0)
        compose.onAllNodesWithText("علاماتي").assertCountEquals(0)
        compose.onNodeWithText("افتح المصحف").performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.OpenMushaf), sent)
    }

    @Test
    fun a_part_with_nothing_in_it_says_what_will_stand_there_under_its_heading() {
        show(ShelfUiState(ScreenState.Content(ShelfShown(collections, emptyList()))))
        compose.onNodeWithText("علاماتي").assertExists()
        compose.onNodeWithText("علّم آية في المصحف ، فتجدها هنا.").assertExists()
        compose.onAllNodesWithText("لا شيء هنا بعد").assertCountEquals(0)

        show(ShelfUiState(ScreenState.Content(ShelfShown(emptyList(), bookmarks))))
        compose.onNodeWithText("اجمع آيات تدرسها في مجموعة ، فتجدها هنا.").assertExists()
        compose.onNode(hasText("جديدة") and clickable).assertExists()
        // No note yet: the part is there, with what will stand in it, and no count of nothing.
        compose.onNodeWithText("ملاحظاتي").assertExists()
        compose.onNodeWithText("اكتب ملاحظة على آية في المصحف ، فتجدها هنا.").assertExists()
        compose.onAllNodes(hasText("لك وحدك", substring = true)).assertCountEquals(0)
    }

    @Test
    fun a_shelf_with_notes_alone_still_has_its_three_parts() {
        show(ShelfUiState(ScreenState.Content(ShelfShown(emptyList(), emptyList(), notes, notedAyahs = 6))))
        compose.onNodeWithText("اجمع آيات تدرسها في مجموعة ، فتجدها هنا.").assertExists()
        compose.onNodeWithText("علّم آية في المصحف ، فتجدها هنا.").assertExists()
        compose.onNode(hasText("البقرة ١٥٢") and clickable).assertExists()
        compose.onAllNodesWithText("لا شيء هنا بعد").assertCountEquals(0)
    }

    @Test
    fun the_sheet_of_a_new_collection_takes_a_name_and_its_button_waits_for_one() {
        show(kept.copy(naming = TypedName()))
        compose.onNodeWithText("مجموعة جديدة").assertExists()
        compose.onNodeWithText("حتى ٤٠ حرفًا.").assertExists()
        compose.onNode(isNotEnabled() and hasAnyDescendant(hasText("أضف"))).assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("الشكر")
        assertEquals(listOf<ShelfIntent>(ShelfIntent.NameTyped("الشكر")), sent)
    }

    @Test
    fun a_name_that_can_be_kept_lets_the_button_be_pressed_and_one_that_is_taken_says_why() {
        show(kept.copy(naming = TypedName("الشكر")))
        compose.onNodeWithText("أضف").assertIsEnabled().performClick()
        assertEquals(listOf<ShelfIntent>(ShelfIntent.NameDone), sent)

        show(kept.copy(naming = TypedName("آيات الصبر", taken = true)))
        compose.onNodeWithText("لديك مجموعة بهذا الاسم.").assertExists()
        compose.onNode(isNotEnabled() and hasAnyDescendant(hasText("أضف"))).assertExists()
    }

    private companion object {
        val TARGET = 48.dp
        val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
        const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، " +
            "وأكتب هنا ما فهمته منها وما أريد أن أتذكره في كل مرة أقرؤها"
    }
}
