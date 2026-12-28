package app.albayt.feature.live

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import app.albayt.core.live.Ayah
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Reported
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.PageFont
import app.albayt.feature.live.LiveSaid.Pressed
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What whoever runs a live has besides the stage and the nudge (design v10 M3 by hand, M7, M8; docs/specs/screens/
 * live.md, "Going to an ayah", "The reports", "The reciter is away"), laid out for real, and read and pressed as a
 * finger and a screen reader do. What comes of each press is [GoToAyahTest]'s, [OwnReportsTest]'s and [OwnEndTest]'s.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Suppress("TooManyFunctions") // one test for each thing the three sheets show
class ToolsSheetsScreenTest : ToolsScreenCheck() {

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private val field get() = compose.onNode(hasSetTextAction())

    /** A button of the sheet that is open, where the page under it has one of the same name. */
    private fun inSheet(words: String) =
        compose.onAllNodes((hasText(words) or hasContentDescription(words)) and button).onLast()

    private fun reads(words: String) = compose.onNode(hasText(words)).assertExists()

    private fun top(it: SemanticsNodeInteraction) = it.getBoundsInRoot().top

    // The row under the wheel (M1).

    @Test
    fun the_row_has_the_way_to_an_ayah_and_the_flag_only_while_something_waits() {
        show()
        assertEquals<ToolIntent>(GoToIntent.Open, does(GO_TO))
        gone("البلاغات")
        assertTrue(named(GO_TO).getBoundsInRoot().right > named(BACK).getBoundsInRoot().right, "it is at the start")

        show(TOOLS.copy(reports = REPORTS))
        assertEquals<ToolIntent>(ReportsIntent.Open, does(FLAG))
        val flag = named(FLAG).getBoundsInRoot()
        assertTrue(flag.right < named(GO_TO).getBoundsInRoot().left && flag.left > named(BACK).getBoundsInRoot().right)

        show(TOOLS.copy(reports = REPORTS), returning = true)
        listOf(GO_TO, FLAG).forEach { named(it).assertIsNotEnabled() }
        show(tools = null)
        gone(GO_TO)
    }

    /** It comes by itself, at any moment: whatever a finger is on its way to stays where it is. */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h740dp-xxhdpi")
    fun a_report_that_comes_moves_no_other_button() {
        for (scale in SCALES) {
            textScale = scale
            show()
            val others = listOf(GO_TO, BACK, ON, ASK, STAGE_NAME, NUDGE)
            val before = others.map { named(it).getBoundsInRoot() }
            show(TOOLS.copy(reports = REPORTS))
            assertEquals(before, others.map { named(it).getBoundsInRoot() }, "at $scale")
            val flag = named(FLAG).getBoundsInRoot()
            assertTrue(flag.left >= 0.dp && flag.right <= 320.dp && flag.bottom <= 740.dp, "at $scale: $flag")
        }
    }

    /** On its side all of it is one line: the flag takes its room from the nudge, the wide one. */
    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-land-xxhdpi")
    fun nor_on_a_phone_on_its_side_where_everything_is_in_one_line() {
        for (scale in SCALES) {
            textScale = scale
            show()
            val others = listOf(GO_TO, BACK, ON, STAGE_NAME)
            val before = others.map { named(it).getBoundsInRoot() }
            val nudge = named(NUDGE).getBoundsInRoot()
            show(TOOLS.copy(reports = REPORTS))
            assertEquals(before, others.map { named(it).getBoundsInRoot() }, "at $scale")
            assertEquals(nudge.right, named(NUDGE).getBoundsInRoot().right, "at $scale: it begins where it began")
            val hand = named(STAGE_NAME).getBoundsInRoot()
            for (words in listOf(GO_TO, FLAG, NUDGE)) {
                val at = named(words).getBoundsInRoot()
                val middle = (at.top + at.bottom) / 2
                assertTrue(middle > hand.top && middle < hand.bottom, "$words in the hand's own line at $scale")
                assertTrue(at.left >= 0.dp && at.right <= 640.dp, "$words at $scale: $at")
            }
        }
    }

    // M3, by hand.

    private fun goesTo(sheet: GoToSheet, returning: Boolean = false, tools: ToolsAre = TOOLS) =
        show(tools.copy(goTo = sheet, place = LiveSamples.verses[1]), returning = returning)

    @Test
    fun it_opens_with_its_field_in_use_and_the_two_steps_of_the_row_it_covers() {
        goesTo(GoToSheet())
        compose.onNode(hasText(GO_TO) and heading).assertExists()
        field.assertIsFocused()
        reads("الموضع الآن: البقرة ١٤٣")
        assertEquals(ToolIntent.Back, (press(inSheet(BACK)) as LiveIntent.Tool).does)
        assertEquals(ToolIntent.On, (press(inSheet(ON)) as LiveIntent.Tool).does)
        compose.onAllNodes(hasContentDescription(ON)).assertCountEquals(2)
        gone(GO)
        asked.clear()
        field.performTextInput("١٥٣")
        assertEquals(listOf<LiveIntent>(LiveIntent.Tool(GoToIntent.Type("١٥٣"))), asked.toList())

        goesTo(GoToSheet(), tools = TOOLS.copy(goesOn = false))
        inSheet(ON).assertIsNotEnabled()
        // The keyboard's own button puts it away, and moves nothing.
        asked.clear()
        field.performImeAction()
        assertEquals(emptyList(), asked.toList())
    }

    @Test
    fun the_ayah_that_is_named_is_read_whole_and_one_button_takes_the_live_to_it() {
        goesTo(GoToSheet("١٤٤", NAMED))
        val ayah = verseSaid(LiveSamples.verses[2], AppFormatter(AppLanguage.Arabic))
        compose.onNode(hasContentDescription(ayah)).assertIsDisplayed()
        assertEquals<ToolIntent>(GoToIntent.Go(Ayah(2, 144)), does(GO))
        compose.onAllNodes(hasContentDescription(ON)).assertCountEquals(1)
        gone("الموضع الآن")

        goesTo(GoToSheet("١٤٤", NAMED, going = true))
        named(GO).assertIsNotEnabled()
        goesTo(GoToSheet("١٤٤", NAMED), returning = true)
        named(GO).assertIsNotEnabled()

        // The live is at it: that is said with it, and there is nothing to press.
        goesTo(GoToSheet("١٤٤", NAMED.copy(isThere = true)))
        compose.onNode(hasContentDescription("الموضع هنا الآن ، $ayah")).assertIsDisplayed()
        gone(GO)
    }

    @Test
    fun what_names_no_ayah_is_said_and_what_is_still_read_is_not() {
        goesTo(GoToSheet("البقرة ٣٠٠", Named.Nothing))
        reads("لم نجد موضعًا بهذا الاسم.")
        gone(GO)
        goesTo(GoToSheet("البق", Named.NotYet))
        gone("لم نجد موضعًا بهذا الاسم.")
        gone(GO)
        goesTo(GoToSheet("١٤٤", Named.Unreadable(SERVICE)))
        reads("الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        gone(GO)
    }

    @Test
    fun why_the_live_did_not_get_there_is_said_over_the_button_that_goes_again() {
        goesTo(GoToSheet("١٤٤", NAMED, problem = SERVICE))
        val line = compose.onNodeWithText("تعذّر نقل الموضع ، الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        assertTrue(line.getBoundsInRoot().bottom <= top(named(GO)))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and hasText("تعذّر", true))
            .assertExists()
        assertEquals<ToolIntent>(GoToIntent.Go(Ayah(2, 144)), does(GO))
    }

    @Test
    fun over_the_keyboard_the_field_the_ayah_and_the_button_are_in_sight_together() {
        goesTo(GoToSheet("١٤٤", NAMED))
        keyboard(height = 336f)
        val keys = 844.dp - 336.dp
        val button = named(GO).getBoundsInRoot()
        assertTrue(button.bottom <= keys, "the button at $button, over the keyboard at $keys")
        assertTrue(top(field) >= 0.dp && field.getBoundsInRoot().bottom < button.top)
        val ayah = compose.onNode(hasContentDescription(verseSaid(LiveSamples.verses[2], ARABIC))).getBoundsInRoot()
        assertTrue(ayah.top + 100.dp <= button.top, "its head and its first line: $ayah, over $button")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_the_ayah_is_read_and_the_button_is_reached() {
        textScale = 2f
        goesTo(GoToSheet("١٤٤", NAMED))
        val button = named(GO).getBoundsInRoot()
        assertTrue(button.left >= 0.dp && button.right <= 320.dp && button.bottom <= 640.dp, "$button")
        val ayah = compose.onNode(hasContentDescription(verseSaid(LiveSamples.verses[2], ARABIC))).getBoundsInRoot()
        assertTrue(ayah.top + 120.dp <= button.top, "its head and its first line: $ayah, over $button")
        goesTo(GoToSheet())
        for (words in listOf(BACK, ON)) {
            val at = inSheet(words).performScrollTo().getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom <= 640.dp, "$words: $at")
        }
    }

    // M7.

    private fun reported(
        reports: List<ReportIs> = REPORTS,
        removing: ReportIs? = null,
        returning: Boolean = false,
    ) = show(TOOLS.copy(reports = reports, reportsSheet = ReportsSheet(removing)), returning = returning)

    @Test
    fun each_report_says_who_and_what_and_how_many_and_has_its_acts() {
        reported()
        compose.onNode(hasText("البلاغات") and heading).assertExists()
        compose.onNode(hasContentDescription("كريم ، ٣ بلاغات ، مخفية ، تابعوا قناتي ، فيها كل جديد.")).assertExists()
        compose.onNode(hasContentDescription("رامي ، بلاغ واحد ، عن الشخص")).assertExists()
        val (message, person) = REPORTS.map { it.about }
        for ((words, act) in listOf(
            "أبقِها" to ReportAct.Keep,
            "احذف" to ReportAct.Delete,
            "أوقف الكتابة" to ReportAct.StopWriting,
            "أخرِج" to ReportAct.Remove,
        )) {
            assertEquals<ToolIntent>(ReportsIntent.Judge(message, act), does("$words: \u2068كريم\u2069"))
        }
        assertEquals<ToolIntent>(ReportsIntent.Judge(person, ReportAct.Keep), does("لا شيء: \u2068رامي\u2069"))
        gone("احذف: \u2068رامي\u2069")
        gone("أبقِها: \u2068رامي\u2069")
    }

    @Test
    fun a_row_on_its_way_and_a_phone_that_returns_take_no_press() {
        reported(listOf(REPORTS[0].copy(busy = true), REPORTS[1]))
        named("احذف: \u2068كريم\u2069").assertIsNotEnabled()
        does("لا شيء: \u2068رامي\u2069")
        reported(returning = true)
        listOf("احذف: \u2068كريم\u2069", "لا شيء: \u2068رامي\u2069").forEach { named(it).assertIsNotEnabled() }
    }

    @Test
    fun removing_is_asked_once_more_and_says_who_and_what_comes_of_it() {
        reported(removing = REPORTS[0])
        compose.onNode(hasText("إخراج من البث؟") and heading).assertExists()
        reads("كريم ، لا عودة إلى هذا البث حتى ينتهي.")
        gone("احذف: \u2068كريم\u2069")
        assertEquals<ToolIntent>(ReportsIntent.Judge(REPORTS[0].about, ReportAct.Remove), does("أخرِج"))
        assertEquals<ToolIntent>(ReportsIntent.DoNotRemove, does("تراجع"))
    }

    @Test
    fun with_the_last_one_answered_the_sheet_says_that_nothing_waits() {
        reported(reports = emptyList())
        reads("لا بلاغات الآن.")
        gone(FLAG)
    }

    /** One line, over the sheet that stands in front: what a press in it did, or did not. */
    @Test
    fun what_is_said_of_a_press_in_a_sheet_is_over_it_and_never_behind() {
        val open = TOOLS.copy(reports = REPORTS, reportsSheet = ReportsSheet(), place = LiveSamples.verses[1])
        val done = LiveSaid.InChat(ChatSaid.Done(ChatAct.StopWriting, REPORTS[0].by))
        for ((said, words) in listOf(
            LiveSaid.NotDone(Pressed.AboutAReport, SERVICE) to "تعذّر ذلك",
            done to "أُوقفت الكتابة حتى نهاية البث",
        )) {
            show(open, said = said)
            val line = compose.onNodeWithText(words, substring = true).getBoundsInRoot()
            val sheet = compose.onNode(hasText("البلاغات") and heading).getBoundsInRoot()
            assertTrue(line.top >= 0.dp && line.bottom <= sheet.top, "$words: $line over $sheet")
        }
        val away = TOOLS.copy(away = AwayIs(ending = true))
        val notEnded = LiveSaid.NotDone(Pressed.EndTheLive, SERVICE)
        show(away, LiveSamples.wheel(1, fixed = FixedWhy.LastRecited), Phase.ReciterAway, said = notEnded)
        val line = compose.onNodeWithText("تعذّر إنهاء البث", substring = true).getBoundsInRoot()
        assertTrue(line.bottom <= top(compose.onNode(hasText("أنهِ البث؟") and heading)), "$line")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_every_act_of_a_report_is_reached() {
        textScale = 2f
        reported()
        for (words in listOf("أبقِها: \u2068كريم\u2069", "أوقف الكتابة: \u2068كريم\u2069", "أخرِج: \u2068رامي\u2069")) {
            val at = named(words).performScrollTo().getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom <= 640.dp, "$words: $at")
        }
    }

    // A break, and M8.

    private fun away(tools: ToolsAre = TOOLS.copy(away = AwayIs()), returning: Boolean = false) =
        show(tools, LiveSamples.wheel(1, fixed = FixedWhy.LastRecited), Phase.ReciterAway, returning = returning)

    private fun switch(words: String) = compose.onNode(hasText(words) and isToggleable())

    @Test
    fun in_a_break_the_flag_has_a_row_over_the_foot_and_the_foot_stays() {
        show(TOOLS, LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break)
        gone("البلاغات")
        val foot = listOf(STAGE_NAME, ASK)
        val before = foot.map { named(it).getBoundsInRoot() }
        show(TOOLS.copy(reports = REPORTS), LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break)
        assertEquals<ToolIntent>(ReportsIntent.Open, does(FLAG))
        assertEquals(before, foot.map { named(it).getBoundsInRoot() })
        assertTrue(named(FLAG).getBoundsInRoot().bottom <= before.first().top)
        gone(GO_TO)
    }

    @Test
    fun while_he_is_away_they_hold_the_chat_and_the_end_and_at_no_other_time() {
        show(place = LiveSamples.wheel(1, fixed = FixedWhy.Chosen), phase = Phase.Break)
        gone("أنهِ البث")
        gone("المحادثة مغلقة")

        away()
        reads("انقطع اتصال القارئ ، ننتظر عودته")
        switch("المحادثة مغلقة").assertIsOff()
        assertEquals<LiveIntent>(LiveIntent.InChat(ChatIntent.Turn(true)), press(switch("المحادثة مغلقة")))
        assertEquals<ToolIntent>(EndIntent.Ask, does("أنهِ البث"))
        assertTrue(named("أنهِ البث").getBoundsInRoot().bottom <= top(named(STAGE_NAME)), "over the foot")

        away(returning = true)
        switch("المحادثة مغلقة").assertIsNotEnabled()
        named("أنهِ البث").assertIsNotEnabled()
    }

    @Test
    fun ending_it_is_asked_once_more_with_what_comes_of_it() {
        away(TOOLS.copy(away = AwayIs(ending = true)))
        compose.onNode(hasText("أنهِ البث؟") and heading).assertExists()
        reads("ينتهي للجميع ، ولا يعود القارئ إليه.")
        assertEquals(EndIntent.End, (press(inSheet("أنهِ البث")) as LiveIntent.Tool).does)
        assertEquals<ToolIntent>(EndIntent.DoNot, does("تراجع"))
        away(TOOLS.copy(away = AwayIs(ending = true, busy = true)))
        inSheet("أنهِ البث").assertIsNotEnabled()
    }

    @Test
    fun with_the_chat_on_they_stand_over_its_field_and_wait_while_somebody_writes() {
        val tools = TOOLS.copy(away = AwayIs(), reports = REPORTS)
        opens(aBreakWith(theChat()).copy(tools = tools))
        switch("المحادثة مفتوحة للجميع").assertIsOn()
        for (words in listOf("أنهِ البث", FLAG)) {
            compose.onAllNodes((hasText(words) or hasContentDescription(words)) and button).assertCountEquals(1)
            assertTrue(named(words).getBoundsInRoot().bottom <= top(field), "$words over the field")
        }
        field.requestFocus()
        keyboard(height = 300f)
        gone("أنهِ البث")
        gone(FLAG)
        field.assertIsFocused()
        keyboard(height = 0f)
        named("أنهِ البث").assertExists()
        field.assertIsFocused()

        // Stopped from writing by another who runs the live, there is no field: they are over the page's own foot.
        opens(aBreakWith(theChat().copy(writing = Writing.Stopped)).copy(tools = tools))
        compose.onAllNodes(hasText("أنهِ البث") and button).assertCountEquals(1)
        assertTrue(named("أنهِ البث").getBoundsInRoot().bottom <= top(named(STAGE_NAME)))
    }

    /** The switch is judged by the longest it comes to say: turned, it is where the finger left it. */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h740dp-xxhdpi")
    fun turning_the_chat_never_moves_its_switch_nor_the_end() {
        val chatOff = "المحادثة مغلقة"
        val chatOn = "المحادثة مفتوحة للجميع"
        for (scale in SCALES) {
            textScale = scale
            val tools = TOOLS.copy(away = AwayIs())
            opens(aBreakWith(theChat()).copy(tools = tools))
            val on = switch(chatOn).getBoundsInRoot()
            val end = named("أنهِ البث").getBoundsInRoot()
            // As it is in the moment after the press: the chat is there until the live says that it closed.
            opens(aBreakWith(theChat().copy(isTurnedOn = false)).copy(tools = tools))
            val off = switch(chatOff).getBoundsInRoot()
            assertEquals(on.right to on.bottom, off.right to off.bottom, "at $scale")
            assertEquals(end, named("أنهِ البث").getBoundsInRoot(), "at $scale")
            assertTrue(on.left >= 0.dp && on.right <= 320.dp && end.left >= 0.dp && end.bottom <= 740.dp, "at $scale")
        }
    }

    private companion object {
        const val GO_TO = "اذهب إلى آية"
        const val GO = "انقل الموضع إلى هذه الآية"
        const val NUDGE = "نكز القارئ"
        const val FLAG = "البلاغات ، ٢"
        val SCALES = listOf(1f, 1.3f, 1.5f, 2f)
        val ARABIC = AppFormatter(AppLanguage.Arabic)
        val NAMED = Named.An(LiveSamples.verses[2], PageFont.Fallback)
        val REPORTS = listOf(
            ReportIs(
                Reported.AMessage(MessageId("7")),
                Writer(PersonId("karim"), "كريم", 4),
                reports = 3,
                words = "تابعوا قناتي ، فيها كل جديد.",
                hidden = true,
                acts = ReportAct.entries,
            ),
            ReportIs(
                Reported.APerson(PersonId("rami")),
                Writer(PersonId("rami"), "رامي", null),
                reports = 1,
                acts = listOf(ReportAct.Keep, ReportAct.StopWriting, ReportAct.Remove),
            ),
        )
    }
}
