package app.albayt.core.designsystem.component

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What the keyboard does to a page and to a sheet (docs/specs/screens/shell.md, "The keyboard"): one that holds a
 * field ends above it, and one that holds none keeps its whole room. The window is told of a keyboard as Android
 * tells it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyboardRoomTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var view: View
    private var written by mutableStateOf(true)
    private var open by mutableStateOf(true)

    @Test
    fun a_page_that_holds_any_of_the_fields_ends_above_the_keyboard() {
        val fields = listOf<@Composable () -> Unit>(
            { SearchField("", {}, FIELD, SearchFieldLabels(clear = "امسح")) },
            { NameField("", {}, FIELD) },
            { NoteField("", {}, FIELD) },
        )
        var field by mutableStateOf(fields.first())
        show { Page { field() } }
        fields.forEach {
            field = it
            keyboard(0f)
            assertEquals(SCREEN, foot(), HAIR)
            keyboard(HALF_UP)
            assertEquals(SCREEN - HALF_UP, foot(), HAIR, "it follows the keyboard as it comes")
            keyboard(UP)
            assertEquals(SCREEN - UP, foot(), HAIR)
        }
    }

    @Test
    fun a_page_with_no_field_keeps_its_whole_room_and_takes_it_the_moment_its_field_goes() {
        written = false
        show { Page { if (written) NameField("", {}, FIELD) } }
        keyboard(UP)
        assertEquals(SCREEN, foot(), HAIR, "nothing is written here")
        written = true
        compose.waitForIdle()
        assertEquals(SCREEN - UP, foot(), HAIR)
        written = false
        compose.waitForIdle()
        assertEquals(SCREEN, foot(), HAIR, "the field went, and the keyboard is still closing")
    }

    @Test
    fun a_field_in_a_list_that_scrolls_counts_as_any_other() {
        show { Page { LazyColumn { item { SearchField("", {}, FIELD, SearchFieldLabels(clear = "امسح")) } } } }
        keyboard(UP)
        assertEquals(SCREEN - UP, foot(), HAIR)
    }

    @Test
    fun a_sheet_that_is_written_on_stands_on_the_keyboard_and_the_page_under_it_stays_whole() {
        show {
            Page {}
            ModalSheet(open, {}, actions = { Button(KEEP, {}, Modifier.fillMaxWidth()) }) { NameField("", {}, FIELD) }
        }
        val low = bottom(KEEP)
        keyboard(UP)
        assertEquals(low - UP, bottom(KEEP), HAIR, "the sheet is as much higher as the keyboard is tall")
        assertEquals(SCREEN, foot(), HAIR, "the page is as it was")
        assertEquals(SCREEN, scrimsHeight(), HAIR, "and so is the scrim")
    }

    /**
     * As the city's sheet: its list scrolls by itself, so its field is first composed while the sheet is being
     * measured, when whatever the sheet read of itself for that measure has been read.
     */
    @Test
    fun a_field_first_composed_as_its_sheet_is_measured_lifts_the_sheet_too() {
        show {
            Page {}
            ModalSheet(open, {}, scrolls = false) {
                NameField("", {}, FIELD)
                BasicText(KEEP)
            }
        }
        val low = bottom(KEEP)
        keyboard(HALF_UP)
        assertEquals(low - HALF_UP, bottom(KEEP), HAIR)
        keyboard(UP)
        assertEquals(low - UP, bottom(KEEP), HAIR)
    }

    @Test
    fun a_sheet_with_no_field_stays_at_the_foot_of_its_page() {
        show {
            Page {}
            ModalSheet(open, {}, actions = { Button(KEEP, {}, Modifier.fillMaxWidth()) }) { BasicText("سطر") }
        }
        val low = bottom(KEEP)
        keyboard(UP)
        assertEquals(low, bottom(KEEP), HAIR)
    }

    @Test
    fun the_keyboard_is_kept_clear_of_once_where_both_the_page_and_its_sheet_are_written_on() {
        show {
            KeyboardRoom(Modifier.fillMaxSize()) {
                NoteField("", {}, "رسالتك")
                ModalSheet(open, {}, actions = { Button(KEEP, {}, Modifier.fillMaxWidth()) }) {
                    NameField("", {}, FIELD)
                }
            }
        }
        val low = bottom(KEEP)
        keyboard(UP)
        assertEquals(low - UP, bottom(KEEP), HAIR)
    }

    @Test
    fun a_sheet_lets_go_of_its_field_as_it_closes_and_not_once_it_is_gone() {
        show { ModalSheet(open, {}) { NameField("", {}, FIELD) } }
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { open = false }
        repeat(A_FEW_FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        // It is still on its way out, and its keyboard with it.
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    /** A page as the shell holds one, with something at its foot. */
    @Composable
    private fun Page(content: @Composable () -> Unit) = KeyboardRoom(Modifier.fillMaxSize()) {
        content()
        BasicText(FOOT, Modifier.align(Alignment.BottomCenter))
    }

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        view = LocalView.current
        AppTheme { Box(Modifier.fillMaxSize()) { content() } }
    }

    private fun keyboard(height: Float) {
        compose.runOnUiThread {
            val pixels = (height * view.resources.displayMetrics.density).roundToInt()
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, pixels))
                .setVisible(WindowInsets.Type.ime(), height > 0f)
                .build()
            view.rootView.findViewById<View>(android.R.id.content).dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
    }

    private fun bottom(text: String): Float = compose.onNodeWithText(text).getBoundsInRoot().bottom.value

    private fun foot(): Float = bottom(FOOT)

    /** The scrim is the one thing to press that says nothing. */
    private fun scrimsHeight(): Float {
        val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.Text) and !hasSetTextAction()
        val seen = compose.onNode(hasClickAction() and quiet).getBoundsInRoot()
        assertTrue(seen.top.value <= HAIR)
        return seen.bottom.value.coerceAtMost(compose.onRoot().getBoundsInRoot().bottom.value)
    }

    private companion object {
        const val FIELD = "اسم المجموعة"
        const val FOOT = "أسفل الصفحة"
        const val KEEP = "احفظ"
        const val SCREEN = 844f
        const val UP = 320f
        const val HALF_UP = 140f
        const val HAIR = 0.5f

        /** Far fewer than the fifteen a sheet takes to leave. */
        const val A_FEW_FRAMES = 3
    }
}
