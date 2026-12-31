package app.albayt.feature.live

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.SoundState
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.feature.live.LiveSaid.Pressed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The foot of the listener's page (design v10 L3g, L4c, X2; docs/specs/screens/live.md, "The hand, and speaking"), laid
 * out for real and read and pressed as a screen reader and a finger do: the hand in each of its looks, a seat with its
 * microphone in every state, the two sheets, every line that is said, and all of it at the largest text on the
 * narrowest phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class LiveSeatScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<LiveIntent>()
    private var shown by mutableStateOf(LiveUiState())
    private var textScale by mutableStateOf(1f)
    private val heard = mutableStateOf(VoicesHeard())
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val saidByItself = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun show(
        standing: Standing,
        phase: Phase = Phase.Break,
        said: LiveSaid? = null,
        sheet: SeatSheet? = null,
        returning: Boolean = false,
        people: Boolean = false,
    ) {
        val first = shown == LiveUiState()
        val place = if (phase == Phase.Reciting) LiveSamples.wheel(1) else LiveSamples.wheel(1, fixed = FixedWhy.Chosen)
        val onStage = if (standing is Standing.Seated) stage + me else stage
        shown = LiveUiState(
            title = "تلاوة المساء",
            page = LivePage.OnAir(OnAirLive(phase, 1420, onStage, 9, chatOpen = false, place = place), returning),
            signedIn = true,
            sound = SoundState.On(maySpeak = true, microphoneOpen = standing.isOpen),
            standing = standing,
            seatSheet = sheet,
            people = people,
            said = said,
        )
        if (first) {
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
                    AppTheme { LiveScreen(shown, { asked += it }, heard = heard, still = true) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun seat(microphone: OwnMicrophoneIs) = Standing.Seated(microphone)
    private fun named(label: String) = compose.onNode(hasContentDescription(label) and button)
    private fun SemanticsNodeInteraction.place(): Rect =
        getBoundsInRoot().let { Rect(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    private fun press(it: SemanticsNodeInteraction): LiveIntent {
        asked.clear()
        it.performClick()
        return asked.single()
    }

    // ---- The hand

    @Test
    fun the_hand_is_heard_by_what_a_press_does_and_how_it_stands_in_each_of_its_looks() {
        show(Standing.Listens(HandIs.Down), Phase.Reciting)
        assertEquals(LiveIntent.Hand, press(named("اطلب الانضمام")))
        // A live with no subjects to ask under offers no question.
        compose.onAllNodes(hasText("اسأل عن الآية", substring = true)).assertCountEquals(0)

        show(Standing.Listens(HandIs.OnItsWay), Phase.Reciting)
        compose.onNode(hasContentDescription("اطلب الانضمام") and hasStateDescription("جارٍ الإرسال")).assertExists()

        show(Standing.Listens(HandIs.Up), Phase.Reciting, LiveSaid.HandSent(stageFull = false))
        compose.onNode(hasContentDescription("ألغِ طلب الانضمام") and hasStateDescription("أُرسل الطلب")).assertExists()
        assertEquals(LiveIntent.Hand, press(named("ألغِ طلب الانضمام")))
        compose.onNode(saidByItself).assertExists()
        compose.onNodeWithText("أُرسل طلب الانضمام.").assertExists()
        assertEquals(LiveIntent.Hand, press(compose.onNode(hasText("ألغِ") and button)))

        // L6a: "the buttons off".
        show(Standing.Listens(HandIs.Up), Phase.Reciting, returning = true)
        named("ألغِ طلب الانضمام").assertIsNotEnabled()
        compose.onNodeWithText("انقطع الاتصال ، نعيد المحاولة.").assertExists()
        compose.onAllNodesWithText("ألغِ").assertCountEquals(0)

        show(Standing.None, Phase.Reciting)
        compose.onAllNodes(hasContentDescription("الانضمام", substring = true)).assertCountEquals(0)
    }

    /** What is read keeps its place: neither a line that comes and goes nor the hand's looks move a verse. */
    @Test
    fun a_hand_raised_while_he_recites_moves_no_verse_at_any_text_size() {
        listOf(1f, 1.3f, 1.5f, 2f).forEach { scale ->
            textScale = scale
            show(Standing.Listens(HandIs.Down), Phase.Reciting)
            val verse = compose.onNodeWithContentDescription(VERSE, substring = true)
            val before = verse.place()
            listOf(
                Standing.Listens(HandIs.OnItsWay) to null,
                Standing.Listens(HandIs.Up) to LiveSaid.HandSent(stageFull = true),
                Standing.Listens(HandIs.Up) to null,
            ).forEach { (standing, said) ->
                show(standing, Phase.Reciting, said)
                assertEquals(before, verse.place(), "at $scale, $standing, $said")
            }
            // From the seat to the hand and back too, where both rows are one line.
            if (scale < 1.5f) {
                show(seat(OwnMicrophoneIs.HeldClosed), Phase.Reciting)
                assertEquals(before, verse.place(), "at $scale, on the stage")
            }
        }
    }

    // ---- The seat

    @Test
    fun a_seats_microphone_is_heard_and_pressed_by_how_it_is() {
        data class Heard(val label: String, val words: String, val pressed: Boolean)
        mapOf(
            OwnMicrophoneIs.Open to Heard("أغلق الميكروفون", "ميكروفونك مفتوح", true),
            OwnMicrophoneIs.Opening to Heard("أغلق الميكروفون", "جارٍ فتحه", true),
            OwnMicrophoneIs.Closed to Heard("افتح الميكروفون", "ميكروفونك مغلق", true),
            OwnMicrophoneIs.RefusedOnce to Heard("افتح الميكروفون", "ميكروفونك مغلق", true),
            OwnMicrophoneIs.RefusedForGood to Heard("افتح الميكروفون", "ميكروفونك مغلق", true),
            OwnMicrophoneIs.HeldClosed to Heard("الميكروفون", "مغلق أثناء التلاوة", false),
            OwnMicrophoneIs.NoSound to Heard("الميكروفون", "ميكروفونك مغلق", false),
            OwnMicrophoneIs.OnAnotherPhone to Heard("الميكروفون", "المقعد على هاتف آخر لك", false),
        ).also { assertEquals(OwnMicrophoneIs.entries.toSet(), it.keys, "every state is read here") }
            .forEach { (microphone, heard) ->
                show(seat(microphone), if (microphone == OwnMicrophoneIs.HeldClosed) Phase.Reciting else Phase.Break)
                val line = compose.onNode(hasContentDescription(heard.label) and button)
                assertEquals(heard.words, line.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
                if (heard.pressed) {
                    assertEquals(LiveIntent.Microphone, press(line), "$microphone")
                } else {
                    line.assertIsNotEnabled()
                    assertFalse(SemanticsActions.OnClick in line.fetchSemanticsNode().config, "$microphone")
                }
                // The way down is there in every one of them.
                assertEquals(LiveIntent.AskLeaveStage, press(compose.onNode(hasText(LEAVE) and button)))
            }
    }

    @Test
    fun in_a_break_the_strip_names_them_first_until_somebody_else_speaks() {
        show(seat(OwnMicrophoneIs.Open))
        named("أنت ، ميكروفونك مفتوح ، ٤ على المنصة ، اضغط لترى من في البث").assertExists()
        show(seat(OwnMicrophoneIs.Closed))
        named("أنت ، ميكروفونك مغلق ، ٤ على المنصة ، اضغط لترى من في البث").assertExists()

        heard.value = VoicesHeard(speaking = setOf(stage[0].id), first = stage[0].id)
        show(seat(OwnMicrophoneIs.Open))
        named("القارئ: ⁨أحمد⁩ ، يتحدث الآن ، ٤ على المنصة ، اضغط لترى من في البث").assertExists()
        // They speak themselves.
        heard.value = VoicesHeard(mapOf(me.id to 0.6f), speaking = setOf(me.id), first = me.id)
        compose.waitForIdle()
        named("أنت ، ميكروفونك مفتوح ، ٤ على المنصة ، اضغط لترى من في البث").assertExists()

        // While he recites the strip is his.
        heard.value = VoicesHeard()
        show(seat(OwnMicrophoneIs.HeldClosed), Phase.Reciting)
        named("القارئ: ⁨أحمد⁩ ، يقرأ الآن ، ٤ على المنصة ، اضغط لترى من في البث").assertExists()
    }

    /** The live may still say it is open for a moment: what this phone has done is what its person is shown. */
    @Test
    fun closed_on_this_phone_it_is_closed_in_everyone_too_whatever_the_live_last_said() {
        show(seat(OwnMicrophoneIs.Open), people = true)
        compose.onNode(hasContentDescription("ليلى") and hasStateDescription("الميكروفون مفتوح")).assertExists()
        show(seat(OwnMicrophoneIs.Closed), people = true)
        assertTrue(me.micOpen, "or this tests nothing")
        compose.onNode(hasContentDescription("ليلى") and hasStateDescription("الميكروفون مغلق")).assertExists()
    }

    @Test
    fun a_microphone_the_phone_does_not_allow_says_so_with_the_way_out_that_is_there() {
        mapOf(
            OwnMicrophoneIs.RefusedOnce to "اسمح",
            OwnMicrophoneIs.RefusedForGood to "افتح الإعدادات",
        ).forEach { (microphone, out) ->
            show(seat(microphone))
            compose.onNode(hasText("لا نستطيع فتح الميكروفون") and saidByItself).assertExists()
            assertEquals(LiveIntent.Microphone, press(compose.onNode(hasText(out) and button)))
        }
        // While he recites nobody but him speaks: there is nothing to allow.
        show(seat(OwnMicrophoneIs.HeldClosed), Phase.Reciting)
        compose.onAllNodesWithText("لا نستطيع فتح الميكروفون").assertCountEquals(0)
    }

    // ---- The sheets

    @Test
    fun the_sheet_before_the_phones_question_says_why_and_has_two_answers() {
        show(seat(OwnMicrophoneIs.Closed), sheet = SeatSheet.AskMicrophone)
        compose.onNode(hasText("افتح الميكروفون لتتكلم") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertExists()
        compose.onNodeWithText("قُبل طلبك. يسمعك من في البث حين يكون ميكروفونك مفتوحًا ، ولا نسجّل شيئًا.")
            .assertExists()
        assertEquals(LiveIntent.AllowMicrophone, press(compose.onNode(hasText("اسمح") and button)))
        assertEquals(LiveIntent.NotNowMicrophone, press(compose.onNode(hasText("ليس الآن") and button)))
    }

    @Test
    fun leaving_the_stage_is_asked_once_with_what_comes_of_it() {
        show(seat(OwnMicrophoneIs.Open), sheet = SeatSheet.LeaveStage)
        compose.onNodeWithText("تغادر المنصة؟").assertExists()
        compose.onNodeWithText("تعود إلى المستمعين ، ويمكنك طلب الانضمام من جديد.").assertExists()
        assertEquals(LiveIntent.LeaveStage, press(compose.onNode(hasText("غادر") and button)))
        assertEquals(LiveIntent.CloseSeatSheet, press(compose.onNode(hasText("ابقَ") and button)))

        show(Standing.Seated(OwnMicrophoneIs.NoSound, leaving = true))
        compose.onNode(hasContentDescription(LEAVE) and button).assertIsNotEnabled()
    }

    // ---- What is said

    @Test
    fun every_line_is_said_by_itself_in_its_own_words() {
        val service = Problem.of(Cause.Service)
        val seated = seat(OwnMicrophoneIs.Closed)
        mapOf(
            LiveSaid.HandSent(stageFull = false) to "أُرسل طلب الانضمام.",
            LiveSaid.HandSent(stageFull = true) to "أُرسل طلبك ، المنصة ممتلئة الآن",
            LiveSaid.AcceptedOpen to "قُبل طلبك. ميكروفونك مفتوح ، اضغطه لتكتمه.",
            LiveSaid.NowOpen to "ميكروفونك مفتوح ، اضغطه لتكتمه.",
            LiveSaid.Accepted to "قُبل طلبك. ميكروفونك مغلق ، اضغطه لتتكلم.",
            LiveSaid.MayOpen to "ميكروفونك مغلق ، اضغطه لتتكلم.",
            LiveSaid.Muted to "كُتم ميكروفونك ، ويمكنك فتحه من جديد.",
            LiveSaid.TakenDown to "أُنزلت عن المنصة ، وما زلت تسمع البث.",
            LiveSaid.CameDown to "غادرت المنصة ، وما زلت تسمع البث.",
            LiveSaid.ClosedForRecitation to "عادت التلاوة ، فأُغلق ميكروفونك.",
            LiveSaid.ClosedAway to "أُغلق ميكروفونك حين غادرت التطبيق.",
            LiveSaid.ClosedByCall to "أُغلق ميكروفونك لمكالمة في هاتفك.",
            LiveSaid.ClosedByCut to "انقطع الصوت ، فأُغلق ميكروفونك.",
            LiveSaid.ReturnedClosed to "عدت إلى البث ، وميكروفونك مغلق.",
            LiveSaid.SeatGone to "عدت إلى البث ، ولم يعد مقعدك محفوظًا.",
            LiveSaid.HandGone to "عدت إلى البث ، ولم يعد طلبك قائمًا.",
            LiveSaid.NotDone(Pressed.RaiseHand, service) to "تعذّر إرسال طلب الانضمام ، $SERVICE",
            LiveSaid.NotDone(Pressed.TakeBackHand, service) to "تعذّر إلغاء الطلب ، $SERVICE",
            LiveSaid.NotDone(Pressed.OpenMicrophone, service) to "تعذّر فتح الميكروفون ، $SERVICE",
            LiveSaid.NotDone(Pressed.LeaveStage, service) to "تعذّرت مغادرة المنصة ، $SERVICE",
        ).forEach { (said, words) ->
            show(seated, said = said)
            compose.onNodeWithText(words).assertExists()
            compose.onNode(saidByItself).assertExists()
        }
    }

    // ---- Sizes

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_the_foot_is_whole_and_the_line_stands_over_it() {
        textScale = 2f
        val long = LiveSaid.NotDone(Pressed.RaiseHand, Problem.of(Cause.Unexpected, again = true))
        fun inside(it: Rect, what: String): Rect {
            val screen = compose.onNode(isRoot()).place()
            val fits = it.left >= screen.left && it.right <= screen.right && it.bottom <= screen.bottom && it.top >= 0f
            assertTrue(fits, "«$what» leaves the screen: $it in $screen")
            return it
        }
        show(Standing.Listens(HandIs.Up), said = LiveSaid.HandSent(stageFull = true))
        val hand = inside(named("ألغِ طلب الانضمام").place(), "the hand")
        val cancel = inside(compose.onNode(hasText("ألغِ") and button).place(), "ألغِ")
        assertTrue(cancel.bottom <= hand.top, "the line stands over the hand: $cancel, $hand")
        assertTrue(hand.width >= TARGET && cancel.width >= TARGET && cancel.height >= TARGET)

        show(Standing.Listens(HandIs.Down), said = long)
        inside(compose.onNode(saidByItself).place(), "the longest line")

        listOf(OwnMicrophoneIs.Open, OwnMicrophoneIs.OnAnotherPhone, OwnMicrophoneIs.RefusedForGood).forEach {
            show(seat(it))
            val label = when (it) {
                OwnMicrophoneIs.Open -> "أغلق الميكروفون"
                OwnMicrophoneIs.OnAnotherPhone -> "الميكروفون"
                else -> "افتح الميكروفون"
            }
            val line = inside(named(label).place(), "$it")
            val leave = inside(compose.onNode(hasText(LEAVE) and button).place(), LEAVE)
            assertTrue(line.bottom <= leave.top + 1f, "one over the other: $line, $leave")
        }
        // What waits for the person is on the screen, with nothing to scroll.
        val settings = compose.onNode(hasText("افتح الإعدادات") and button)
        inside(settings.place(), "the way to the settings")
        assertEquals(LiveIntent.Microphone, press(settings))
    }

    private companion object {
        const val LEAVE = "غادر المنصة"
        const val SERVICE = "الخدمة لا تستجيب الآن ، حاول بعد قليل."
        const val VERSE = "البقرة ١٤٣"
        const val TARGET = 47.7f

        val stage = listOf(OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)) +
            listOf("خالد", "سارة").map { OnStage(PersonId(it), it, null, micOpen = false, isReciter = false) }

        /** As the live last said it: open. */
        val me = OnStage(PersonId("me"), "ليلى", 33, micOpen = true, isReciter = false, isMe = true)
    }
}
