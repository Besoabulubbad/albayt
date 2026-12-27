package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.EndReason
import app.albayt.core.live.Refusal
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * The reciter's page of his live (design v10 S2, S3, S3b, S4, S7; docs/specs/screens/live.md, "The reciter's page"),
 * laid out for real and read and pressed as a screen reader and a finger do: the check in each answer of the phone,
 * the page while he recites and in a break, every reason he is not heard with what can be done, the end, and
 * whatever is said in the live's place. The page under it is the Mushaf's page 22.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@Suppress("TooManyFunctions") // one test for each state of the page
class ReciteScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val asked = mutableListOf<ReciteIntent>()
    private var phoneAsked = mutableListOf<String>()

    private var state by mutableStateOf(ReciteUiState())
    private var microphone by mutableStateOf(MicrophoneLeave.Allowed)

    private fun show(first: ReciteUiState, textScale: Float = 1f) {
        state = first
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Scaled(textScale) {
                    ReciteScreen(
                        state,
                        microphone,
                        PhoneAsks({ phoneAsked += "microphone" }, { phoneAsked += "network" }),
                        { asked += it },
                        still = true,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun live(live: RecitedLive, sheet: LeavingSheet? = null, pressed: AyahKey? = null) = ReciteUiState(
        title = TITLE,
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(ScreenState.Content(LiveSamples.page22)).copy(pressed = pressed),
        sheet = sheet,
    )

    private fun shows(words: String): Boolean =
        compose.onAllNodes(hasText(words) or hasContentDescription(words)).fetchSemanticsNodes().isNotEmpty()

    private fun see(vararg words: String) = words.forEach { assertTrue(shows(it), "«$it» is not on the page") }

    private fun gone(vararg words: String) = words.forEach { assertTrue(!shows(it), "«$it» is on the page") }

    private fun press(words: String) =
        compose.onNode((hasText(words) or hasContentDescription(words)) and button).performClick()

    /** A button that is off stands there with its words, and cannot be pressed. */
    private fun isOff(words: String) {
        see(words)
        compose.onAllNodes(hasText(words) and button and hasClickAction()).assertCountEquals(0)
    }

    // ---- S2

    @Test
    fun the_check_says_what_begins_and_its_button_waits_for_the_microphone() {
        microphone = MicrophoneLeave.NotAsked
        show(ReciteUiState(TITLE, hizb3, RecitePage.Check()))
        see("فحص قبل البث", "تلاوة المساء ، الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢", "الميكروفون", "سماعة")
        see("يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.", "لا يبدأ البث دون الميكروفون.")
        isOff(BEGIN)
        // What would need the tracking or people in the live is not drawn, and neither is a level nobody gives.
        gone("تتبّع الآية", "المشرفون", "تكلّم لترى المستوى")
        press("اسمح")
        assertEquals(listOf("microphone"), phoneAsked)

        microphone = MicrophoneLeave.Refused
        compose.waitForIdle()
        see("لا نستطيع فتح الميكروفون")
        isOff(BEGIN)
        press("افتح الإعدادات")
        assertEquals(2, phoneAsked.size)

        microphone = MicrophoneLeave.Allowed
        compose.waitForIdle()
        see("مسموح به ، ويُفتح حين تبدأ.", "يبدأ بالتلاوة. المحادثة مغلقة حتى تفتحها أنت.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()
        press(BEGIN)
        press("رجوع")
        assertEquals(listOf(ReciteIntent.Begin, ReciteIntent.Back), asked)
    }

    @Test
    fun a_beginning_on_its_way_takes_no_second_press_and_one_that_failed_says_why() {
        show(ReciteUiState(TITLE, hizb3, RecitePage.Check(beginning = true)))
        isOff("جارٍ بدء البث")

        state = state.copy(page = RecitePage.Check(failed = Tried(Problem.of(Cause.Offline))))
        compose.waitForIdle()
        see("تعذّر بدء البث ، لا اتصال الآن.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()

        state = state.copy(page = RecitePage.Check(failed = Tried(null)))
        compose.waitForIdle()
        see("تعذّر بدء البث ، لم يصل رد. جرّب مرة أخرى.")

        state = state.copy(page = RecitePage.Check(failed = Tried(null, voiceAway = true)))
        compose.waitForIdle()
        see("تعذّر بدء البث ، الجهاز الذي يحمل صوت البث لا يعمل الآن. جرّب حين يعود.")
    }

    // ---- S3 and S3b

    @Test
    fun reciting_has_the_state_the_clock_the_listeners_the_page_and_one_button() {
        show(live(reciting()))
        see("مباشر ، تلاوة", "مدة البث: ١٢ دقيقة", "١٬٤٢٠ يستمعون")
        see("سورة البقرة", "الجزء ٢ ، الحزب ٣", "الصفحة ٢٢", "من ٦٠٤", "موضعك عند المستمعين: البقرة ١٤٣")
        see("ميكروفونك مفتوح", "الميكروفونات مغلقة أثناء التلاوة")
        // The chat's chip and the questions' come with the chat and the questions, and tracking is by hand.
        gone("يتبعك تلقائيًا", "المحادثة", "الأسئلة", "الغرفة")
        // The page is read an ayah at a time, by its name and then the words' own letters.
        assertTrue(ayah(142) && ayah(143) && ayah(144) && ayah(145))
        press("أوقف للاستراحة")
        press("أنهِ البث")
        assertEquals(listOf(ReciteIntent.StartBreak, ReciteIntent.AskEnd), asked)
    }

    @Test
    fun before_he_has_said_where_he_is_the_page_tells_him_how() {
        show(live(reciting().copy(place = null)))
        see("اضغط آية ثم «أنا هنا» ليرى المستمعون موضعك.")
    }

    @Test
    fun a_pressed_ayah_has_its_two_acts_beside_it_and_they_go_under_a_sheet() {
        show(live(reciting(), pressed = AyahKey(2, 144)))
        compose.waitUntil { shows("أنا هنا") }
        see("اعرضها")
        press("أنا هنا")
        press("اعرضها")
        assertEquals(listOf(ReciteIntent.HereIAm, ReciteIntent.ShowIt), asked)
        state = state.copy(sheet = LeavingSheet.End)
        compose.waitForIdle()
        gone("أنا هنا")
    }

    @Test
    fun a_press_on_a_word_of_the_page_asks_by_where_it_is() {
        show(live(reciting()))
        // A screen reader's activation of an ayah is a press on its first word.
        compose.onNode(hasContentDescription("البقرة ، الآية ١٤٤", substring = true)).performClick()
        val tapped = asked.filterIsInstance<ReciteIntent.TapWord>().single()
        val line = LiveSamples.page22.page.lines[tapped.line] as MushafLine.Words
        assertEquals(22, tapped.page)
        assertEquals(AyahKey(2, 144), line.words[tapped.word].ayah)
    }

    // ---- Not being heard

    @Test
    fun every_reason_he_is_not_heard_is_said_at_once_with_what_can_be_done() {
        val reasons = listOf(
            Reason(Heard.Joining, "جارٍ وصل الصوت ، ولا يُسمع صوتك بعد."),
            Reason(Heard.NoLeave, "لم يُفتح لك الصوت بعد ، فلا يسمعك أحد.", RETRY),
            Reason(Heard.Cut, "انقطع الاتصال ، فلا يسمعك أحد. نعيد المحاولة."),
            Reason(Heard.MicrophoneClosed, "أُغلق ميكروفونك ، فلا يسمعك أحد.", "افتح الميكروفون"),
            Reason(Heard.OtherPhone, "بثك مفتوح من هاتف آخر لك ، والصوت منه.", "أكمل من هذا الهاتف"),
            Reason(Heard.Stopped, "توقّف صوت البث على هذا الهاتف ، فلا يسمعك أحد.", RETRY),
            Reason(
                Heard.Failed(Problem.of(Cause.Service)),
                "لا يسمعك أحد ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
                RETRY,
            ),
            Reason(Heard.PhoneRefuses, "لا يسمعك أحد. الهاتف لا يسمح بالميكروفون.", "اسمح", asksPhone = "microphone"),
            Reason(
                Heard.NeedsLocalNetwork,
                "لا يسمعك أحد. صوت البث يمر بجهاز على شبكة Wi-Fi هذه ، ويحتاج هاتفك إذنك ليصل إليه.",
                "اسمح",
                asksPhone = "network",
            ),
        )
        microphone = MicrophoneLeave.NotAsked
        show(live(reciting()))
        reasons.forEach { reason ->
            state = live(reciting(reason.heard))
            compose.waitForIdle()
            see(reason.words)
            // It is said by itself the moment it comes, before anything else a screen reader was saying.
            compose.onAllNodes(assertive and (hasText(reason.words) or hasAnyDescendant(hasText(reason.words))))
                .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty(), "«${reason.words}» is not said by itself") }
            gone("ميكروفونك مفتوح")
            if (reason.act == null) return@forEach
            asked.clear()
            phoneAsked.clear()
            press(reason.act)
            if (reason.asksPhone == null) {
                assertEquals(listOf<ReciteIntent>(ReciteIntent.TryToBeHeard), asked, reason.words)
            } else {
                assertEquals(listOf(reason.asksPhone), phoneAsked, reason.words)
            }
        }
        state = live(reciting())
        compose.waitForIdle()
        reasons.forEach { gone(it.words) }
        compose.onAllNodes(assertive).assertCountEquals(0)
    }

    @Test
    fun a_connection_that_is_lost_turns_the_pill_grey_and_holds_the_button() {
        show(live(reciting(Heard.Cut).copy(returning = true)))
        see("انقطع الاتصال", "لا يُسمع صوتك")
        gone("مباشر ، تلاوة")
        compose.onNode(hasContentDescription("أوقف للاستراحة") and button).assertIsNotEnabled()
    }

    // ---- S4

    @Test
    fun a_break_says_what_the_listeners_are_shown_and_that_his_microphone_is_closed() {
        show(live(aBreak()))
        see("مباشر ، استراحة", "البقرة ١٤٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.", "ميكروفونك مغلق في الاستراحة")
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد")
        gone("الغرفة", "الأسئلة", "المصحف", "الميكروفونات مغلقة أثناء التلاوة")
        press("أكمل التلاوة")
        assertEquals(listOf<ReciteIntent>(ReciteIntent.Resume), asked)
        state = live(aBreak().copy(shown = null))
        compose.waitForIdle()
        see("لا آية معروضة للمستمعين. اضغط آية لتعرضها.")
    }

    // ---- S7

    @Test
    fun the_end_is_asked_with_how_long_and_to_how_many_and_two_answers() {
        show(live(aBreak(), sheet = LeavingSheet.End))
        see("أنهِ البث؟", "الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢", "المدة", "٤٢ دقيقة", "المستمعون", "١٬٤٢٠")
        gone("أبقِ المحادثة مفتوحة ساعتين", "الأسئلة")
        compose.onNode(hasText("تراجع") and button).performClick()
        compose.onNode(hasText("أنهِ البث") and button).performClick()
        assertEquals(listOf(ReciteIntent.Stay, ReciteIntent.End), asked)
        state = state.copy(busy = true)
        compose.waitForIdle()
        isOff("أنهِ البث")
    }

    @Test
    fun without_a_connection_going_out_is_said_for_what_it_is() {
        show(live(reciting(Heard.Cut).copy(returning = true), sheet = LeavingSheet.LeaveCut))
        see("تخرج من بثك؟", "لا اتصال الآن لننهيه. ينتظرك البث قليلًا ، ثم ينتهي وحده.")
        gone("أنهِ البث؟")
        press("اخرج")
        assertEquals(listOf<ReciteIntent>(ReciteIntent.End), asked)
    }

    // ---- What is said in the live's place, and over it

    @Test
    fun everything_that_is_not_the_live_is_said_plainly_with_its_one_way_on() {
        val said = listOf(
            RecitePage.Ended(EndReason.ByTheReciter, 42.minutes) to listOf("انتهى البث", "المدة: ٤٢ دقيقة"),
            RecitePage.Ended(EndReason.ReciterAway, 2.minutes) to
                listOf("انتهى البث", "انتهى وحده بعد انقطاعك عنه. المدة: دقيقتان"),
            RecitePage.Ended(EndReason.ByAModerator) to listOf("أنهاه المشرف وأنت منقطع عنه."),
            RecitePage.Ended(EndReason.NotBegun) to listOf("لم يبدأ هذا البث ، وانتهى موعده."),
            RecitePage.RoleGone to listOf("لم يعد لك دور يتلو في هذا البث"),
            RecitePage.Refused(Refusal.NotTheReciter) to listOf("هذا البث ليس لك", "يبدأ البث من حدّد موعده."),
            RecitePage.Refused(Refusal.NotAReciter) to listOf("ليس لك دور يبدأ بثًا"),
            RecitePage.Refused(Refusal.NeedsAccount) to listOf("بدء البث يحتاج حسابًا"),
            RecitePage.Refused(Refusal.Removed) to listOf("لا يمكن بدء هذا البث الآن"),
            RecitePage.NoVoice to listOf("لا صوت للبث في هذه النسخة"),
        )
        show(ReciteUiState(TITLE, hizb3, RecitePage.Loading))
        see("جارٍ فتح البث")
        said.forEach { (page, words) ->
            state = state.copy(page = page)
            compose.waitForIdle()
            words.forEach { see(it) }
            asked.clear()
            press("حسنًا")
            assertEquals(listOf<ReciteIntent>(ReciteIntent.Back), asked, "$page")
        }
        state = state.copy(page = RecitePage.Lost(Tried(Problem.of(Cause.Offline))))
        compose.waitForIdle()
        see("تعذّر الاتصال", "لا اتصال الآن.")
        asked.clear()
        press(RETRY)
        press("اخرج")
        assertEquals(listOf(ReciteIntent.Return, ReciteIntent.Back), asked)
    }

    @Test
    fun the_line_over_the_page_says_a_return_a_choice_and_what_was_not_done() {
        show(live(aBreak()).copy(said = ReciteSaid.Returned(inBreak = true)))
        see("عدت إلى البث ، وهو في استراحة. اضغط التشغيل لتكمل.")
        val lines = listOf(
            ReciteSaid.Returned(inBreak = false) to "عدت إلى البث",
            ReciteSaid.WillShow(place(144)) to "البقرة ١٤٤ تُعرض للمستمعين في الاستراحة القادمة.",
            ReciteSaid.NotDone(Problem.of(Cause.Offline)) to "تعذّر ذلك ، لا اتصال الآن.",
            ReciteSaid.NotDone(null) to "تعذّر ذلك الآن.",
        )
        lines.forEach { (said, words) ->
            state = state.copy(said = said)
            compose.waitForIdle()
            see(words)
        }
    }

    @Test
    fun a_page_that_could_not_be_read_says_so_on_the_paper_and_is_asked_again() {
        show(live(reciting()).copy(mushaf = mushafOf(ScreenState.Offline(null))))
        see("تعذّر فتح الصفحة.")
        press(RETRY)
        assertEquals(listOf<ReciteIntent>(ReciteIntent.RetryPage(22)), asked)
    }

    // ---- Sizes

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_every_control_is_on_the_screen() {
        show(live(reciting(Heard.MicrophoneClosed)), textScale = 2f)
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        listOf("أوقف للاستراحة", "أنهِ البث", "افتح الميكروفون").forEach { words ->
            val at = compose.onNode((hasText(words) or hasContentDescription(words)) and button).getBoundsInRoot()
            assertTrue(at.left >= screen.left && at.right <= screen.right, "«$words» is outside the sides: $at")
            assertTrue(at.top >= screen.top && at.bottom <= screen.bottom, "«$words» is off the screen: $at")
            assertTrue(at.right - at.left >= 44.dp && at.bottom - at.top >= 44.dp, "«$words» is small: $at")
        }
    }

    private class Reason(
        val heard: Heard,
        val words: String,
        val act: String? = null,
        val asksPhone: String? = null,
    )

    private val assertive = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)

    private fun ayah(number: Int): Boolean = compose.onAllNodes(
        hasContentDescription("البقرة ، الآية ${number.toString().map { '٠' + (it - '0') }.joinToString("")}", true),
    ).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TITLE = "تلاوة المساء"
        const val BEGIN = "ابدأ البث"
        const val RETRY = "أعد المحاولة"
    }
}
