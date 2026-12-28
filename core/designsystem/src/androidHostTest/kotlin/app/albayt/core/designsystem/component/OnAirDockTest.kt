package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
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
 * The radio's dock, laid out for real and read from the semantics tree: the words at its start and stop at its end,
 * two whole targets that share their room with none on the narrowest phone and at the largest text; the words heard
 * whole; one control, which stops; and the same frame as the recitation's dock.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class OnAirDockTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val labels = OnAirDockLabels(stop = STOP, loading = LOADING)
    private var scale by mutableFloatStateOf(1f)
    private var loading by mutableStateOf(false)

    private fun show() = compose.setContent {
        Scaled(scale) {
            AppTheme {
                OnAirDock(
                    title = TITLE,
                    line = if (loading) LOADING else LINE,
                    labels = labels,
                    onOpen = { pressed += TITLE },
                    onStop = { pressed += STOP },
                    loading = loading,
                    reducedMotion = true,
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
    fun the_words_and_stop_at_the_end_are_whole_targets_that_share_with_none_at_every_text_size() {
        show()
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            val screen = compose.onRoot().place()
            val words = compose.onNodeWithText(TITLE).place()
            val stop = compose.onNodeWithContentDescription(STOP).place()
            listOf(words, stop).forEach { target ->
                assertTrue(target.width >= WHOLE && target.height >= WHOLE, "at $size a target is $target")
                assertTrue(target.left >= screen.left && target.right <= screen.right, "at $size $target leaves")
            }
            // Arabic: from the right, the words, then stop at the end.
            assertTrue(words.left >= stop.right, "at $size the words run under the stop: $words $stop")
        }
    }

    @Test
    fun the_words_are_one_button_heard_whole_and_stop_is_the_only_other_control() {
        scale = 2f
        show()
        val words = compose.onNodeWithText(TITLE)
        words.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val heard = words.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
        assertEquals(listOf(TITLE, LINE), heard?.map { it.text }, "the station and its line, uncut")
        // A radio has no pause, no play in its dock, no close of its own and no next.
        listOf("شغّل", "أوقف", "أغلق المشغّل", "الآية التالية").forEach {
            compose.onAllNodesWithContentDescription(it).assertCountEquals(0)
        }
        compose.onNodeWithContentDescription(STOP)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun each_of_the_two_does_its_own_thing() {
        show()
        compose.onNodeWithContentDescription(STOP).performClick()
        compose.onNodeWithText(TITLE).performClick()
        assertEquals(listOf(STOP, TITLE), pressed)
    }

    @Test
    fun while_the_sound_is_fetched_stop_is_still_the_stop_and_says_that_it_loads() {
        loading = true
        show()
        compose.onNodeWithContentDescription(STOP)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, LOADING))
            .performClick()
        assertEquals(listOf(STOP), pressed)
    }

    @Test
    fun it_stands_in_the_same_frame_as_the_recitations_dock() {
        val dock = DockLabels(play = "شغّل", pause = "أوقف", close = "أغلق المشغّل", loading = LOADING)
        compose.setContent {
            AppTheme {
                Column {
                    OnAirDock(TITLE, LINE, labels, onOpen = {}, onStop = {}, reducedMotion = true)
                    Dock("البقرة ، الآية ١٥٢", true, dock, {}, {}, {}, line = "علي جابر ، تلاوة")
                }
            }
        }
        val radio = compose.onNodeWithText(TITLE).place()
        val recitation = compose.onNodeWithText("البقرة ، الآية ١٥٢").place()
        assertEquals(radio.height, recitation.height, HAIR, "the two docks' words are as tall as each other")
        // The round button stands as far from the dock's end as the other dock's does from its start.
        val stop = compose.onNodeWithContentDescription(STOP).place()
        val play = compose.onNodeWithContentDescription("أوقف").place()
        val screen = compose.onRoot().place()
        assertEquals(screen.right - play.right, stop.left - screen.left, HAIR)
        assertEquals(play.width, stop.width, HAIR)
    }

    private companion object {
        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val WHOLE = 48f - 0.01f
        const val HAIR = 0.5f

        const val TITLE = "علي جابر"

        /** The line with one of the longest names there are. */
        const val LINE = "على الهواء ، الآن: سورة المؤمنون"
        const val STOP = "أوقف الإذاعة"
        const val LOADING = "يُحمَّل الصوت"
    }
}
