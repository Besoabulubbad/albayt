package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.OpenNote
import app.albayt.core.model.NotePlace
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
 * The page a note is written on, on the real screen (docs/specs/screens.md, "Notes"): read and pressed as a screen
 * reader and a finger do. What its bar says, the ayahs whole over the field and not buttons, the field in use on a
 * place with no note and at rest on one that has, what is said near and at the limit, the menu and its question, and
 * the field kept in sight when the room around it shrinks, as it does when the keyboard opens. That what is typed
 * outlives a turned phone and a killed app is walked in the real shell (`NotesJourneyTest` in `:app:shared`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class NoteScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<NoteIntent>()

    private val one = OpenNote(NotePlace(1, 2, 2), "الفاتحة", ShelfSamples.one, words = null)
    private val run = OpenNote(NotePlace(1, 5, 7), "الفاتحة", ShelfSamples.run, words = null)
    private val fresh = NoteUiState(ScreenState.Content(one))
    private val written = NoteUiState(ScreenState.Content(one.copy(words = WORDS)), text = WORDS, kept = true)

    private var state by mutableStateOf(NoteUiState())

    /** How tall the room the page has is; null is the whole screen. */
    private var room by mutableStateOf<Dp?>(null)
    private var composed = false

    /** Shows [next]: the first time on a new screen, afterwards as a change of the screen that is there. */
    private fun show(next: NoteUiState) {
        state = next
        if (!composed) {
            composed = true
            compose.setContent {
                AppTheme {
                    val height = room
                    Box(if (height == null) Modifier else Modifier.fillMaxWidth().height(height)) {
                        NoteScreen(state, { sent += it }, reducedMotion = true)
                    }
                }
            }
        }
        compose.waitForIdle()
        sent.clear()
    }

    private val field get() = compose.onNode(hasSetTextAction())

    // ---- What it says

    @Test
    fun the_bar_names_the_ayah_and_a_run_of_ayahs_as_the_board_names_a_run() {
        show(fresh)
        compose.onNodeWithText("الفاتحة ٢").assert(isHeading())
        show(NoteUiState(ScreenState.Content(run)))
        compose.onNodeWithText("الفاتحة ٥ إلى ٧").assert(isHeading())
        compose.onNodeWithContentDescription("رجوع").performClick()
        assertEquals(listOf<NoteIntent>(NoteIntent.Back), sent)
    }

    @Test
    fun the_ayah_is_whole_over_the_field_in_every_form_and_is_read_as_a_verse_not_pressed_as_a_button() {
        val words = ShelfSamples.one.single().marked.words.joinToString(" ")
        val heard = "السورة ١ ، الفاتحة ٢ ، الصفحة ١، $words"
        TextForm.entries.forEach { form ->
            show(fresh.copy(form = form))
            val verse = compose.onNodeWithContentDescription(heard)
            verse.assertHasNoClickAction()
            val under = field.getUnclippedBoundsInRoot()
            assertTrue(verse.getUnclippedBoundsInRoot().bottom <= under.top, "$form: the verse is over the field")
        }
    }

    @Test
    fun every_ayah_of_a_run_is_shown_in_its_order() {
        show(NoteUiState(ScreenState.Content(run)))
        val tops = listOf("٥", "٦", "٧").map { ayah ->
            compose.onNode(hasContentDescription("السورة ١ ، الفاتحة $ayah ، الصفحة ١", substring = true))
                .getUnclippedBoundsInRoot().top
        }
        assertEquals(tops.sorted(), tops)
        assertEquals(3, tops.distinct().size)
        // The field says the note is on several.
        field.assert(hasContentDescription("اكتب ملاحظة على هذه الآيات"))
    }

    // ---- Writing

    @Test
    fun a_place_with_no_note_opens_with_its_field_in_use_and_what_is_typed_goes_to_be_kept() {
        show(fresh)
        field.assert(isFocused()).assert(hasContentDescription("اكتب ملاحظة على هذه الآية"))
        compose.onNodeWithText("اكتب ملاحظة على هذه الآية").assertExists()
        field.assertHeightIsAtLeast(FIELD)
        // No button keeps it, and none is needed.
        listOf("احفظ", "حفظ", "تم").forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }

        field.performTextInput("أول ما كتبت")
        assertEquals(listOf<NoteIntent>(NoteIntent.Typed("أول ما كتبت")), sent)
    }

    @Test
    fun a_note_that_is_there_is_shown_at_rest_and_a_press_in_its_field_goes_on_writing() {
        show(written)
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.Focused, false))
        compose.onNodeWithText(WORDS).assertExists()
        field.performClick()
        field.assert(isFocused())
        field.performTextInput(" وزيادة")
        // Typing goes on from the note's end.
        assertEquals(listOf<NoteIntent>(NoteIntent.Typed("$WORDS وزيادة")), sent)
    }

    @Test
    fun what_the_page_is_told_the_field_holds_is_what_it_shows() {
        show(written)
        show(written.copy(text = "غيّرها من يكتب"))
        compose.onNodeWithText("غيّرها من يكتب").assertExists()
        field.performTextReplacement("")
        assertEquals(listOf<NoteIntent>(NoteIntent.Typed("")), sent)
    }

    // ---- The limit

    @Test
    fun far_from_the_limit_nothing_is_counted_and_near_it_the_count_stands_under_the_field() {
        show(written)
        compose.onAllNodes(hasText("/ ٢٠٠٠")).assertCountEquals(0)
        val near = "م".repeat(NoteWords.NEAR_LIMIT + 50)
        show(written.copy(text = near))
        val count = compose.onNodeWithText("١٨٥٠ / ٢٠٠٠")
        assertTrue(count.getUnclippedBoundsInRoot().top >= field.getUnclippedBoundsInRoot().bottom, "under the field")
        compose.onAllNodesWithText("حتى ٢٠٠٠ حرفًا.").assertCountEquals(0)
    }

    @Test
    fun at_the_limit_the_field_says_why_it_takes_no_more_in_the_words_of_a_collection_s_name() {
        show(written.copy(text = "م".repeat(NoteWords.MAX_LENGTH)))
        compose.onNodeWithText("٢٠٠٠ / ٢٠٠٠").assertExists()
        compose.onNodeWithText("حتى ٢٠٠٠ حرفًا.").assertExists()
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "حتى ٢٠٠٠ حرفًا."))
    }

    // ---- The menu, and deleting

    @Test
    fun the_menu_is_there_only_while_there_is_a_note_to_delete() {
        show(fresh)
        compose.onAllNodes(hasContentDescription("خيارات الملاحظة")).assertCountEquals(0)
        show(written)
        val menu = compose.onNodeWithContentDescription("خيارات الملاحظة")
        menu.assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
        menu.performClick()
        assertEquals(listOf<NoteIntent>(NoteIntent.Menu(open = true)), sent)

        show(written.copy(menu = true))
        compose.onNodeWithText("احذف الملاحظة").performClick()
        assertEquals(listOf<NoteIntent>(NoteIntent.AskDelete), sent)
    }

    @Test
    fun deleting_asks_first_says_it_does_not_come_back_and_takes_either_answer() {
        show(written.copy(deleting = true))
        compose.onNodeWithText("حذف الملاحظة").assert(isHeading())
        compose.onNodeWithText("تُحذف هذه الملاحظة من جهازك ولا تعود.").assertExists()
        compose.onNodeWithText("أبقِها").performClick()
        compose.onNodeWithText("احذف").performClick()
        assertEquals(
            listOf<NoteIntent>(NoteIntent.AnswerDelete(delete = false), NoteIntent.AnswerDelete(delete = true)),
            sent,
        )
    }

    // ---- Other states

    @Test
    fun a_place_that_cannot_be_read_says_so_with_no_field_and_no_menu() {
        show(NoteUiState(ScreenState.Error(AppError.Unexpected())))
        compose.onNodeWithText("تعذّر فتح الملاحظة.").assertExists()
        // Why, in the cause's own line from the app's one set of failure words.
        compose.onNodeWithText("حدث خلل لم نتوقعه.").assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onAllNodes(hasContentDescription("خيارات الملاحظة")).assertCountEquals(0)
        // Until its place is read the bar says what the page is.
        compose.onNodeWithText("ملاحظة").assert(isHeading())
        compose.onNodeWithText("أعد المحاولة").performClick()
        assertEquals(listOf<NoteIntent>(NoteIntent.Retry), sent)
    }

    @Test
    fun a_place_that_failed_again_says_more() {
        val error = ScreenState.Error(AppError.Unexpected())
        show(NoteUiState(error, problem = Problem.NeedsPerson(Cause.Unexpected, again = true)))
        compose.onNodeWithText("حدث خلل لم نتوقعه. إن تكرّر ، أغلق البيت وافتحه من جديد.").assertExists()
        compose.onNodeWithText("أعد المحاولة").assertExists()
    }

    @Test
    fun what_could_not_be_kept_is_said_under_the_field_with_the_way_to_try_again_and_the_words_stay() {
        show(written.copy(text = "لم تُحفظ بعد", failed = NoteFailure.Keep))
        compose.onNodeWithText("تعذّر حفظ الملاحظة.").assertExists()
        compose.onNodeWithText("لم تُحفظ بعد").assertExists()
        compose.onNodeWithText("أعد المحاولة").performClick()
        assertEquals(listOf<NoteIntent>(NoteIntent.TryAgain), sent)

        show(written.copy(failed = NoteFailure.Delete))
        compose.onNodeWithText("تعذّر حذف الملاحظة.").assertExists()
    }

    // ---- The room around the field

    @Test
    fun under_a_run_longer_than_the_room_the_field_in_use_is_brought_into_sight() {
        // A room no taller than a phone leaves over its keyboard: the three ayahs alone fill it.
        room = SHORT
        show(NoteUiState(ScreenState.Content(run)))
        field.assert(isFocused())
        field.assertIsDisplayed()
        assertTrue(field.getUnclippedBoundsInRoot().bottom <= SHORT, "the field's end is inside the room")
    }

    @Test
    fun the_field_stays_in_sight_when_the_room_shrinks_around_it_as_the_keyboard_opens() {
        show(NoteUiState(ScreenState.Content(run.copy(words = WORDS)), text = WORDS, kept = true))
        field.performClick()
        field.assert(isFocused())
        // The keyboard takes the lower part of the screen: the page's room ends above it.
        room = SHORT
        compose.waitForIdle()
        field.assertIsDisplayed()
        assertTrue(field.getUnclippedBoundsInRoot().top < SHORT, "the field is in what is left of the room")
        // And typing there is still typing in the note.
        field.performTextInput("ز")
        assertEquals(NoteIntent.Typed("${WORDS}ز"), sent.last())
    }

    private fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private fun isFocused() = SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)

    private fun hasText(part: String) = androidx.compose.ui.test.hasText(part, substring = true)

    private companion object {
        val TARGET = 48.dp
        val FIELD = 132.dp

        /** What a phone of 844 leaves a page over its keyboard, about. */
        val SHORT = 320.dp
        const val WORDS = "ملاحظة كُتبت من قبل"
    }
}
