package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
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
    private var leaves by mutableStateOf(PhoneLeaves(PhoneLeave.Allowed))
    private var before by mutableStateOf<Float?>(null)

    private fun show(first: ReciteUiState, textScale: Float = 1f) {
        state = first
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Scaled(textScale) {
                    ReciteScreen(
                        state,
                        leaves,
                        PhoneAsks({ phoneAsked += "microphone" }, { phoneAsked += "network" }),
                        { asked += it },
                        before = { before },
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
    fun the_check_says_what_begins_and_where_and_its_button_waits_for_the_microphone() {
        leaves = PhoneLeaves(PhoneLeave.NotAsked)
        show(ReciteUiState(TITLE, hizb3, RecitePage.Check()))
        see("فحص قبل البث", "تلاوة المساء ، الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢", "الميكروفون", "سماعة")
        see("يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.", "لا يبدأ البث دون الميكروفون.")
        see("تبدأ من", "البقرة ١٤٢", "يراها المستمعون حين تبدأ ، وتنتقل منها بضغطة على آية.")
        isOff(BEGIN)
        // What would need the tracking or people in the live is not drawn, and neither is a level before his leave.
        gone("تتبّع الآية", "المشرفون", "تكلّم لترى المستوى", "شبكة Wi-Fi هذه")
        press("اسمح")
        assertEquals(listOf("microphone"), phoneAsked)

        leaves = PhoneLeaves(PhoneLeave.Refused)
        compose.waitForIdle()
        see("لا نستطيع فتح الميكروفون")
        isOff(BEGIN)
        press("افتح الإعدادات")
        assertEquals(2, phoneAsked.size)

        leaves = PhoneLeaves(PhoneLeave.Allowed)
        compose.waitForIdle()
        see("مسموح به ، ويُفتح حين تبدأ.", "يبدأ بالتلاوة. المحادثة مغلقة حتى تفتحها أنت.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()
        press(BEGIN)
        press("رجوع")
        assertEquals(listOf(ReciteIntent.Begin, ReciteIntent.Back), asked)
    }

    @Test
    fun the_check_shows_his_microphones_level_and_says_that_nothing_is_sent_yet() {
        before = 0f
        show(ReciteUiState(TITLE, hizb3, RecitePage.Check()))
        see("تكلّم لترى المستوى ، ولا يُرسل شيء بعد.")
        gone("مسموح به ، ويُفتح حين تبدأ.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()
        // Something else has the microphone now: the row says what is so, and he may begin all the same.
        before = null
        compose.waitForIdle()
        see("مسموح به ، ويُفتح حين تبدأ.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()
    }

    /** The owner's first live began without it, and nobody heard him for 85 seconds. */
    @Test
    fun on_the_houses_network_the_check_asks_for_its_leave_too_and_nothing_begins_without_it() {
        leaves = PhoneLeaves(PhoneLeave.Allowed, PhoneLeave.NotAsked)
        show(ReciteUiState(TITLE, hizb3, RecitePage.Check(), onThisNetwork = true))
        see("شبكة Wi-Fi هذه", "صوت البث يمر بجهاز على هذه الشبكة ، ويحتاج هاتفك إذنك ليصل إليه.")
        see("لا يبدأ البث دون إذن الشبكة ، فلا يصل صوتك بدونه.")
        isOff(BEGIN)
        press("اسمح")
        assertEquals(listOf("network"), phoneAsked)
        leaves = PhoneLeaves(PhoneLeave.Allowed, PhoneLeave.Refused)
        compose.waitForIdle()
        see("لا يصل صوتك إلى المستمعين دون هذا الإذن")
        isOff(BEGIN)
        press("افتح الإعدادات")
        leaves = PhoneLeaves(PhoneLeave.Allowed, PhoneLeave.Allowed)
        compose.waitForIdle()
        see("مسموح بالوصول إلى الجهاز الذي يحمل صوتك.")
        compose.onNode(hasText(BEGIN) and button).assertIsEnabled()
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
        see("أغلق الميكروفون", "الميكروفونات مغلقة أثناء التلاوة")
        // The chat's chip and the questions' come with the chat and the questions, and tracking is by hand.
        gone("يتبعك تلقائيًا", "المحادثة", "الأسئلة", "الغرفة")
        // The page is read an ayah at a time, by its name and then the words' own letters.
        assertTrue(ayah(142) && ayah(143) && ayah(144) && ayah(145))
        press("أوقف للاستراحة")
        press("أنهِ البث")
        assertEquals(listOf(ReciteIntent.StartBreak, ReciteIntent.AskEnd), asked)
    }

    @Test
    fun nobody_listening_is_said_in_words_and_not_as_somebody_hearing_him() {
        show(live(reciting().copy(listeners = 0, heardNow = true)))
        see("لا أحد يستمع بعد", "صوتك يصل إلى البث الآن.")
        gone("يسمعك المستمعون الآن.")
        state = live(reciting().copy(listeners = 1, someoneCame = true, heardNow = true))
        compose.waitForIdle()
        see("واحد يستمع", "يسمعك المستمعون الآن.")
        state = live(reciting().copy(listeners = 0, someoneCame = true))
        compose.waitForIdle()
        see("لا أحد يستمع الآن")
        gone("لا أحد يستمع بعد")
        state = live(aBreak().copy(listeners = 0, heard = Heard.Yes))
        compose.waitForIdle()
        see("ميكروفونك مفتوح ، وصوتك يصل إلى البث.")
    }

    @Test
    fun a_long_silence_is_one_quiet_line_and_takes_nothing_from_him() {
        show(live(reciting().copy(silent = true)))
        see("لا يصل صوت من ميكروفونك.", "أغلق الميكروفون", "أوقف للاستراحة")
        gone("لا يسمعك أحد", "الميكروفونات مغلقة أثناء التلاوة")
        // What he did himself is said before it.
        state = live(reciting(Heard.ClosedByHim).copy(silent = true))
        compose.waitForIdle()
        gone("لا يصل صوت من ميكروفونك.")
    }

    @Test
    fun before_he_has_said_where_he_is_the_page_tells_him_how() {
        show(live(reciting().copy(place = null)))
        see("اضغط آية ليرى المستمعون موضعك.")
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
    fun a_press_on_an_ayah_and_a_finger_held_on_it_ask_by_where_it_is() {
        show(live(reciting()))
        // A screen reader's activation of an ayah is a press on its first word, and its long press a finger held.
        val stop = compose.onNode(hasContentDescription("البقرة ، الآية ١٤٤", substring = true))
        stop.performSemanticsAction(SemanticsActions.OnClick)
        stop.performSemanticsAction(SemanticsActions.OnLongClick)
        val tapped = asked.filterIsInstance<ReciteIntent.TapWord>().single()
        val held = asked.filterIsInstance<ReciteIntent.HoldWord>().single()
        assertEquals(Triple(tapped.page, tapped.line, tapped.word), Triple(held.page, held.line, held.word))
        val line = LiveSamples.page22.page.lines[tapped.line] as MushafLine.Words
        assertEquals(22, tapped.page)
        assertEquals(AyahKey(2, 144), line.words[tapped.word].ayah)
    }

    // ---- His own microphone

    @Test
    fun his_microphone_is_one_line_that_says_how_it_is_and_is_pressed_anywhere_at_one_place() {
        show(live(reciting()))
        val states = listOf(
            Triple(reciting(), "أغلق الميكروفون", "ميكروفونك مفتوح"),
            Triple(reciting(Heard.ClosedByHim), "افتح الميكروفون", "ميكروفونك مغلق"),
            Triple(aBreak(), "افتح الميكروفون", "ميكروفونك مغلق"),
            Triple(aBreak().copy(heard = Heard.Yes), "أغلق الميكروفون", "ميكروفونك مفتوح"),
        )
        var stands: DpRect? = null
        states.forEach { (now, press, is_) ->
            state = live(now)
            compose.waitForIdle()
            val control = compose.onNode(hasContentDescription(press) and button)
            assertEquals(is_, control.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
            val at = control.getBoundsInRoot()
            assertTrue(at.right - at.left >= 48.dp && at.bottom - at.top >= 48.dp, "a whole target: $at")
            assertEquals(stands ?: at, at, "it stands at one place, reciting and in a break")
            stands = at
            asked.clear()
            // On its mark, on its words, and at the edge of its target.
            for (place in listOf(0.05f to 0.5f, 0.9f to 0.5f, 0.5f to 0.04f)) {
                control.performTouchInput { click(Offset(width * place.first, height * place.second)) }
            }
            assertEquals(List(3) { ReciteIntent.Microphone }, asked.toList<ReciteIntent>())
        }
        // While the sound is on its way there is nothing to press.
        state = live(reciting(Heard.Joining))
        compose.waitForIdle()
        val waits = compose.onNode(hasContentDescription("الميكروفون") and button)
        waits.assertIsNotEnabled()
        assertEquals("جارٍ وصل الصوت", waits.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }

    @Test
    fun what_he_did_and_what_mends_by_itself_are_said_in_the_foots_own_line() {
        show(live(reciting()))
        val lines = listOf(
            reciting(Heard.Joining) to "جارٍ وصل الصوت ، ولا يُسمع صوتك بعد.",
            reciting(Heard.NoLeave) to "جارٍ وصل الصوت ، ولا يُسمع صوتك بعد.",
            reciting(Heard.Cut) to "انقطع الاتصال ، فلا يسمعك أحد. نعيد المحاولة.",
            reciting().copy(heardNow = true) to "يسمعك المستمعون الآن.",
            reciting(Heard.ClosedByHim) to "أغلقت ميكروفونك ، فلا يسمعك أحد حتى تفتحه.",
            aBreak().copy(heard = Heard.Yes) to "ميكروفونك مفتوح ، ويسمعك المستمعون.",
        )
        lines.forEach { (now, words) ->
            state = live(now)
            compose.waitForIdle()
            see(words)
            assertTrue(saidAtOnce(words), "«$words» is not said by itself")
            gone("الميكروفونات مغلقة أثناء التلاوة", "التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد", UNHEARD)
        }
    }

    // ---- Not being heard

    @Test
    fun while_nobody_hears_him_the_foot_is_that_alone_with_why_and_what_mends_it() {
        val reasons = listOf(
            Reason(Heard.Joining, "لم يُوصل الصوت بعد.", RETRY),
            Reason(Heard.NoLeave, "لم يُفتح لك الصوت بعد.", RETRY),
            Reason(Heard.Cut, "انقطع الاتصال ، ونعيد المحاولة."),
            Reason(Heard.MicrophoneClosed, "أغلق شيء آخر ميكروفونك.", "افتح الميكروفون"),
            Reason(Heard.OtherPhone, "بثك مفتوح من هاتف آخر لك ، والصوت منه.", "أكمل من هذا الهاتف", title = NOT_HERE),
            Reason(Heard.Stopped, "توقّف صوت البث على هذا الهاتف.", RETRY),
            Reason(Heard.Failed(Problem.of(Cause.Service)), "الخدمة لا تستجيب الآن ، حاول بعد قليل.", RETRY),
            Reason(Heard.PhoneRefuses, "الهاتف لا يسمح بالميكروفون.", "اسمح", asksPhone = "microphone"),
            Reason(
                Heard.NeedsLocalNetwork,
                "صوت البث يمر بجهاز على هذه الشبكة ، ويحتاج هاتفك إذنك ليصل إليه.",
                "اسمح",
                asksPhone = "network",
            ),
        )
        leaves = PhoneLeaves(PhoneLeave.NotAsked, PhoneLeave.NotAsked)
        show(live(reciting()))
        reasons.forEach { reason ->
            state = live(unheard(reason.heard))
            compose.waitForIdle()
            see(reason.title, reason.words)
            // It is said by itself the moment it comes, before anything else a screen reader was saying.
            assertTrue(saidAtOnce(reason.words), "«${reason.words}» is not said by itself")
            gone("ميكروفونك مفتوح", "الميكروفونات مغلقة أثناء التلاوة")
            // He may stop for whoever listens until it is mended.
            asked.clear()
            press("أوقف للاستراحة")
            assertEquals(listOf<ReciteIntent>(ReciteIntent.StartBreak), asked)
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
    fun in_a_break_a_sound_that_is_not_there_is_a_line_over_the_foot() {
        show(live(aBreak().copy(heard = Heard.Failed(Problem.of(Cause.Service)))))
        see("تعذّر وصل الصوت ، الخدمة لا تستجيب الآن ، حاول بعد قليل.", "أكمل التلاوة")
        gone(UNHEARD)
        press(RETRY)
        assertEquals(listOf<ReciteIntent>(ReciteIntent.TryToBeHeard), asked)
    }

    private fun saidAtOnce(words: String): Boolean =
        compose.onAllNodes(assertive and (hasText(words, true) or hasAnyDescendant(hasText(words, true))))
            .fetchSemanticsNodes().isNotEmpty()

    @Test
    fun a_connection_that_is_lost_turns_the_pill_grey_and_holds_the_button() {
        show(live(reciting(Heard.Cut).copy(returning = true)))
        see("انقطع الاتصال")
        gone("مباشر ، تلاوة")
        compose.onNode(hasContentDescription("أوقف للاستراحة") and button).assertIsNotEnabled()
    }

    // ---- S4

    @Test
    fun a_break_says_what_the_listeners_are_shown_and_that_his_microphone_is_closed() {
        show(live(aBreak()))
        see("مباشر ، استراحة", "البقرة ١٤٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.")
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد")
        gone("الأسئلة", "الميكروفونات مغلقة أثناء التلاوة")
        press("أكمل التلاوة")
        assertEquals(listOf<ReciteIntent>(ReciteIntent.Resume), asked)
        state = live(aBreak().copy(shown = null))
        compose.waitForIdle()
        see("لا آية معروضة للمستمعين. اضغط آية لتعرضها.")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun a_break_and_the_play_after_it_leave_the_page_at_the_line_he_reads() {
        val here = place(143)
        val reciting = reciting(Heard.Yes).copy(place = here)
        show(live(reciting))
        // The ayah he is at is a long one, and he has read past its first lines.
        repeat(2) {
            compose.onRoot().performTouchInput {
                swipe(Offset(centerX, height * HIGHER), Offset(centerX, height * LOWER))
            }
            compose.waitForIdle()
        }
        fun top(ayah: String) = compose.onAllNodes(hasContentDescription("البقرة ، الآية $ayah", substring = true))
            .fetchSemanticsNodes().minOf { it.positionInRoot.y }
        val read = top("١٤٥")
        assertTrue(top("١٤٣") < 0f, "its beginning is still in sight")
        val stopped = reciting.copy(phase = Phase.Break, heard = Heard.InBreak, place = null, shown = here)
        state = live(stopped)
        compose.waitForIdle()
        assertEquals(read, top("١٤٥"), "in the break")
        state = live(reciting)
        compose.waitForIdle()
        assertEquals(read, top("١٤٥"), "at the play")
        // And at a play in the room.
        state = live(stopped).copy(place = BreakPlace.Room)
        compose.waitForIdle()
        state = live(reciting)
        compose.waitForIdle()
        assertEquals(read, top("١٤٥"), "from the room")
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

    // ---- The room of a break (S5)

    private fun room(live: RecitedLive, about: AboutPerson? = null, busy: Boolean = false) =
        live(live).copy(place = BreakPlace.Room, about = about, busy = busy)

    private fun place(words: String) = compose.onNode(
        hasContentDescription(words) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )

    @Test
    fun a_break_has_its_two_places_and_says_who_waits() {
        show(live(inTheRoom().copy(heard = Heard.InBreak)))
        assertEquals(true, place("المصحف").fetchSemanticsNode().config[SemanticsProperties.Selected])
        val there = place("الغرفة ٤").fetchSemanticsNode().config
        assertEquals("٤ على المنصة ، ٣ طلبات انضمام", there[SemanticsProperties.StateDescription])
        place("الغرفة ٤").performClick()
        assertEquals(listOf<ReciteIntent>(ReciteIntent.GoTo(BreakPlace.Room)), asked)
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك ، ويغلق ميكروفونات غيرك")
        // While he recites there is no other place, and with nobody else on the stage nothing of theirs is closed.
        state = live(reciting())
        compose.waitForIdle()
        gone("المصحف", "الغرفة ٤")
        state = live(aBreak())
        compose.waitForIdle()
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد")
    }

    @Test
    fun the_page_he_was_at_is_there_when_he_comes_back_from_the_room() {
        val page = ScreenState.Content(LiveSamples.page22)
        val on = live(inTheRoom())
        show(on.copy(mushaf = on.mushaf.copy(pages = (21..24).associateWith { page })))
        see("الصفحة ٢٢")
        // He turned a page since the live opened at 22.
        state = state.copy(mushaf = state.mushaf.copy(turnTo = 23))
        compose.waitForIdle()
        state = state.copy(mushaf = state.mushaf.copy(turnTo = null))
        compose.waitForIdle()
        assertTrue(ReciteIntent.Shown(23) in asked, "$asked")
        // The pages beside the one on screen are there too, a screen's width away.
        val width = compose.onNode(isRoot()).fetchSemanticsNode().size.width
        fun isAt(page: String) = compose.onAllNodes(hasText(page)).fetchSemanticsNodes()
            .any { it.positionInRoot.x >= 0f && it.positionInRoot.x < width }
        assertTrue(isAt("الصفحة ٢٣") && !isAt("الصفحة ٢٢"), "the page turned")
        state = state.copy(place = BreakPlace.Room)
        compose.waitForIdle()
        asked.clear()
        state = state.copy(place = BreakPlace.Page)
        compose.waitForIdle()
        assertTrue(isAt("الصفحة ٢٣") && !isAt("الصفحة ٢٢"), "he is where he was")
        assertEquals(emptyList(), asked.filterIsInstance<ReciteIntent.Shown>(), "and nothing turned")
    }

    @Test
    fun the_room_has_everyone_on_the_stage_and_each_request_with_its_two_answers() {
        show(room(inTheRoom()))
        see("على المنصة", "٤ من ٩", "طلبات الانضمام", "٣", "منذ ٤ دقائق", "منذ دقيقة", "الآن")
        // A person is heard by a screen reader with the microphone as their state, and is a button but for himself.
        val sara = compose.onNode(hasContentDescription("سارة") and button)
        assertEquals("الميكروفون مفتوح", sara.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        compose.onAllNodes(hasContentDescription("أحمد ، قارئ") and button).assertCountEquals(0)
        see("أحمد ، قارئ")
        // Whose request an answer is for is said with it, after a colon: a name stands in no case.
        press("اقبل الطلب: ⁨هدى⁩")
        press("ارفض الطلب: ⁨زيد⁩")
        sara.performClick()
        assertEquals(
            listOf(
                ReciteIntent.Accept(PersonId("huda")),
                ReciteIntent.Decline(PersonId("zayd")),
                ReciteIntent.OpenPerson(PersonId("sara")),
            ),
            asked,
        )
        // The chat and the questions are not built: nothing speaks of them.
        gone("المحادثة مفتوحة للجميع", "اكتب للجميع", "الأسئلة")
    }

    @Test
    fun a_full_stage_and_an_answer_on_its_way_take_no_press() {
        show(room(inTheRoom().copy(seats = 4)))
        see("المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.")
        compose.onNode(hasContentDescription("اقبل الطلب: ⁨هدى⁩") and button).assertIsNotEnabled()
        press("ارفض الطلب: ⁨هدى⁩")
        assertEquals(1, asked.size, "a request may be declined all the same")
        state = room(inTheRoom(), busy = true)
        compose.waitForIdle()
        gone("المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.")
        compose.onNode(hasContentDescription("ارفض الطلب: ⁨هدى⁩") and button).assertIsNotEnabled()
        state = room(inTheRoom().copy(requests = emptyList()))
        compose.waitForIdle()
        see("لا طلبات انضمام الآن", "تظهر هنا طلبات الحديث معك في الاستراحة.")
    }

    @Test
    fun a_person_has_three_acts_and_removing_is_asked_once_more() {
        show(room(inTheRoom(), about = AboutPerson(PersonId("sara"))))
        listOf("اكتم الميكروفون", "أنزِل عن المنصة", "أخرِج من البث").forEach { act ->
            compose.onNode(hasText(act)).performClick()
        }
        val threeActs = listOf(ReciteIntent.Mute, ReciteIntent.TakeDown, ReciteIntent.AskRemove)
        assertEquals(threeActs, asked.toList<ReciteIntent>())
        // A microphone that is closed is not muted.
        state = room(inTheRoom(), about = AboutPerson(PersonId("nour")))
        compose.waitForIdle()
        gone("اكتم الميكروفون")
        asked.clear()
        state = room(inTheRoom(), about = AboutPerson(PersonId("nour"), removing = true))
        compose.waitForIdle()
        see("إخراج من البث؟")
        press("تراجع")
        press("أخرِج")
        assertEquals(listOf(ReciteIntent.ClosePerson, ReciteIntent.Remove), asked.toList<ReciteIntent>())
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_the_rooms_controls_can_all_be_reached() {
        show(room(inTheRoom()), textScale = 2f)
        listOf("المصحف", "الغرفة ٤").forEach { words ->
            val at = place(words).getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom - at.top >= 40.dp, "«$words»: $at")
        }
        val accept = compose.onNode(hasContentDescription("اقبل الطلب: ⁨هدى⁩") and button)
        accept.performScrollTo()
        val at = accept.getBoundsInRoot()
        assertTrue(at.left >= 0.dp && at.right <= 320.dp, "$at")
        val touched = with(compose.density) { accept.fetchSemanticsNode().touchBoundsInRoot.height.toDp() }
        assertTrue(touched >= 47.9.dp, "a whole target: $touched")
        accept.performClick()
        assertEquals(listOf<ReciteIntent>(ReciteIntent.Accept(PersonId("huda"))), asked)
    }

    // ---- Sizes

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_every_control_is_on_the_screen() {
        show(live(unheard(Heard.MicrophoneClosed)), textScale = 2f)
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
        val title: String = UNHEARD,
    )

    private val assertive = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)

    private fun ayah(number: Int): Boolean = compose.onAllNodes(
        hasContentDescription("البقرة ، الآية ${number.toString().map { '٠' + (it - '0') }.joinToString("")}", true),
    ).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TITLE = "تلاوة المساء"

        /** From where to where on the screen a finger draws the page up. */
        const val HIGHER = 0.4f
        const val LOWER = 0.15f
        const val BEGIN = "ابدأ البث"
        const val RETRY = "أعد المحاولة"
        const val UNHEARD = "لا يسمعك أحد"
        const val NOT_HERE = "لا يُسمع صوتك من هذا الهاتف"
    }
}
