package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The reciter's own pieces (design v10 S3, S3b, S4), laid out for real and read from the semantics tree: the bar over
 * his page, whose clock and count say what they are; the foot, whose one button is as large as the board draws it and
 * whose height does not change with the break; the line that he is not heard; and the bar of a pressed ayah that
 * starts nothing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReciterPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private var textScale by mutableStateOf(1f)
    private var act by mutableStateOf(ReciterAct.Pause)
    private var enabled by mutableStateOf(true)
    private var short by mutableStateOf(false)
    private val open = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "ميكروفونك مفتوح")
    private var pressed = 0

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun foot() = compose.setContent {
        AppTheme {
            Scaled {
                ReciterFoot(
                    act = act,
                    label = LABEL,
                    onAct = { pressed++ },
                    microphone = OwnMicrophone(MicrophoneLook.Open, "أغلق الميكروفون", "ميكروفونك مفتوح", {}),
                    modifier = Modifier.testTag(FOOT),
                    caption = "الميكروفونات مغلقة أثناء التلاوة",
                    enabled = enabled,
                    short = short,
                )
            }
        }
    }

    private fun theButton() = compose.onNode(hasContentDescription(LABEL) and button)
    private fun widthOfTheButton() = theButton().getBoundsInRoot().run { right - left }
    private fun heightOfTheFoot() = compose.onNodeWithTag(FOOT).getBoundsInRoot().run { bottom - top }

    @Test
    fun the_foot_has_one_button_said_once_and_is_as_tall_in_a_break_as_while_reciting() {
        foot()
        assertEquals(64.dp, widthOfTheButton(), "S3's pause")
        // Its words are drawn beside it and said by the button alone.
        compose.onAllNodes(hasText(LABEL)).assertCountEquals(0)
        // His microphone is a second button, which says how it is as its state and what a press does as its name.
        compose.onNode(hasContentDescription("أغلق الميكروفون") and button and open).assertExists()
        theButton().performClick()
        assertEquals(1, pressed)
        val reciting = heightOfTheFoot()

        act = ReciterAct.Play
        compose.waitForIdle()
        assertEquals(52.dp, widthOfTheButton(), "S4's play")
        assertEquals(reciting, heightOfTheFoot(), "so the page over it does not move")

        enabled = false
        compose.waitForIdle()
        theButton().assertIsNotEnabled()

        // On a short screen the pause is as small as the play, and the caption is not drawn.
        act = ReciterAct.Pause
        short = true
        compose.waitForIdle()
        assertEquals(52.dp, widthOfTheButton())
        assertTrue(heightOfTheFoot() < reciting)
        compose.onAllNodes(hasText("الميكروفونات مغلقة أثناء التلاوة")).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun the_bar_says_what_its_clock_and_its_count_are_and_keeps_its_way_to_the_end_on_the_narrowest_phone() {
        textScale = 2f
        compose.setContent {
            AppTheme {
                Scaled {
                    ReciterTopBar(
                        pill = { OnAirPill("مباشر ، استراحة", still = true) },
                        pills = listOf("مباشر ، تلاوة", "مباشر ، استراحة"),
                        clock = BarFact("٠١:١٢:٤٠", "مدة البث: ٧٢ دقيقة"),
                        listeners = BarFact("١٬٤٢٠", "١٬٤٢٠ يستمعون", AppIcon.Listeners),
                        chat = BarChat(CHAT, "مفتوحة للجميع", isOpen = false, hasNew = true) { pressed += 10 },
                        more = TopBarBack(END) { pressed++ },
                    )
                }
            }
        }
        listOf("مدة البث: ٧٢ دقيقة", "١٬٤٢٠ يستمعون").forEach { said ->
            val at = compose.onNode(hasContentDescription(said)).getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp, "«$said» is off the screen: $at")
        }
        compose.onAllNodes(hasText("٠١:١٢:٤٠")).assertCountEquals(0)
        val end = compose.onNode(hasContentDescription(END) and button)
        val at = end.getBoundsInRoot()
        assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.right - at.left >= 48.dp, "the ⋯ is a whole target: $at")
        end.performClick()
        assertEquals(1, pressed)
        val chat = compose.onNode(hasContentDescription(CHAT) and button)
        val beside = chat.getBoundsInRoot()
        assertTrue(beside.right - beside.left >= 48.dp && beside.right <= 320.dp, "the chat's too: $beside")
        assertTrue(beside.left >= at.right, "neither stands on the other: $beside, $at")
        chat.performClick()
        assertEquals(11, pressed)
    }

    @Test
    fun the_line_that_he_is_not_heard_is_said_over_anything_else_with_its_one_act() {
        var with by mutableStateOf<LiveAct?>(LiveAct("افتح الميكروفون", { pressed++ }))
        compose.setContent { AppTheme { NotHeardNotice(LINE, act = with) } }
        val assertive = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)
        compose.onNode(assertive).assertExists()
        compose.onNode(hasText(LINE)).assertExists()
        compose.onNode(hasText("افتح الميكروفون") and button).performClick()
        assertEquals(1, pressed)
        with = null
        compose.waitForIdle()
        compose.onAllNodes(button).assertCountEquals(0)
    }

    @Test
    fun the_foot_of_nobody_hears_you_says_it_as_one_thing_and_has_both_its_acts() {
        textScale = 1f
        compose.setContent {
            AppTheme {
                Scaled {
                    UnheardFoot(
                        "لا يسمعك أحد",
                        "الهاتف لا يسمح بالميكروفون.",
                        act = LiveAct("اسمح", { pressed += 1 }),
                        other = LiveAct(LABEL, { pressed += 10 }),
                    )
                }
            }
        }
        val assertive = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)
        compose.onNode(assertive and hasText("لا يسمعك أحد") and hasText("الهاتف لا يسمح بالميكروفون.")).assertExists()
        for (scale in listOf(1f, 1.3f, 2f)) {
            textScale = scale
            compose.waitForIdle()
            pressed = 0
            listOf("اسمح", LABEL).forEach { compose.onNode(hasText(it) and button).performClick() }
            assertEquals(11, pressed, "at ${scale}x")
        }
    }

    @Test
    fun a_pressed_ayahs_bar_that_starts_nothing_has_its_acts_alone() {
        compose.setContent {
            AppTheme {
                AyahBar(
                    play = null,
                    actions = listOf(
                        AyahBarAction(AppIcon.Watch, "اعرضها") {},
                        AyahBarAction(AppIcon.Here, "أنا هنا") {},
                    ),
                )
            }
        }
        compose.onAllNodes(button).assertCountEquals(2)
        listOf("اعرضها", "أنا هنا").forEach { compose.onNode(hasText(it) and button).assertExists() }
    }

    private companion object {
        const val FOOT = "foot"
        const val LABEL = "أوقف للاستراحة"
        const val END = "أنهِ البث"
        const val CHAT = "المحادثة"
        const val LINE = "أُغلق ميكروفونك ، فلا يسمعك أحد."
    }
}
