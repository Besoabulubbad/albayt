package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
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
 * The player bar (design v10 Q4, Z2, Z10), laid out for real and read from the semantics tree: six controls, each a
 * whole 48 target that shares its room with no other, on the narrowest phone and at the largest text; the caption on
 * its own line, or beside the controls from 420 of width; and × stops.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val actions = PlayerBarActions(
        onPlayPause = { pressed += PAUSE },
        onPrevious = { pressed += PREVIOUS },
        onNext = { pressed += NEXT },
        onRepeat = { pressed += REPEAT },
        onSpeed = { pressed += SPEED },
        onStop = { pressed += STOP },
    )
    private val labels = PlayerBarLabels(
        play = "شغّل",
        pause = PAUSE,
        loading = "يُحمَّل الصوت",
        previous = PREVIOUS,
        next = NEXT,
        repeat = REPEAT,
        repeatOff = "بلا تكرار",
        repeatAyah = "تكرار الآية",
        repeatSurah = "تكرار السورة",
        speed = SPEED,
        stop = STOP,
    )

    /** The longest speed there is, so the widest the speed's control can ask to be. */
    private val state = PlayerBarState(TITLE, RECITER, playing = true, RepeatMode.Off, speed = LONGEST_SPEED)

    private fun show(textScale: Float = 1f) {
        compose.setContent { Scaled(textScale) { AppTheme { PlayerBar(state, actions, labels) } } }
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    /** The six controls in the board's order: by what they say, or by the speed's own text. */
    private fun controls(): List<SemanticsNodeInteraction> = listOf(
        compose.onNodeWithContentDescription(REPEAT),
        compose.onNodeWithContentDescription(PREVIOUS),
        compose.onNodeWithContentDescription(PAUSE),
        compose.onNodeWithContentDescription(NEXT),
        compose.onNodeWithText(LONGEST_SPEED),
        compose.onNodeWithContentDescription(STOP),
    )

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    /** Every control is a whole 48 target, inside the screen, and no two share a point. */
    private fun assertSixWholeTargets() {
        val screen = compose.onRoot().getBoundsInRoot().rect()
        val targets = controls().map { it.getBoundsInRoot().rect() }
        targets.forEachIndexed { index, target ->
            assertTrue(target.width >= WHOLE && target.height >= WHOLE, "control $index is $target")
            assertTrue(target.left >= screen.left && target.right <= screen.right, "control $index leaves the screen")
        }
        for (a in targets.indices) {
            for (b in a + 1 until targets.size) {
                assertTrue(
                    !targets[a].overlaps(targets[b]),
                    "controls $a and $b share room: ${targets[a]} ${targets[b]}",
                )
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun on_the_narrowest_phone_six_whole_targets_fit_under_the_caption() {
        show()
        assertSixWholeTargets()
        val title = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        val first = controls().first().getBoundsInRoot().rect()
        assertTrue(title.bottom <= first.top, "the caption has its own line above the controls")
        compose.onNodeWithText(RECITER).assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_the_six_targets_still_fit_the_narrowest_phone() {
        show(textScale = 2f)
        assertSixWholeTargets()
        // The speed's text stopped growing where its target ends: it is not wider than 48.
        val speed = compose.onNodeWithText(LONGEST_SPEED).getBoundsInRoot().rect()
        assertEquals(TARGET, speed.width, HAIR, "the speed keeps to one target")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun from_420_of_width_the_caption_sits_beside_the_controls() {
        show()
        assertSixWholeTargets()
        val title = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        val row = controls().first().getBoundsInRoot().rect()
        assertTrue(title.top >= row.top && title.bottom <= row.bottom, "one row: $title beside $row")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun each_control_does_its_own_thing_and_the_x_stops() {
        show()
        controls().forEach { it.performClick() }
        assertEquals(listOf(REPEAT, PREVIOUS, PAUSE, NEXT, SPEED, STOP), pressed)
    }

    private companion object {
        const val TARGET = 48f

        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val HAIR = 0.01f
        const val WHOLE = TARGET - HAIR
        const val TITLE = "البقرة ١٥٢"
        const val RECITER = "علي جابر"
        const val LONGEST_SPEED = "١٫٢٥×"
        const val PAUSE = "أوقف"
        const val PREVIOUS = "الآية السابقة"
        const val NEXT = "الآية التالية"
        const val REPEAT = "التكرار"
        const val SPEED = "السرعة"
        const val STOP = "إيقاف التلاوة"
    }
}
