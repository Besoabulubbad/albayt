package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
 * The pieces of whoever runs a live (design v10 M1, M2, M5), laid out for real and read as a finger and a screen reader
 * meet them: the two steps of the place, a line that takes the fullest form that fits, a person of the stage with what
 * may be done about them, and the dark line beside a phone on its side.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w800dp-h844dp-xxhdpi")
class ToolsPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private var textScale by mutableStateOf(1f)
    private var room by mutableStateOf(390.dp)
    private val pressed = mutableListOf<String>()

    private fun does(what: String): () -> Unit = { pressed += what }

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
            AppTheme { Column(Modifier.width(room)) { content() } }
        }
    }

    private fun named(words: String) = compose.onNode(hasContentDescription(words) and button)

    @Test
    fun each_step_says_what_it_moves_and_with_nowhere_to_go_that_it_is_off() {
        var first by mutableStateOf(false)
        var inWords by mutableStateOf(true)
        show {
            val back = ToolStep("السابقة", BACK, does("back").takeIf { !first })
            val on = ToolStep("التالية", ON, does("on"))
            if (inWords) ToolRow(back, on) else ToolSteps(back, on, inWords = false)
        }
        for (form in listOf(true, false)) {
            inWords = form
            first = false
            compose.waitForIdle()
            pressed.clear()
            named(BACK).performClick()
            named(ON).performClick()
            assertEquals(listOf("back", "on"), pressed)
            for (step in listOf(BACK, ON)) {
                val at = named(step).fetchSemanticsNode().touchBoundsInRoot
                val whole = with(compose.density) { 48.dp.toPx() }
                assertTrue(at.width >= whole && at.height >= whole, "$step is a whole target: $at")
            }
            assertTrue(named(BACK).getBoundsInRoot().left > named(ON).getBoundsInRoot().left, "back is before on")
            first = true
            compose.waitForIdle()
            named(BACK).assertIsNotEnabled()
            compose.onAllNodes(hasContentDescription(BACK) and hasClickAction()).assertCountEquals(0)
        }
        // As arrows they are heard by their names alone: there are no words to be seen.
        compose.onAllNodes(hasText("السابقة")).assertCountEquals(0)
    }

    @Test
    fun a_line_takes_the_fullest_form_that_fits_and_a_word_that_changes_never_changes_it() {
        var word by mutableStateOf("قصيرة")
        room = 700.dp
        show {
            FirstThatFits(forms = 3) { nth, atItsWidest ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (nth == 0) Button("كل ما في السطر", does("all"))
                    if (nth < 2) Button("بعضه", does("some"))
                    Button(if (atItsWidest) "أطول ما قد يصير إليه" else word, does("word"), Modifier.weight(1f))
                }
            }
        }
        fun forms() = listOf("كل ما في السطر", "بعضه", word).filter {
            compose.onAllNodes(hasText(it) and button).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("كل ما في السطر", "بعضه", "قصيرة"), forms())
        val all = forms().map { compose.onNode(hasText(it) and button).getBoundsInRoot() }
        val across = all.maxOf { it.right.value } - all.minOf { it.left.value }
        assertEquals(700f, across, 1f, "it has the whole room")
        // What was only measured is not there for a screen reader, nor for a finger.
        compose.onAllNodes(hasText("أطول ما قد يصير إليه")).assertCountEquals(0)

        room = 330.dp
        compose.waitForIdle()
        assertEquals(listOf("بعضه", "قصيرة"), forms())
        // Its longest word would fit in this form as well: so the word comes and goes and nothing moves.
        val beside = compose.onNodeWithText("بعضه").getBoundsInRoot()
        word = "أطول ما قد يصير إليه"
        compose.waitForIdle()
        assertEquals(listOf("بعضه", "أطول ما قد يصير إليه"), forms())
        assertEquals(beside, compose.onNodeWithText("بعضه").getBoundsInRoot())

        word = "قصيرة"
        room = 150.dp
        compose.waitForIdle()
        assertEquals(listOf("قصيرة"), forms(), "the last is there in any room")
    }

    @Test
    fun a_person_of_the_stage_is_heard_as_one_and_each_act_with_whose_it_is() {
        show {
            RowList {
                StageRow("أحمد", "الميكروفون مفتوح", role = PersonRole.Reciter)
                StageRow(
                    "سارة",
                    "يتحدث الآن",
                    voice = PersonVoice.Heard { 0.5f },
                    mute = RequestAnswer("اكتم", "اكتم الميكروفون: سارة", does("mute")),
                    takeDown = RequestAnswer("أنزِل", "أنزِل عن المنصة: سارة", does("down")),
                    open = LiveAct("ما يمكن فعله", does("open")),
                )
                StageRow(
                    "عمر",
                    "الميكروفون مغلق",
                    takeDown = RequestAnswer("أنزِل", "أنزِل عن المنصة: عمر", onClick = null),
                    open = LiveAct("ما يمكن فعله", does("open")),
                )
            }
        }
        for (scale in listOf(1f, 1.3f, 2f)) {
            textScale = scale
            compose.waitForIdle()
            pressed.clear()
            named("اكتم الميكروفون: سارة").performClick()
            named("أنزِل عن المنصة: سارة").performClick()
            val sara = compose.onNode(hasText("سارة") and button)
            sara.performClick()
            assertEquals(listOf("mute", "down", "open"), pressed, "$scale")
            val label = sara.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label
            assertEquals("ما يمكن فعله", label)
            named("أنزِل عن المنصة: عمر").assertIsNotEnabled()
            // Nothing is done about the reciter: his row is read, and pressed by nobody.
            compose.onNode(hasText("أحمد")).assertExists()
            compose.onAllNodes(hasText("أحمد") and hasClickAction()).assertCountEquals(0)
            // From 130% the acts go under the name.
            val under = named("اكتم الميكروفون: سارة").getBoundsInRoot().top >= sara.getBoundsInRoot().bottom
            assertEquals(scale >= 1.3f, under, "$scale")
        }
    }

    @Test
    fun the_dark_lines_act_goes_under_at_large_text_and_stays_beside_where_there_is_the_width() {
        show { Toast("نُكز القارئ عند الآية ١٤٣.", icon = AppIcon.Nudge, action = "تراجع", onAction = does("back")) }
        fun isUnder(): Boolean {
            val words = compose.onNodeWithText("نُكز القارئ عند الآية ١٤٣.").getBoundsInRoot()
            return compose.onNode(hasText("تراجع") and button).getBoundsInRoot().top >= words.bottom
        }
        for ((scale, width, under) in listOf(
            Triple(1f, 390.dp, false),
            Triple(1.3f, 390.dp, false),
            Triple(1.5f, 390.dp, true),
            Triple(2f, 390.dp, true),
            Triple(2f, 520.dp, false),
        )) {
            textScale = scale
            room = width
            compose.waitForIdle()
            assertEquals(under, isUnder(), "$scale in $width")
        }
        compose.onNode(hasText("تراجع") and button).performClick()
        assertEquals(listOf("back"), pressed)
    }

    private companion object {
        const val BACK = "انقل الموضع إلى الآية السابقة"
        const val ON = "انقل الموضع إلى الآية التالية"
    }
}
