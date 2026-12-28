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
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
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
 * The pieces of whoever runs a live (design v10 M1, M2, M5, M7, M8), laid out for real and read as a finger and a
 * screen reader meet them: the row of the place with the flag that comes and goes in it, a line that takes the
 * fullest form that fits, a person of the stage and what was reported of one, each with what may be done about them,
 * what stands over the foot while the reciter is away, and the dark line beside a phone on its side.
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
            val back = ToolAct("السابقة", BACK, does("back").takeIf { !first })
            val on = ToolAct("التالية", ON, does("on"))
            if (inWords) ToolRow(goTo(), back, on) else ToolSteps(back, on, inWords = false)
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

    private fun goTo() = ToolAct("اذهب إلى آية", GO_TO, does("go"))

    /** M1's row at every width and text size: the flag of the reports comes and goes, and no tool moves by it. */
    @Test
    fun the_flag_comes_and_goes_in_the_row_and_nothing_moves_under_a_finger() {
        var waiting by mutableStateOf(0)
        show {
            ToolRow(
                goTo(),
                back = ToolAct("السابقة", BACK, does("back")),
                on = ToolAct("التالية", ON, does("on")),
                reports = ToolAct(if (waiting > 9) "١٢" else "٢", REPORTS, does("reports")).takeIf { waiting > 0 },
            )
        }
        val tools = listOf(GO_TO, BACK, ON)
        for (scale in listOf(1f, 1.3f, 1.5f, 2f)) {
            for (width in listOf(320.dp, 390.dp, 700.dp)) {
                textScale = scale
                room = width
                waiting = 0
                compose.waitForIdle()
                val alone = tools.map { named(it).getBoundsInRoot() }
                compose.onAllNodes(hasContentDescription(REPORTS)).assertCountEquals(0)
                for (many in listOf(2, 12)) {
                    waiting = many
                    compose.waitForIdle()
                    assertEquals(alone, tools.map { named(it).getBoundsInRoot() }, "$many at $scale in $width")
                    val flag = named(REPORTS).getBoundsInRoot()
                    for (at in alone + flag) {
                        val within = at.left >= 0.dp && at.right <= width
                        assertTrue(within, "$at in $width at $scale")
                    }
                }
                pressed.clear()
                (tools + REPORTS).forEach { named(it).performClick() }
                assertEquals(listOf("go", "back", "on", "reports"), pressed)
            }
        }
        // The board's own size has them in one line.
        textScale = 1f
        room = 390.dp
        compose.waitForIdle()
        assertEquals(1, (tools + REPORTS).map { named(it).getBoundsInRoot().top }.distinct().size)
        // What was only measured is not there for a screen reader.
        compose.onAllNodes(hasText("٩٩")).assertCountEquals(0)
    }

    @Test
    fun the_way_to_an_ayah_is_heard_the_same_as_words_and_as_a_glass() {
        var inWords by mutableStateOf(true)
        show { ToolGoTo(goTo(), inWords) }
        for (form in listOf(true, false)) {
            inWords = form
            compose.waitForIdle()
            pressed.clear()
            named(GO_TO).performClick()
            assertEquals(listOf("go"), pressed)
            compose.onAllNodes(hasText("اذهب إلى آية")).assertCountEquals(if (form) 1 else 0)
        }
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
    fun what_was_reported_of_a_person_is_heard_as_one_and_each_act_with_whose_it_is() {
        fun act(label: String, what: String) = ToolAct(label, "$label: عمر", does(what))
        val acts = listOf(
            act("أبقِها", "keep"),
            act("احذف", "delete"),
            act("أوقف الكتابة", "stop"),
            act("أخرِج", "out"),
        )
        show {
            Column {
                ReportRow("عمر", "٣ بلاغات ، مخفية", acts, words = "كلمات الرسالة")
                Divider()
                ReportRow("نور", "بلاغ عن الشخص", listOf(ToolAct("لا شيء", "لا شيء: نور", onPress = null)))
            }
        }
        for (scale in listOf(1f, 1.3f, 2f)) {
            for (width in listOf(288.dp, 358.dp)) {
                textScale = scale
                room = width
                compose.waitForIdle()
                val whole = "عمر ، ٣ بلاغات ، مخفية ، كلمات الرسالة"
                val about = compose.onNode(hasContentDescription(whole)).getBoundsInRoot()
                pressed.clear()
                for (it in acts) {
                    named(it.said).performClick()
                    val at = named(it.said).getBoundsInRoot()
                    assertTrue(at.top >= about.bottom && at.left >= 0.dp && at.right <= width, "${it.said}: $at")
                }
                assertEquals(listOf("keep", "delete", "stop", "out"), pressed, "$scale in $width")
                // A person who was reported without a message has no words of their own to be heard.
                compose.onNode(hasContentDescription("نور ، بلاغ عن الشخص")).assertExists()
                named("لا شيء: نور").assertIsNotEnabled()
            }
        }
    }

    @Test
    fun turning_the_switch_of_a_live_whose_reciter_is_away_moves_nothing() {
        var open by mutableStateOf(true)
        show {
            AwayTools(
                title = if (open) "المحادثة مفتوحة" else "المحادثة مغلقة الآن",
                longest = "المحادثة مغلقة الآن",
                toggle = RowTrailing.Toggle(open, { open = it }, onLabel = "تعمل", offLabel = "متوقفة"),
                end = ToolAct("أنهِ البث", "أنهِ البث للجميع", does("end")),
            )
        }
        val toggle = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        for (scale in listOf(1f, 1.3f, 2f)) {
            for (width in listOf(320.dp, 390.dp, 700.dp)) {
                textScale = scale
                room = width
                open = true
                compose.waitForIdle()
                fun both() = listOf(compose.onNode(toggle), named("أنهِ البث للجميع")).map { it.getBoundsInRoot() }
                val before = both()
                compose.onNode(toggle).performClick()
                compose.waitForIdle()
                assertEquals(false, open)
                assertEquals(before, both(), "$scale in $width")
                for (at in before) assertTrue(at.left >= 0.dp && at.right <= width, "$at in $width at $scale")
            }
        }
        named("أنهِ البث للجميع").performClick()
        assertEquals(listOf("end"), pressed)
    }

    /** While the phone returns to the live its chat is not turned: the switch says so, and a press does nothing. */
    @Test
    fun a_switch_that_cannot_be_turned_now_says_how_it_stands_and_takes_no_press() {
        var inTheLive by mutableStateOf(false)
        show {
            AwayTools(
                title = "المحادثة مفتوحة",
                longest = "المحادثة مغلقة الآن",
                toggle = RowTrailing.Toggle(
                    checked = true,
                    onCheckedChange = { pressed += "turned to $it" },
                    onLabel = "تعمل",
                    offLabel = "متوقفة",
                    enabled = inTheLive,
                ),
                end = ToolAct("أنهِ البث", "أنهِ البث للجميع", does("end").takeIf { inTheLive }),
            )
        }
        val toggle = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        toggle.assertIsNotEnabled().assert(hasStateDescription("تعمل"))
        named("أنهِ البث للجميع").assertIsNotEnabled()
        toggle.performClick()
        named("أنهِ البث للجميع").performClick()
        assertEquals(emptyList(), pressed.toList())
        // One that is off is heard from the whole of its target, and one that is on from its look: the sides are one.
        fun sides() = listOf(toggle, named("أنهِ البث للجميع")).map { it.getBoundsInRoot() }.map { it.left to it.right }
        val off = sides()

        inTheLive = true
        compose.waitForIdle()
        toggle.assertIsEnabled().assert(hasStateDescription("تعمل"))
        assertEquals(off, sides(), "neither has moved")
        toggle.performClick()
        named("أنهِ البث للجميع").performClick()
        assertEquals(listOf("turned to false", "end"), pressed.toList())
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
        const val GO_TO = "انقل الموضع إلى آية تكتبها"
        const val REPORTS = "بلاغان ينتظران"
        const val BACK = "انقل الموضع إلى الآية السابقة"
        const val ON = "انقل الموضع إلى الآية التالية"
    }
}
