package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The label over a control of a sheet, with its note (R3's «مؤقت النوم» and the time left; the design's answers of
 * 30 December 2026, "The radio's sheet with one switch"): the note at the end of the label's line, and under the
 * label where the two no longer share a line, found at the very width where they stop sharing it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SheetLabelTest {

    @get:Rule
    val compose = createComposeRule()

    private var width by mutableStateOf(ROOMY)
    private var note by mutableStateOf<String?>(NOTE)

    private fun show() {
        compose.setContent {
            AppTheme { Box(Modifier.width(width)) { SheetLabel(LABEL, Modifier.testTag(LINE), note = note) } }
        }
        compose.waitForIdle()
    }

    private fun SemanticsNodeInteraction.place(): Rect =
        getBoundsInRoot().let { Rect(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    private fun line() = compose.onNodeWithTag(LINE).place()
    private fun label() = compose.onNodeWithText(LABEL).place()
    private fun note() = compose.onNodeWithText(NOTE).place()

    private fun lines(words: String): Int {
        val laid = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(words).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(laid) }
        return laid.single().lineCount
    }

    private fun near(a: Float, b: Float) = abs(a - b) <= PIXEL

    @Test
    fun with_room_the_note_stands_at_the_end_of_the_labels_line() {
        show()
        val (line, label, note) = Triple(line(), label(), note())
        // Arabic: the label from the right, the note at the left end, both in the middle of one line's height.
        assertTrue(near(label.right, line.right) && near(note.left, line.left), "$line $label $note")
        assertTrue(near(label.center.y, note.center.y), "one line: $label $note")
        assertTrue(near(line.height, maxOf(label.height, note.height)), "no taller than its words: $line")
    }

    @Test
    fun where_the_two_no_longer_share_a_line_the_note_moves_under_the_label_at_the_lines_start() {
        width = NARROW
        show()
        val (line, label, note) = Triple(line(), label(), note())
        assertTrue(note.top >= label.bottom, "under the label: $label $note")
        assertTrue(near(label.right, line.right) && near(note.right, line.right), "both from the start: $label $note")
        assertTrue(label.left >= line.left - PIXEL && note.left >= line.left - PIXEL, "inside the line: $label $note")
        assertTrue(near(line.height, label.height + UNDER + note.height), "as tall as both: $line $label $note")
        assertEquals(1 to 1, lines(LABEL) to lines(NOTE), "neither is broken in two")
    }

    @Test
    fun the_note_moves_at_the_very_width_where_the_two_and_the_room_between_them_stop_fitting() {
        show()
        val needed = (label().width + BETWEEN + note().width).dp
        width = needed
        compose.waitForIdle()
        assertTrue(near(label().center.y, note().center.y), "at $needed they share the line")
        assertTrue(label().left - note().right >= BETWEEN - PIXEL, "eight apart: ${label()} ${note()}")
        width = needed - 1.dp
        compose.waitForIdle()
        assertTrue(note().top >= label().bottom, "a dp narrower the note is under the label")
    }

    @Test
    fun alone_the_label_is_a_heading_and_the_line_is_as_tall_as_it() {
        note = null
        show()
        compose.onNode(hasText(LABEL) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
        compose.onAllNodesWithText(NOTE).assertCountEquals(0)
        assertTrue(near(line().height, label().height), "${line()} ${label()}")
        assertTrue(near(line().width, ROOMY.value), "it takes the width it is given: ${line()}")
    }

    private companion object {
        const val LINE = "line"
        const val LABEL = "مؤقت النوم"
        const val NOTE = "حتى نهاية الآية"

        /** A pixel, at 3 pixels a dp, and a little for rounding. */
        const val PIXEL = 0.4f

        /** The least room between the two on one line, and the room under the label when they are two. */
        const val BETWEEN = 8f
        const val UNDER = 2f
        val ROOMY: Dp = 320.dp
        val NARROW: Dp = 120.dp
    }
}
