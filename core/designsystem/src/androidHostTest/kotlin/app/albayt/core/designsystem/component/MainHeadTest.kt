package app.albayt.core.designsystem.component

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
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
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
 * The head of the main page (design v10 H1), laid out for real and read from the semantics tree. The moon, the
 * app's name and the line under it are one target that opens the Moon page (owner, 25 December 2026): a press on
 * any of the three opens it, a screen reader is told one thing for them, and the way to the account keeps a target
 * of its own that shares no room with it, on the narrowest phone and at the largest text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class MainHeadTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()

    /** The text size the head is shown at: changed, the same head is laid out again. */
    private var scale by mutableFloatStateOf(1f)
    private var moonKnown by mutableStateOf(true)
    private var signedIn by mutableStateOf(false)

    private fun show() = compose.setContent {
        Scaled(scale) {
            AppTheme {
                MainHead(
                    title = NAME,
                    moon = HeadMoon(0.97f, waxing = false, label = SPOKEN, onClick = { pressed += MOON })
                        .takeIf { moonKnown },
                    account = if (signedIn) {
                        HeadAccount.Initials("س", ACCOUNT) { pressed += ACCOUNT }
                    } else {
                        HeadAccount.SignIn(ACCOUNT) { pressed += ACCOUNT }
                    },
                    line = NIGHT,
                )
            }
        }
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun SemanticsNodeInteraction.place(): Rect =
        getBoundsInRoot().let { Rect(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    /**
     * Where a press reaches the node, in dp: a visitor's chip is drawn 32 high and is pressed over 48, as every chip.
     */
    private fun SemanticsNodeInteraction.touched(): Rect {
        val node = fetchSemanticsNode()
        val pixels = node.layoutInfo.density.density
        val touch = node.touchBoundsInRoot
        return Rect(touch.left / pixels, touch.top / pixels, touch.right / pixels, touch.bottom / pixels)
    }

    private fun head() = compose.onNodeWithContentDescription(SPOKEN)

    /** Signed in, the account is the person's initials and says «حسابي» aloud; a visitor's is a chip that reads it. */
    private fun account() =
        if (signedIn) compose.onNodeWithContentDescription(ACCOUNT) else compose.onNodeWithText(ACCOUNT)

    @Test
    fun the_moon_the_name_and_the_line_are_one_target_and_a_press_on_any_of_them_opens_the_moon() {
        show()
        val head = head().place()
        // The name and the line are inside the one target, and neither is a stop of its own.
        val name = compose.onNodeWithText(NAME, useUnmergedTree = true)
        val night = compose.onNodeWithText(NIGHT, useUnmergedTree = true)
        listOf(name, night).forEach { part ->
            val place = part.place()
            assertTrue(head.contains(place.center), "$place is inside the head's target $head")
        }
        compose.onAllNodes(hasClickAction()).assertCountEquals(2) // the head, and the way to the account

        name.performClick()
        night.performClick()
        // The moon stands at the start of the target, which in Arabic is its right: 24 in from that edge.
        head().performTouchInput { click(centerRight.copy(x = centerRight.x - MOON_MIDDLE * density)) }
        assertEquals(listOf(MOON, MOON, MOON), pressed)
    }

    @Test
    fun a_screen_reader_is_told_one_thing_for_the_three_and_that_it_is_a_button() {
        show()
        val said = head().fetchSemanticsNode().config
        assertEquals(listOf(SPOKEN), said.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(Role.Button, said.getOrNull(SemanticsProperties.Role))
        // What is seen is still there to be found: the name and the line belong to the same stop.
        assertEquals(listOf(NAME, NIGHT), said.getOrNull(SemanticsProperties.Text)?.map { it.text })
        assertTrue(SemanticsProperties.Heading in said, "the app's name is still the page's heading")
    }

    @Test
    fun the_head_and_the_account_are_whole_targets_that_share_no_room_at_every_text_size() {
        show()
        listOf(false, true).forEach { initials ->
            signedIn = initials
            listOf(1f, 1.3f, 2f).forEach { size ->
                scale = size
                compose.waitForIdle()
                val screen = compose.onRoot().place()
                val head = head().touched()
                val account = account().touched()
                listOf(head, account).forEach { target ->
                    assertTrue(target.width >= WHOLE && target.height >= WHOLE, "at $size a target is $target")
                    assertTrue(target.left >= screen.left && target.right <= screen.right, "at $size $target leaves")
                }
                // Arabic: the head from the right, then 8, then the account at the end.
                assertEquals(GAP, head.left - account.right, HAIR, "at $size: $head $account")
            }
        }
    }

    @Test
    fun the_account_keeps_its_own_press() {
        show()
        account().performClick()
        assertEquals(listOf(ACCOUNT), pressed)
        signedIn = true
        compose.waitForIdle()
        account().performClick()
        assertEquals(listOf(ACCOUNT, ACCOUNT), pressed)
    }

    @Test
    fun until_the_moon_is_known_the_head_opens_nothing_and_the_name_is_the_heading() {
        moonKnown = false
        show()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1) // the way to the account alone
        val name = compose.onNodeWithText(NAME)
        assertTrue(SemanticsProperties.Heading in name.fetchSemanticsNode().config)
        name.performClick()
        assertEquals(emptyList(), pressed)
        // Nothing moves when the moon arrives: the name stands where it stood.
        val before = name.place()
        moonKnown = true
        compose.waitForIdle()
        assertEquals(before, compose.onNodeWithText(NAME, useUnmergedTree = true).place())
    }

    private companion object {
        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val WHOLE = 48f - 0.01f
        const val GAP = 8f
        const val HAIR = 0.34f

        /** The middle of the moon's own 48, from the start of the target. */
        const val MOON_MIDDLE = 24f

        const val NAME = "البيت"
        const val NIGHT = "الليلة ١٦ من ذو الحجة"
        const val SPOKEN = "البيت ، القمر: أحدب متناقص ، الليلة ١٦ من ذو الحجة ، افتح صفحة القمر"
        const val ACCOUNT = "حسابي"
        const val MOON = "القمر"
    }
}
