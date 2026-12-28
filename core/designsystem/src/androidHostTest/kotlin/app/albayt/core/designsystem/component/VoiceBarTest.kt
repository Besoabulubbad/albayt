package app.albayt.core.designsystem.component

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The bar a voice fills in a row (design v10 S2, «تكلّم لترى المستوى»), read from its picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class VoiceBarTest {

    @get:Rule
    val compose = createComposeRule()

    private var level by mutableFloatStateOf(0f)
    private var still by mutableStateOf(false)
    private var composed = 0

    private fun show() = compose.setContent {
        AppTheme(reducedMotion = still) {
            ListRow("الميكروفون", Modifier.testTag(ROW), trailing = RowTrailing.Voice { level })
            SideEffect { composed++ }
        }
    }

    /** The columns of the row's middle that are drawn in the accent. */
    private fun filled(): List<Int> {
        // The bar smooths what it is given by itself: a voice that holds is reached long before this.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(EASED)
        compose.waitForIdle()
        val picture: PixelMap = compose.onNodeWithTag(ROW).captureToImage().toPixelMap()
        return (0 until picture.width).filter { x -> picture[x, picture.height / 2].let { it.red - it.blue > ACCENT } }
    }

    @Test
    fun it_fills_from_its_start_by_how_loud_the_voice_is_and_a_voice_that_moves_composes_nothing() {
        show()
        assertEquals(emptyList(), filled(), "silent")
        var before = 0
        var start: Int? = null
        for (loud in listOf(0.1f, 0.5f, 1f)) {
            level = loud
            val now = filled()
            assertTrue(now.size > before, "$loud: ${now.size} after $before")
            // Right to left: it grows to the left from the same place.
            assertEquals(start ?: now.last(), now.last())
            start = now.last()
            before = now.size
        }
        assertEquals(1, composed)
    }

    @Test
    fun with_less_motion_asked_for_it_is_whole_while_there_is_a_voice() {
        still = true
        show()
        assertEquals(emptyList(), filled())
        val seen = listOf(0.1f, 0.4f, 1f).map {
            level = it
            filled().size
        }
        assertEquals(1, seen.distinct().size, "$seen")
    }

    private companion object {
        const val ROW = "row"
        const val ACCENT = 0.12f
        const val EASED = 3_000L
    }
}
