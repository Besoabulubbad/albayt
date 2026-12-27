package app.albayt.core.designsystem.component

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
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
 * A person's own microphone fills with the voice that is sent (docs/specs/screens/live.md, "His own microphone"), read
 * from its picture: from its base up by how loud it is, empty in silence, and empty whatever is said of the sound when
 * it is closed or on its way. A voice that moves draws it again and composes nothing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MicrophoneButtonTest {

    @get:Rule
    val compose = createComposeRule()

    private var level by mutableFloatStateOf(0f)
    private var look by mutableStateOf(MicrophoneLook.Open)
    private var still by mutableStateOf(false)
    private var composed = 0

    private fun show() = compose.setContent {
        AppTheme {
            MicrophoneButton(look, { level }, LABEL, "ميكروفونك مفتوح", {}, still = still)
            SideEffect { composed++ }
        }
    }

    /** How far up the microphone's body, and how far up the circle behind it, the voice stands: 0 to 1. */
    private fun filled(): Pair<Float, Float> {
        compose.waitForIdle()
        val picture = compose.onNode(hasContentDescription(LABEL)).captureToImage().toPixelMap()
        // The body is in the middle; the circle's own fill is seen a third of the way from its side.
        return picture.accentIn(picture.width / 2, from = BODY_TOP, to = BODY_FOOT) to
            picture.accentIn(picture.width / 5, from = CIRCLE_TOP, to = CIRCLE_FOOT)
    }

    private fun PixelMap.accentIn(x: Int, from: Float, to: Float): Float {
        val rows = (height * from).toInt()..(height * to).toInt()
        return rows.count { y -> this[x, y].let { it.red - it.blue > ACCENT } } / rows.count().toFloat()
    }

    @Test
    fun it_fills_from_its_base_by_how_loud_the_voice_is_and_is_empty_in_silence() {
        show()
        assertEquals(0f to 0f, filled(), "silent")
        var before = 0f to 0f
        for (loud in listOf(0.3f, 0.6f, 1f)) {
            level = loud
            val now = filled()
            assertTrue(now.first > before.first && now.second > before.second, "$loud: $now after $before")
            before = now
        }
        assertTrue(before.first > 0.95f && before.second > 0.95f, "a loud voice fills it whole: $before")
        assertEquals(1, composed, "it was drawn again and composed once")
    }

    @Test
    fun closed_or_on_its_way_it_is_empty_whatever_is_said_of_the_sound() {
        level = 1f
        look = MicrophoneLook.Closed
        show()
        for (now in listOf(MicrophoneLook.Closed, MicrophoneLook.Waiting)) {
            look = now
            assertEquals(0f to 0f, filled(), "$now")
        }
    }

    @Test
    fun with_reduced_motion_it_is_whole_while_a_voice_goes_out_and_does_not_move() {
        still = true
        show()
        assertEquals(0f to 0f, filled())
        val seen = listOf(0.1f, 0.4f, 0.9f).map {
            level = it
            filled()
        }
        assertEquals(1, seen.distinct().size, "it does not follow the voice: $seen")
        assertTrue(seen.first().first > 0.95f)
    }

    private companion object {
        const val LABEL = "أغلق الميكروفون"
        const val ACCENT = 0.12f

        /** Where the microphone's body and the circle stand, as shares of the button's height. */
        const val BODY_TOP = 0.26f
        const val BODY_FOOT = 0.53f
        const val CIRCLE_TOP = 0.2f
        const val CIRCLE_FOOT = 0.8f
    }
}
