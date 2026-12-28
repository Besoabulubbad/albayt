package app.albayt.core.designsystem.component

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A person's own microphone in one line (docs/specs/screens/live.md, "His own microphone"), read from its picture: its
 * mark fills from its base up by how loud the voice is that is sent, and is empty in silence and whatever is said of
 * the sound when it is closed or on its way. A voice that moves draws it again and composes nothing. The whole line is
 * its target, and its words move nothing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MicrophoneLineTest {

    @get:Rule
    val compose = createComposeRule()

    private var level by mutableFloatStateOf(0f)
    private var look by mutableStateOf(MicrophoneLook.Open)
    private var words by mutableStateOf(OPEN)
    private var mode by mutableStateOf(ThemeMode.Light)
    private var composed = 0
    private var pressed = 0

    private fun show(textScale: Float = 1f, still: Boolean = false) = compose.setContent {
        AppTheme(mode, textScale = textScale) {
            MicrophoneLine(look, { level }, LABEL, words, { pressed++ }, room = listOf(OPEN, CLOSED), still = still)
            SideEffect { composed++ }
        }
    }

    private fun line() = compose.onNode(hasContentDescription(LABEL))

    /** The rows of the line in which the mark is filled, from its top to its base, [after] so long. */
    private fun filled(after: Long = EASED): List<Int> {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(after)
        compose.waitForIdle()
        val picture = line().captureToImage().toPixelMap()
        return (0 until picture.height).filter { y ->
            (0 until picture.width).count { x -> picture[x, y].let { it.red - it.blue > ACCENT } } > FEW
        }
    }

    @Test
    fun the_mark_fills_from_its_base_by_how_loud_the_voice_is_and_is_empty_in_silence() {
        show()
        for (theme in listOf(ThemeMode.Light, ThemeMode.Dark)) {
            mode = theme
            level = 0f
            assertEquals(emptyList(), filled(), "$theme, silent")
            level = 1f
            // It goes up with the voice and not at once: the mark smooths what it is given by itself.
            val rising = filled(after = 0)
            val whole = filled()
            assertTrue(rising.size < whole.size, "$theme: ${rising.size} rows at once, of ${whole.size}")
            // Readable at its size: the body of a mark of 24, thirteen of the icon's 24 parts tall.
            assertTrue(whole.size > 3 * 11, "$theme: ${whole.size} rows of a phone with three to a dp")
            val composedBefore = composed
            var before = 0
            for (loud in listOf(0.25f, 0.5f, 0.75f)) {
                level = loud
                val now = filled()
                assertEquals(whole.last(), now.last(), "$theme, $loud: from its base")
                assertTrue(now.size > before + whole.size / 6, "$theme, $loud: ${now.size} rows after $before")
                before = now.size
            }
            assertEquals(composedBefore, composed, "a voice that moves composes nothing")
        }
    }

    @Test
    fun closed_or_on_its_way_it_is_empty_whatever_is_said_of_the_sound() {
        level = 1f
        show()
        for (now in listOf(MicrophoneLook.Closed, MicrophoneLook.Waiting)) {
            look = now
            assertEquals(emptyList(), filled(), "$now")
        }
    }

    @Test
    fun with_reduced_motion_it_is_whole_while_a_voice_goes_out_and_does_not_move() {
        show(still = true)
        assertEquals(emptyList(), filled())
        val seen = listOf(0.1f, 0.4f, 0.9f).map {
            level = it
            filled()
        }
        assertEquals(1, seen.distinct().size, "it does not follow the voice")
    }

    @Test
    fun the_line_is_a_whole_target_at_one_place_whatever_its_words_are() {
        show()
        val open = line().getBoundsInRoot()
        assertTrue(open.bottom - open.top == 48.dp && open.right - open.left > 100.dp, "$open")
        line().performClick()
        look = MicrophoneLook.Closed
        words = CLOSED
        compose.waitForIdle()
        assertEquals(open, line().getBoundsInRoot())
        assertEquals(1, pressed)
    }

    @Test
    fun at_the_largest_text_the_mark_grows_with_its_words_inside_the_same_target() {
        level = 1f
        show(textScale = 2f)
        val rows = filled().size
        assertTrue(rows > 3 * 17, "$rows")
        assertEquals(48.dp, line().getBoundsInRoot().run { bottom - top })
    }

    private companion object {
        const val LABEL = "أغلق الميكروفون"
        const val OPEN = "ميكروفونك مفتوح"
        const val CLOSED = "ميكروفونك مغلق"
        const val ACCENT = 0.12f

        /** A voice that holds is reached long before this, in milliseconds, up or down. */
        const val EASED = 3_000L

        /** Fewer than this in a row are the edge of a stroke. */
        const val FEW = 3
    }
}
