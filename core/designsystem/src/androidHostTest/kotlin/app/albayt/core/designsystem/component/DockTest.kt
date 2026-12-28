package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The dock (design v10 Q4b, as ADR 0051 changed it), laid out for real and read from the semantics tree: play or
 * pause, the words, and close at its end, where the next ayah was; the three are whole targets that share their room
 * with none, on the narrowest phone and at the largest text; the words end before the close and are heard whole; and
 * each of the three does its own thing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class DockTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val labels = DockLabels(play = "شغّل", pause = PAUSE, close = CLOSE, loading = "يُحمَّل الصوت")

    /** The text size the dock is shown at: changed, the same dock is laid out again. */
    private var scale by mutableFloatStateOf(1f)

    private fun show() = compose.setContent {
        Scaled(scale) {
            AppTheme {
                Dock(
                    title = TITLE,
                    playing = true,
                    labels = labels,
                    onPlayPause = { pressed += PAUSE },
                    onOpen = { pressed += TITLE },
                    onClose = { pressed += CLOSE },
                    line = LINE,
                )
            }
        }
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun SemanticsNodeInteraction.place(): Rect = getBoundsInRoot().rect()

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Test
    fun play_the_words_and_close_at_the_end_are_whole_targets_that_share_with_none_at_every_text_size() {
        show()
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            val screen = compose.onRoot().place()
            val play = compose.onNodeWithContentDescription(PAUSE).place()
            val words = compose.onNodeWithText(TITLE).place()
            val close = compose.onNodeWithContentDescription(CLOSE).place()
            listOf(play, words, close).forEach { target ->
                assertTrue(target.width >= WHOLE && target.height >= WHOLE, "at $size a target is $target")
                assertTrue(target.left >= screen.left && target.right <= screen.right, "at $size $target leaves")
            }
            // Arabic: from the right, play, then the words, then close at the end.
            assertTrue(play.left >= words.right, "at $size play and the words share room: $play $words")
            assertTrue(words.left >= close.right, "at $size the words run under the close: $words $close")
        }
    }

    @Test
    fun the_words_are_heard_whole_and_the_next_ayah_is_no_longer_there() {
        scale = 2f
        show()
        // The words are one stop that opens the reader: a screen reader hears the title and its line, uncut.
        val heard = compose.onNodeWithText(TITLE).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
        assertEquals(listOf(TITLE, LINE), heard?.map { it.text })
        compose.onAllNodesWithContentDescription("الآية التالية").assertCountEquals(0)
    }

    @Test
    fun each_of_the_three_does_its_own_thing() {
        show()
        compose.onNodeWithContentDescription(PAUSE).performClick()
        compose.onNodeWithText(TITLE).performClick()
        compose.onNodeWithContentDescription(CLOSE).performClick()
        assertEquals(listOf(PAUSE, TITLE, CLOSE), pressed)
    }

    private companion object {
        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val WHOLE = 48f - 0.01f

        /** One of the longest titles there are. */
        const val TITLE = "المؤمنون ، الآية ١١٨"
        const val LINE = "علي جابر ، تلاوة"
        const val PAUSE = "أوقف"
        const val CLOSE = "أغلق المشغّل"
    }
}
