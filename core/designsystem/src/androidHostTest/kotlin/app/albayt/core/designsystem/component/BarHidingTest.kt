package app.albayt.core.designsystem.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Durations
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A bar that hides by itself and its ground (design answers, B.6): when the wait runs out and what starts it again,
 * which taps are the ground's, and what a hidden bar is for a finger and for a screen reader.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class BarHidingTest {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(true)
    private var resting by mutableStateOf(true)
    private var rests = 0
    private var groundTaps = 0
    private var presses = 0
    private var drawn = false

    /** A ground with one control in its middle, and the reader's top bar over its top. */
    private fun show(reducedMotion: Boolean = false) = compose.setContent {
        AppTheme {
            BarGround(resting, onRest = { rests++ }, onTap = { groundTaps++ }, Modifier.fillMaxSize()) {
                Box(
                    Modifier.align(Alignment.Center).size(CONTROL)
                        .pointerInput(Unit) { detectTapGestures { presses++ } },
                )
                HidingBar(shown, reducedMotion = reducedMotion) {
                    DisposableEffect(Unit) {
                        drawn = true
                        onDispose { drawn = false }
                    }
                    ReaderTopBar(ReaderTopBarLabels(BACK, "ابحث"), onBack = { presses++ }, onSearch = {})
                }
            }
        }
    }

    @Test
    fun the_ground_rests_four_seconds_after_the_last_touch_and_every_touch_starts_the_wait_again() {
        show()
        pass(ALMOST)
        assertEquals(0, rests, "not before the design's four seconds")
        // A touch on a control counts too: the ground sees every touch and takes none.
        tapAt(Spot.Control)
        assertEquals(1, presses)
        pass(ALMOST)
        assertEquals(0, rests, "the wait started again with the touch")
        pass(REST - ALMOST)
        assertEquals(1, rests)
        pass(REST * 3)
        assertEquals(1, rests, "told once, until something is touched again")

        compose.onRoot().performTouchInput { swipeUp() }
        pass(ALMOST)
        assertEquals(1, rests)
        pass(REST - ALMOST)
        assertEquals(2, rests, "a finger that moved is a touch as well")
    }

    @Test
    fun the_wait_does_not_run_while_a_finger_is_down_or_while_the_ground_is_not_resting() {
        show()
        compose.onRoot().performTouchInput { down(center) }
        pass(REST * 2)
        assertEquals(0, rests, "a finger is on the screen")
        compose.onRoot().performTouchInput { up() }
        pass(ALMOST)
        assertEquals(0, rests)
        pass(REST - ALMOST)
        assertEquals(1, rests, "four seconds after it left")

        resting = false
        compose.waitForIdle()
        tapAt(Spot.Control)
        pass(REST * 2)
        assertEquals(1, rests, "something holds the bar: nothing is told")
        resting = true
        compose.waitForIdle()
        pass(ALMOST)
        assertEquals(1, rests, "the wait starts when the hold ends, not before")
        pass(REST - ALMOST)
        assertEquals(2, rests)
    }

    @Test
    fun a_tap_that_nothing_took_is_the_ground_s_and_a_tap_on_a_control_is_not() {
        show()
        tapAt(Spot.Paper)
        assertEquals(1, groundTaps)
        tapAt(Spot.Control)
        assertEquals(1, groundTaps, "the control took its own tap")
        assertEquals(1, presses)
        compose.onNodeWithContentDescription(BACK).performClick()
        assertEquals(2, presses)
        assertEquals(1, groundTaps, "and so did the bar's")
        // Only the bar's controls take a touch: between them it reaches what is under the bar.
        tapAt(Spot.Bar)
        assertEquals(2, groundTaps)
    }

    @Test
    fun a_finger_that_moved_is_not_a_tap() {
        show()
        // Nothing here scrolls, so nothing takes the move: it is still not a tap.
        compose.onRoot().performTouchInput {
            down(Offset(centerX, centerY + CONTROL.toPx()))
            moveBy(Offset(0f, CONTROL.toPx()))
            up()
        }
        compose.waitForIdle()
        assertEquals(0, groundTaps)
        // A finger that only trembles is one.
        compose.onRoot().performTouchInput {
            down(Offset(centerX, centerY + CONTROL.toPx()))
            moveBy(Offset(1f, 1f))
            up()
        }
        compose.waitForIdle()
        assertEquals(1, groundTaps)
    }

    @Test
    fun a_hidden_bar_is_out_of_reach_at_once_and_gone_when_its_fade_ends() {
        show()
        val back = compose.onNodeWithContentDescription(BACK).getBoundsInRoot()
        val where = with(compose.density) {
            Offset((back.left + back.right).toPx() / 2, (back.top + back.bottom).toPx() / 2)
        }
        compose.mainClock.autoAdvance = false
        set(shown = false)
        assertTrue(drawn, "it is still fading")
        compose.onAllNodes(hasContentDescription(BACK)).assertCountEquals(0)
        compose.onRoot().performTouchInput { click(where) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0, presses, "its controls cannot be pressed while it fades")
        assertEquals(0, groundTaps, "and the press is not the ground's yet")

        compose.mainClock.advanceTimeBy(Durations.base.toLong() + FRAMES)
        assertFalse(drawn, "gone after motion.base")
        compose.onRoot().performTouchInput { click(where) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, groundTaps, "a tap on its place reaches what is under it")
        assertEquals(0, presses)

        set(shown = true)
        compose.mainClock.advanceTimeBy(Durations.base.toLong() + FRAMES)
        compose.onNodeWithContentDescription(BACK).performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, presses, "back again, its controls work")
    }

    @Test
    fun with_reduced_motion_the_bar_goes_and_comes_at_once() {
        show(reducedMotion = true)
        compose.mainClock.autoAdvance = false
        set(shown = false)
        assertFalse(drawn, "no fade")
        set(shown = true)
        assertTrue(drawn)
        compose.onAllNodes(hasContentDescription(BACK)).assertCountEquals(1)
    }

    /** With the clock held: the change is told, and two frames draw it. */
    private fun set(shown: Boolean) {
        this.shown = shown
        compose.waitForIdle()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
    }

    private fun pass(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private enum class Spot { Paper, Control, Bar }

    /** The paper is under the control; the bar's own paper is its middle, between back and search. */
    private fun tapAt(spot: Spot) {
        compose.onRoot().performTouchInput {
            click(
                when (spot) {
                    Spot.Paper -> Offset(centerX, centerY + CONTROL.toPx())
                    Spot.Control -> center
                    Spot.Bar -> Offset(centerX, ReaderTopBarHeight.toPx() / 2)
                },
            )
        }
        compose.waitForIdle()
    }

    private companion object {
        const val BACK = "رجوع"
        val CONTROL = 80.dp

        /** The design's wait, and a time safely short of it: a tap and the frames around it take a little. */
        const val REST = 4_000L
        const val ALMOST = 3_500L

        /** A few frames past an animation's end, for it to settle. */
        const val FRAMES = 64L
    }
}
