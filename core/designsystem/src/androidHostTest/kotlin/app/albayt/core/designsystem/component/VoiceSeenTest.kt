package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * A voice as the pieces are given it ([easedVoice]): they smooth it by themselves, change together in one frame however
 * far apart they came, compose nothing for it, and leave the page alone while it holds.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "xxhdpi")
class VoiceSeenTest {

    @get:Rule
    val compose = createComposeRule()

    private var loudness by mutableFloatStateOf(0f)
    private var second by mutableStateOf(false)
    private var composed = 0
    private val shown = HashMap<String, () -> Float>()

    @Composable
    private fun Piece(name: String) {
        shown[name] = easedVoice { loudness }
        SideEffect { composed++ }
    }

    private fun show(still: Boolean = false, content: @Composable () -> Unit) = compose.setContent {
        AppTheme { CompositionLocalProvider(LocalReducedMotion provides still) { content() } }
    }

    private fun hear(level: Float) {
        loudness = level
        Snapshot.sendApplyNotifications()
    }

    /** What [name] shows after each of [frames] frames. */
    private fun after(frames: Int, vararg names: String): List<List<Float>> = List(frames) {
        compose.mainClock.advanceTimeByFrame()
        names.map { shown.getValue(it)() }
    }

    @Test
    fun pieces_that_came_apart_change_in_the_same_frames_and_at_most_every_40_ms() {
        compose.mainClock.autoAdvance = false
        show {
            Piece("ring")
            if (second) Piece("bars")
        }
        compose.mainClock.advanceTimeByFrame()
        hear(0.4f)
        after(4, "ring")
        second = true
        Snapshot.sendApplyNotifications()
        after(3, "ring")
        hear(1f)
        // Both have stepped once after the change; from here on they are on one beat.
        after(4, "ring", "bars")
        hear(0f)
        val fell = after(60, "ring", "bars")
        val changed = List(2) { piece ->
            fell.indices.drop(1).filter { fell[it][piece] != fell[it - 1][piece] }
        }
        // Down over `slow`, 320 ms (K7): a step on each beat of it that changes what is drawn, and then at rest.
        assertTrue(changed[0].size >= 5, "it goes down by steps: ${changed[0]}")
        assertTrue(changed[0].last() <= SLOW_IN_FRAMES + 2, "and is down when the slow time is over: ${changed[0]}")
        assertEquals(changed[0], changed[1].take(changed[0].size), "in the same frames")
        assertTrue(changed[0].zipWithNext().all { (a, b) -> b - a >= 2 }, "never in two frames running: ${changed[0]}")
    }

    @Test
    fun a_voice_composes_nothing_and_one_that_holds_is_drawn_no_more() {
        compose.mainClock.autoAdvance = false
        show { Piece("ring") }
        compose.mainClock.advanceTimeByFrame()
        val before = composed
        hear(0.7f)
        val rose = after(120, "ring").flatten()
        assertEquals(0.7f, rose.last(), 0.02f)
        assertTrue(rose.distinct().size <= 8, "there in a few steps: ${rose.distinct()}")
        assertEquals(1, rose.takeLast(90).distinct().size, "and then it holds")
        assertEquals(before, composed, "nothing is composed for a voice")
        // With nothing left to step, the page comes to rest: this would never return if a piece kept asking for frames.
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun a_voice_colours_the_ring_and_nothing_inside_the_circle_with_a_picture_or_a_letter() {
        var picture by mutableStateOf<Int?>(null)
        show {
            PersonCircle("عمر", Modifier.testTag(CIRCLE).padding(ROOM), picture, voice = PersonVoice.Heard { loudness })
        }
        fun drawn(): Pair<List<Color>, Color> {
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(EASED)
            val pixels = compose.onNodeWithTag(CIRCLE).captureToImage().toPixelMap()
            val middle = pixels.height / 2
            val edge = with(compose.density) { ROOM.roundToPx() }
            // Across the middle, inside the circle's own outline; and just outside the ring of who is heard.
            val inside = (edge + INSIDE until pixels.width - edge - INSIDE).map { pixels[it, middle] }
            return inside to pixels[edge - with(compose.density) { OUTSIDE.roundToPx() }, middle]
        }
        listOf(null, 1).forEach { which ->
            picture = which
            loudness = 0f
            val silent = drawn()
            loudness = 1f
            val loud = drawn()
            assertEquals(silent.first, loud.first, "picture $which: inside the circle nothing changes")
            assertNotEquals(silent.second, loud.second, "picture $which: around it the voice is seen")
        }
    }

    @Test
    fun a_piece_that_comes_while_somebody_speaks_starts_where_their_voice_is() {
        compose.mainClock.autoAdvance = false
        loudness = 0.6f
        show { Piece("ring") }
        assertEquals(listOf(0.6f), after(1, "ring").single())
    }

    private companion object {
        /** `slow`, 320 ms, in frames of 16 ms. */
        const val SLOW_IN_FRAMES = 20
        const val CIRCLE = "circle"
        val ROOM = 10.dp

        /** Past the circle's outline, in pixels; and from the circle's edge to where a loud voice reaches. */
        const val INSIDE = 4
        val OUTSIDE = 6.dp

        /** A voice that holds is reached long before this, in milliseconds. */
        const val EASED = 3_000L
    }
}
