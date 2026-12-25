package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Passage
import app.albayt.core.model.Ayah
import app.albayt.core.model.NotePlace
import app.albayt.core.model.VerseCollection
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * «علامة», its line and «أضف إلى مجموعة» on the real screen (docs/specs/screens.md, "«علامة» and «أضف إلى
 * مجموعة»"): the bar in the board's order and words, the line at the page's foot with its way on, the sheet of
 * collections with its checks, and the asking for a new collection's name.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class KeepingTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    /** Page 50 holds one ayah, which is selected, and its words are read. */
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            pages = mapOf(50 to ScreenState.Content(samplePage(50))),
            selection = AyahSpan(sampleAyah(50), sampleAyah(50)),
            tapped = sampleAyah(50),
            passage = Passage(
                from = sampleAyah(50),
                to = sampleAyah(50),
                ayahs = listOf(Ayah(sampleAyah(50), 50, emptyList(), "")),
                names = mapOf(3 to "آل عمران"),
            ),
            note = SelectionNote(NotePlace.of(sampleAyah(50)), "آل عمران"),
        ),
    )

    @Test
    fun the_bar_is_in_the_board_s_order_and_its_mark_says_when_the_ayah_is_saved() {
        show()
        // Right to left: the first stands at the right.
        val words = listOf("استمع", "انسخ", "شارك", "علامة", "المزيد")
        val order = words.sortedByDescending { compose.onNodeWithText(it).getBoundsInRoot().left }
        assertEquals(words, order)
        listOf("احفظ", "مجموعة", "ملاحظة", "ادرس").forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }

        compose.onNodeWithText("علامة").performClick()
        assertEquals(MushafIntent.ToggleSave, intents.last())
        state = state.copy(saved = true)
        compose.onNodeWithText("محفوظة").assertExists()
        compose.onAllNodesWithText("علامة").assertCountEquals(0)
    }

    @Test
    fun the_saved_line_is_at_the_foot_of_the_page_and_leads_to_the_collections() {
        state = state.copy(saved = true, notice = Notice.Saved)
        show()
        val line = compose.onNodeWithText("حُفظت في العلامات.").getBoundsInRoot()
        val pageBar = compose.onNodeWithText("الصفحة ٥٠").getBoundsInRoot()
        assertTrue(line.bottom <= pageBar.top, "over the page bar: $line, $pageBar")
        assertTrue(line.top > HALF, "at the foot, not the head: $line")

        compose.onNodeWithText("أضف إلى مجموعة").performClick()
        assertEquals(MushafIntent.Collections(open = true), intents.last())
    }

    @Test
    fun the_ayah_bar_keeps_clear_of_the_line() {
        // The page's one ayah fills it, so the bar has no room beside the selection and sits at the page's foot.
        show()
        val alone = onScreen("استمع")
        state = state.copy(saved = true, notice = Notice.Saved)
        compose.waitForIdle()
        val line = onScreen("حُفظت في العلامات.")
        val bar = onScreen("استمع")
        assertTrue(alone.bottom > line.top, "without the line the bar stands where the line will be: $alone, $line")
        assertTrue(bar.bottom <= line.top, "the bar is over the line, not on it: $bar, $line")

        state = state.copy(notice = null)
        compose.waitForIdle()
        assertEquals(alone, onScreen("استمع"), "and comes back down when the line has gone")
    }

    @Test
    fun only_the_saved_line_has_a_way_on() {
        state = state.copy(notice = Notice.Removed)
        show()
        compose.onNodeWithText("أُزيلت من العلامات.").assertExists()
        compose.onAllNodesWithText("أضف إلى مجموعة").assertCountEquals(0)
        state = state.copy(notice = Notice.Copied)
        compose.onNodeWithText("نُسخت الآية").assertExists()
        compose.onAllNodesWithText("أضف إلى مجموعة").assertCountEquals(0)
    }

    @Test
    fun the_line_waits_under_an_open_sheet_and_its_time_starts_when_it_shows() {
        compose.mainClock.autoAdvance = false
        state = state.copy(notice = Notice.Saved, settingsOpen = true)
        show()
        compose.onAllNodesWithText("حُفظت في العلامات.").assertCountEquals(0)
        compose.mainClock.advanceTimeBy(LONGER_THAN_THE_LINE)
        assertTrue(MushafIntent.NoticeShown !in intents, "its time has not started")

        state = state.copy(settingsOpen = false)
        compose.waitForIdle() // the change is seen; with the clock held, the next frames draw it
        compose.mainClock.advanceTimeBy(A_MOMENT)
        compose.onNodeWithText("حُفظت في العلامات.").assertExists()
        compose.mainClock.advanceTimeBy(ALMOST_FIVE_SECONDS - A_MOMENT)
        assertTrue(MushafIntent.NoticeShown !in intents, "it stays five seconds")
        compose.mainClock.advanceTimeBy(THE_REST)
        assertTrue(MushafIntent.NoticeShown in intents)
    }

    @Test
    fun a_line_with_nothing_to_press_stays_four_seconds() {
        compose.mainClock.autoAdvance = false
        state = state.copy(notice = Notice.Copied)
        show()
        compose.mainClock.advanceTimeBy(ALMOST_FOUR_SECONDS)
        assertTrue(MushafIntent.NoticeShown !in intents)
        compose.mainClock.advanceTimeBy(THE_REST)
        assertTrue(MushafIntent.NoticeShown in intents)
    }

    @Test
    fun the_sheet_lists_the_collections_with_a_check_on_those_that_hold_the_ayah() {
        state = state.copy(
            collecting = Collecting(
                collections = listOf(collection("a", "الصبر", 4), collection("b", "الشكر", 3)),
                holding = setOf("a"),
            ),
        )
        show()
        compose.onNodeWithText("أضف إلى مجموعة").assert(isHeading())
        compose.onNodeWithText("٤ آيات").assertExists()
        compose.onNodeWithText("٣ آيات").assertExists()
        // The check is said in the phone's own word.
        compose.onNode(hasText("الصبر") and hasClick()).assertIsSelected()
        compose.onNode(hasText("الشكر") and hasClick()).assertIsNotSelected()
        // An open sheet hides the ayah bar.
        compose.onAllNodesWithText("استمع").assertCountEquals(0)

        compose.onNodeWithText("الشكر").performClick()
        assertEquals(MushafIntent.InCollection("b"), intents.last())
        compose.onNodeWithText("الصبر").performClick()
        assertEquals(MushafIntent.InCollection("a"), intents.last())
        compose.onNodeWithText("مجموعة جديدة").performClick()
        assertEquals(MushafIntent.NameCollection(asking = true), intents.last())
    }

    @Test
    fun before_any_collection_the_sheet_has_only_the_way_to_make_one() {
        state = state.copy(collecting = Collecting(collections = emptyList()))
        show()
        compose.onNodeWithText("مجموعة جديدة").assertExists()
        compose.onAllNodes(hasContentDescription("المرجعيات")).assertCountEquals(0)
    }

    @Test
    fun the_name_is_typed_in_a_field_in_use_and_the_done_key_or_the_button_makes_the_collection() {
        state = state.copy(collecting = Collecting(collections = emptyList(), naming = true))
        show()
        val field = compose.onNode(hasSetTextAction())
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true))
        compose.onNodeWithText("حتى ٤٠ حرفًا.").assertExists()
        compose.onNode(isNotEnabled() and hasAnyDescendant(hasText("أضف"))).assertExists()

        field.performTextInput("الشكر")
        assertEquals(MushafIntent.NameTyped("الشكر"), intents.last())
        state = state.copy(collecting = state.collecting?.copy(name = NewName("الشكر")))
        compose.onNodeWithText("أضف").assertIsEnabled().performClick()
        assertEquals(MushafIntent.NameDone, intents.last())

        intents.clear()
        field.performImeAction()
        assertEquals(listOf<MushafIntent>(MushafIntent.NameDone), intents)
    }

    @Test
    fun a_name_that_is_taken_is_said_under_the_field_and_cannot_be_used() {
        val taken = NewName("الصبر", taken = true)
        state = state.copy(
            collecting = Collecting(listOf(collection("a", "الصبر", 4)), name = taken, naming = true),
        )
        show()
        compose.onNodeWithText("لديك مجموعة بهذا الاسم.").assertExists()
        compose.onAllNodesWithText("حتى ٤٠ حرفًا.").assertCountEquals(0)
        compose.onNode(hasSetTextAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "لديك مجموعة بهذا الاسم."))
        compose.onNode(isNotEnabled() and hasAnyDescendant(hasText("أضف"))).assertExists()
    }

    /** Where the node with [text] is on the screen, whichever window it is in (the bar has its own). */
    private fun onScreen(text: String): Rect {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        return Rect(node.positionOnScreen, node.size.toSize())
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, { intents += it }) } }

    private fun collection(id: String, name: String, verses: Int) =
        VerseCollection(id, name, isDefault = false, verses, Instant.fromEpochMilliseconds(0))

    private fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private fun hasClick() = hasClickAction()

    private companion object {
        val HALF = 422.dp
        const val LONGER_THAN_THE_LINE = 6_000L
        const val ALMOST_FOUR_SECONDS = 3_900L
        const val ALMOST_FIVE_SECONDS = 4_900L
        const val THE_REST = 200L
        const val A_MOMENT = 100L
    }
}
