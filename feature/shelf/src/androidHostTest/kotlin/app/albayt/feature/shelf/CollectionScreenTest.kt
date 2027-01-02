package app.albayt.feature.shelf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.OpenCollection
import app.albayt.core.model.AyahKey
import app.albayt.core.model.TextForm
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * One collection opened (design v10 Q9; docs/specs/screens.md, "«المرجعيات»"), read and pressed as a screen reader
 * and a finger do: what an ayah's row says, that its ⋮ is a target of its own, what each menu offers, and what each
 * answer of a question asks for.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class CollectionScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<CollectionIntent>()

    private val verses = ShelfSamples.verses
    private val second = AyahKey(1, 2)
    private val fifth = AyahKey(1, 5)
    private val seventh = AyahKey(1, 7)
    private val open = CollectionUiState(
        ScreenState.Content(OpenCollection("c1", "آيات الصبر", verses, otherNames = listOf("الدعاء"))),
    )

    private var state by mutableStateOf(CollectionUiState())
    private var composed = false

    /** Shows [next]: the first time on a new screen, afterwards as a change of the screen that is there. */
    private fun show(next: CollectionUiState) {
        state = next
        if (!composed) {
            composed = true
            compose.setContent { AppTheme { CollectionScreen(state, { sent += it }, reducedMotion = true) } }
        }
        compose.waitForIdle()
        sent.clear()
    }

    /** The row of الفاتحة [ayah], by what a screen reader hears first of it. */
    private fun row(ayah: String) =
        compose.onNode(hasContentDescription("السورة ١ ، الفاتحة $ayah ، الصفحة ١", substring = true))

    @Test
    fun the_head_says_the_collection_s_name_and_how_many_ayahs_it_holds() {
        show(open)
        compose.onNodeWithText("آيات الصبر").assertExists()
        compose.onNodeWithText("٣ آيات").assertExists()
        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.Back), sent)
    }

    @Test
    fun an_ayah_s_row_says_where_it_is_then_its_own_words_in_every_form_and_opens_the_mushaf_at_it() {
        val words = verses.first().marked.words.joinToString(" ")
        val heard = "السورة ١ ، الفاتحة ٢ ، الصفحة ١، $words"
        show(open)
        compose.onNodeWithContentDescription(heard).assertExists()
        show(open.copy(form = TextForm.Bare))
        compose.onNodeWithContentDescription(heard).assertExists()
        show(open.copy(form = TextForm.Marked))
        compose.onNodeWithContentDescription(heard).performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.OpenAyah(second)), sent)
    }

    @Test
    fun the_ayahs_stand_in_the_person_s_order() {
        show(open)
        val tops = listOf("٢", "٥", "٧").map { row(it).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertTrue(tops.distinct().size == tops.size)
    }

    @Test
    fun a_row_s_menu_button_is_a_whole_target_of_its_own_and_does_not_open_the_ayah() {
        show(open)
        val menu = compose.onNodeWithContentDescription("خيارات الفاتحة ٥")
        menu.assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
        menu.performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.VerseMenu(AyahInStudy(fifth))), sent)
    }

    @Test
    fun an_ayah_in_the_middle_can_go_both_ways_or_be_taken_out() {
        show(open.copy(verseMenu = AyahInStudy(fifth)))
        compose.onNodeWithText("حرّك لأعلى").performClick()
        compose.onNodeWithText("حرّك لأسفل").performClick()
        compose.onNodeWithText("أزل من الدراسة").performClick()
        assertEquals(
            listOf<CollectionIntent>(
                CollectionIntent.Move(AyahInStudy(fifth), down = false),
                CollectionIntent.Move(AyahInStudy(fifth), down = true),
                CollectionIntent.AskRemove(fifth),
            ),
            sent,
        )
    }

    @Test
    fun the_first_ayah_has_no_way_up_and_the_last_no_way_down() {
        show(open.copy(verseMenu = AyahInStudy(second)))
        compose.onAllNodesWithText("حرّك لأعلى").assertCountEquals(0)
        compose.onNodeWithText("حرّك لأسفل").assertExists()
        show(open.copy(verseMenu = AyahInStudy(seventh)))
        compose.onNodeWithText("حرّك لأعلى").assertExists()
        compose.onAllNodesWithText("حرّك لأسفل").assertCountEquals(0)
        compose.onNodeWithText("أزل من الدراسة").assertExists()
    }

    @Test
    fun the_page_s_menu_renames_or_deletes() {
        show(open)
        compose.onNodeWithContentDescription("خيارات الدراسة").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.Menu(open = true)), sent)
        show(open.copy(menu = true))
        compose.onNodeWithText("أعد التسمية").performClick()
        compose.onNodeWithText("احذف الدراسة").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.Rename(asking = true), CollectionIntent.AskDelete), sent)
    }

    @Test
    fun an_ayah_that_has_a_note_shows_its_first_line_as_a_button_of_its_own_that_opens_the_note() {
        val noted = OpenCollection("c1", "آيات الصبر", verses, notes = mapOf(fifth to LONG))
        show(CollectionUiState(ScreenState.Content(noted)))
        val line = compose.onNodeWithContentDescription("ملاحظة ، $LONG")
        line.assertHeightIsAtLeast(TARGET).assertHasClickAction()
        // It stands under its own ayah, over the next, and is not part of what the ayah's row says.
        val bounds = line.getUnclippedBoundsInRoot()
        assertTrue(bounds.top >= row("٥").getUnclippedBoundsInRoot().top, "under the fifth ayah's verse")
        assertTrue(bounds.bottom <= row("٧").getUnclippedBoundsInRoot().top, "over the seventh")
        // The other ayahs have no such line.
        compose.onAllNodes(hasContentDescription("ملاحظة ،", substring = true)).assertCountEquals(1)

        line.performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.OpenNote(fifth)), sent, "the note, not the Mushaf")
    }

    @Test
    fun an_ayah_s_menu_begins_with_the_way_to_its_note() {
        show(open.copy(verseMenu = AyahInStudy(fifth)))
        val note = compose.onNodeWithText("ملاحظة")
        val up = compose.onNodeWithText("حرّك لأعلى")
        assertTrue(note.getUnclippedBoundsInRoot().bottom <= up.getUnclippedBoundsInRoot().top, "the first row")
        note.performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.OpenNote(fifth)), sent)
    }

    @Test
    fun a_clip_is_made_from_the_menu_where_the_phone_makes_one() {
        show(open.copy(verseMenu = AyahInStudy(fifth)))
        compose.onAllNodesWithText("مقطع فيديو").assertCountEquals(0)
        show(open.copy(verseMenu = AyahInStudy(fifth), clips = true))
        compose.onNodeWithText("مقطع فيديو").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.MakeClip(fifth)), sent)
    }

    @Test
    fun deleting_asks_by_the_collection_s_name_says_the_bookmarks_stay_and_takes_either_answer() {
        show(open.copy(deleting = true))
        compose.onNodeWithText("حذف «آيات الصبر»").assertExists()
        compose.onNodeWithText("تُحذف هذه الدراسة من جهازك ولا تعود. علاماتك وملاحظاتك تبقى كما هي.").assertExists()
        compose.onNodeWithText("أبقِها").performClick()
        compose.onNodeWithText("احذف").performClick()
        assertEquals(
            listOf<CollectionIntent>(
                CollectionIntent.AnswerDelete(delete = false),
                CollectionIntent.AnswerDelete(delete = true),
            ),
            sent,
        )
    }

    @Test
    fun taking_an_ayah_out_asks_by_its_reference_and_takes_either_answer() {
        show(open.copy(removing = fifth))
        compose.onNodeWithText("إزالة الفاتحة ٥ من الدراسة").assertExists()
        compose.onNodeWithText("أبقِها").performClick()
        compose.onNodeWithText("أزل").performClick()
        assertEquals(
            listOf<CollectionIntent>(
                CollectionIntent.AnswerRemove(remove = false),
                CollectionIntent.AnswerRemove(remove = true),
            ),
            sent,
        )
    }

    @Test
    fun a_collection_with_no_ayah_says_what_will_stand_there_and_opens_the_mushaf() {
        val empty = OpenCollection("c1", "آيات الصبر", emptyList())
        show(CollectionUiState(ScreenState.Content(empty)))
        compose.onNodeWithText("لا آيات").assertExists()
        compose.onNodeWithText("أضف إليها آيات من المصحف ، فتجدها هنا.").assertExists()
        // It is still a collection: it can be renamed and deleted.
        compose.onNodeWithContentDescription("خيارات الدراسة").assertExists()
        compose.onNodeWithText("افتح المصحف").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.OpenMushaf), sent)
    }

    @Test
    fun a_collection_that_cannot_be_read_says_so_and_has_no_menu() {
        show(CollectionUiState(ScreenState.Error(AppError.Unexpected())))
        compose.onNodeWithText("تعذّر فتح الدراسة.").assertExists()
        // Why, in the cause's own line from the app's one set of failure words.
        compose.onNodeWithText("حدث خلل لم نتوقعه.").assertExists()
        compose.onAllNodes(hasContentDescription("خيارات الدراسة")).assertCountEquals(0)
        compose.onNodeWithText("أعد المحاولة").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.Retry), sent)
    }

    @Test
    fun a_collection_that_failed_again_says_more() {
        val error = ScreenState.Error(AppError.Unexpected())
        show(CollectionUiState(error, problem = Problem.NeedsPerson(Cause.Unexpected, again = true)))
        compose.onNodeWithText("حدث خلل لم نتوقعه. إن تكرّر ، أغلق البيت وافتحه من جديد.").assertExists()
        compose.onNodeWithText("أعد المحاولة").assertExists()
    }

    @Test
    fun what_is_gone_offers_the_way_back_and_no_button_that_cannot_work() {
        val error = ScreenState.Error(AppError.NotFound("c1"))
        show(CollectionUiState(error, problem = Problem.NotHere(Cause.Gone)))
        compose.onNodeWithText("لم يعد هذا موجودًا.").assertExists()
        compose.onAllNodes(hasText("أعد المحاولة")).assertCountEquals(0)
        compose.onNodeWithText("رجوع").performClick()
        assertEquals(listOf<CollectionIntent>(CollectionIntent.Back), sent)
    }

    private companion object {
        val TARGET = 48.dp
        const val LONG = "هذه الآية أعود إليها كلما ضاق صدري ، " +
            "وأكتب هنا ما فهمته منها وما أريد أن أتذكره في كل مرة أقرؤها"
    }
}
