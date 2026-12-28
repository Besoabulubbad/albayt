package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.Notice
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reported
import app.albayt.core.live.Role.Member
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A moderator runs a live from the listener's page (design v10 M1, M2, M2b, M3 by hand, M5, M7, M8;
 * docs/specs/screens/live.md, "The moderator's tools"), in the real shell over the app's own Quran, with the stand-in
 * for the service, which runs the real rules. The reciter and the listeners are on phones of their own, and what the
 * moderator does is read there.
 *
 * They move the place, mark a word and nudge the reciter at it, take it back, and are told of the ten seconds; see who
 * asks to join while he recites, and answer in the break; mute and remove somebody; are let onto the stage themselves
 * and keep the tools there; and lose the tools, and nothing else, with their role.
 *
 * In another live they go to an ayah by its number and by the name of its surah; delete a message that a listener
 * reported; and while the reciter is away close the chat, and end the live.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveModeratorJourneyTest {

    /** The app's screen as `MainActivity` makes it: the app is drawn from the moment the screen is created. */
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { App() }
        }
    }

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null

    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val reciter = house.phone("his-phone")
    private val sara = house.phone("saras-phone")
    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val live get() = house.scriptedLive

    /** When a button was last pressed. */
    private var tapped: TimeMark? = null

    /** What the reciter's phone is told, as it comes. */
    private val toldHim = CopyOnWriteArrayList<Notice>()
    private val ears = CoroutineScope(Dispatchers.Default)

    /** The phone's clock keeps the service's time. */
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
    }

    @After
    fun close() {
        ears.cancel()
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_moderator_moves_the_place_nudges_the_reciter_and_runs_the_stage_until_the_role_is_gone() {
        start()
        tap("ذِكر")
        tap("ادخل البث")
        movesThePlace()
        nudgesAtAWordAndTakesItBack()
        answersInTheBreakWhoAskedWhileHeRecited()
        mutesAndRemoves()
        isOnTheStageWithTheTools()
        losesTheRoleAndListensOn()
        // Whoever holds a role is never counted, and nothing of a live is counted yet.
        assertEquals(emptyList(), sent.events.filter { "live_" in it })
    }

    @Test
    fun a_moderator_goes_to_an_ayah_answers_a_report_and_holds_the_live_while_its_reciter_is_away() {
        start()
        tap("ذِكر")
        tap("ادخل البث")
        goesToAnAyahByItsNumberAndByItsSurah()
        deletesWhatAListenerReported()
        closesTheChatAndEndsItWhileHeIsAway()
        assertEquals(emptyList(), sent.events.filter { "live_" in it })
    }

    private fun goesToAnAyahByItsNumberAndByItsSurah() {
        tap(GO_TO)
        see("الموضع الآن: البقرة ١٤٢")
        types("١٥٣")
        tap(GO)
        until { his().place == Ayah(2, 153) }
        gone(GO)
        see("البقرة ١٥٣")
        tap(GO_TO)
        see("الموضع الآن: البقرة ١٥٣")
        types("الملك")
        tap(GO)
        until { his().place == Ayah(67, 1) }
        gone(GO)
        see("الملك ١")
    }

    private fun deletesWhatAListenerReported() {
        val words = "كلام خارج موضوع الآيات."
        val message = MessageId("message")
        asks(reciter, StateAsk.StartBreak)
        asks(reciter, ChatAsk.OpenChat)
        asks(sara, PresenceAsk.Enter())
        asks(sara, ChatAsk.Write(message, words))
        val omar = house.phone("omars-phone")
        runBlocking { omar.signInAs(Cast.omar) }
        asks(omar, PresenceAsk.Enter())
        asks(omar, ChatAsk.Report(Reported.AMessage(message)))
        tap("البلاغات ، ١")
        see("سارة ، بلاغ واحد ، $words")
        assertEquals(listOf(words), his().messages.map { it.text })
        tap("احذف: \u2068سارة\u2069")
        until { his().messages.isEmpty() }
        see(NOTHING_WAITS)
        goesBack()
        gone(NOTHING_WAITS)
        gone("البلاغات ، ١")
    }

    private fun closesTheChatAndEndsItWhileHeIsAway() {
        runBlocking {
            reciter.dropConnection()
            house.pass(11.seconds)
        }
        see("انقطع اتصال القارئ ، ننتظر عودته")
        see("المحادثة مفتوحة للجميع")
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).performClick()
        until { !saras().chatOpen }
        see("المحادثة مغلقة")
        tap("أنهِ البث")
        see("ينتهي للجميع ، ولا يعود القارئ إليه.")
        // The answer is the last of the two: the first is the page's own button, under the sheet.
        tap("أنهِ البث")
        until { saras().endReason == EndReason.ByAModerator }
        see("انتهى البث")
        gone("أنهِ البث")
    }

    private fun movesThePlace() {
        see("البقرة ١٤٢")
        see(NUDGE)
        tap("انقل الموضع إلى الآية التالية")
        see("البقرة ١٤٣")
        assertEquals(Ayah(2, 143), his().place)
        tap("انقل الموضع إلى الآية السابقة")
        see("البقرة ١٤٢")
        assertEquals(Ayah(2, 142), his().place)
    }

    private fun nudgesAtAWordAndTakesItBack() {
        repeat(3) { marksTheNextWord() }
        tap("انكز عند هذه الكلمة")
        see("نُكز القارئ عند هذه الكلمة ، الآية ١٤٢.")
        see(NUDGE)
        until { toldHim.lastOrNull() == Notice.Nudged(Ayah(2, 142), 3, Cast.moderator.id) }
        tap("تراجع")
        until { toldHim.lastOrNull() == Notice.NudgeTakenBack(Cast.moderator.id) }
        gone("نُكز القارئ عند هذه الكلمة ، الآية ١٤٢.")
        val before = toldHim.size
        tap(NUDGE)
        see("نكزة واحدة كل عشر ثوانٍ ، انتظر قليلًا.")
        assertEquals(before, toldHim.size)
    }

    private fun answersInTheBreakWhoAskedWhileHeRecited() {
        asks(sara, PresenceAsk.Enter())
        asks(sara, StageAsk.RaiseHand)
        see("طلب انضمام واحد")
        tap(STAGE)
        see("تُجاب الطلبات في الاستراحة.")
        see("سارة")
        asks(reciter, StateAsk.StartBreak)
        gone("تُجاب الطلبات في الاستراحة.")
        tap("اقبل الطلب: \u2068سارة\u2069")
        until { his().stage.any { it.person == Cast.sara.id } }
        see("لا طلبات انضمام الآن")
        see("٢ من ٩")
    }

    private fun mutesAndRemoves() {
        asks(sara, StageAsk.OpenMic)
        tap("اكتم الميكروفون: \u2068سارة\u2069")
        until { his().stage.none { it.person == Cast.sara.id && it.micOpen } }
        tap("سارة")
        see("أنزِل عن المنصة")
        tap("أخرِج من البث")
        see("إخراج من البث؟")
        tap("أخرِج")
        until { his().stage.size == 1 }
        assertTrue(assertIs<LiveLink.In>(sara.lives.state.value).seen.view.me.removed)
        see("١ من ٩")
    }

    private fun isOnTheStageWithTheTools() {
        tap("اطلب الانضمام")
        until { his().running?.hands.orEmpty().any { it.person == Cast.moderator.id } }
        asks(reciter, StageAsk.Accept(Cast.moderator.id))
        see("٢ من ٩")
        until { his().stage.any { it.person == Cast.moderator.id } }
        asks(reciter, StateAsk.Resume)
        closesTheStage()
        see("غادر المنصة")
        see(NUDGE)
        see(STAGE)
    }

    private fun losesTheRoleAndListensOn() {
        val owner = house.phone("owners-phone")
        runBlocking {
            owner.signInAs(Cast.topOwner)
            owner.house.setRole(Cast.moderator.id, Member)
        }
        gone(NUDGE)
        gone(STAGE)
        see("غادر المنصة")
        see("البقرة ١٤٢")
        assertFalse(assertIs<LiveLink.In>(phone.lives.state.value).seen.view.me.moderates)
    }

    // ---- The live

    /** The live as the reciter is sent it, and as a listener is. */
    private fun his(): LiveView = assertIs<LiveLink.In>(reciter.lives.state.value).seen.view
    private fun saras(): LiveView = assertIs<LiveLink.In>(sara.lives.state.value).seen.view

    private fun asks(from: StandInPhone, ask: Ask) {
        runBlocking { assertIs<Answer.Done<*>>(from.lives.ask(live, ask), "$ask") }
        compose.waitForIdle()
    }

    // ---- The app

    private fun start() {
        runBlocking {
            phone.signInAs(Cast.moderator)
            reciter.signInAs(Cast.reciter)
            sara.signInAs(Cast.sara)
            house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        }
        ears.launch { reciter.lives.told.collect { toldHim += it } }
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Voice> { FakeVoice() }
                    single<Context> { app }
                    single<AnalyticsSink> { sent }
                    single<AppClock> { clock }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see("قُرآن")
        asks(reciter, StateAsk.Begin)
        asks(reciter, PlaceAsk.MovePlace(Ayah(2, 142)))
    }

    // ---- The steps

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label) or hasStateDescription(label))
            .fetchSemanticsNodes().isNotEmpty()

    private fun see(label: String) = compose.waitUntil("«$label»", WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil("no «$label»", WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT) {
        compose.waitForIdle()
        condition()
    }

    private fun tap(label: String) {
        val pressed = (hasText(label) or hasContentDescription(label)) and button
        compose.waitUntil("the button «$label»", WAIT) {
            compose.onAllNodes(pressed).fetchSemanticsNodes().isNotEmpty()
        }
        // As a person presses: what comes sooner after another press is the second tap of a double one.
        tapped?.let { Thread.sleep((A_MOMENT - it.elapsedNow()).coerceAtLeast(Duration.ZERO).inWholeMilliseconds) }
        compose.onAllNodes(pressed).onLast().performClick()
        tapped = TimeSource.Monotonic.markNow()
        compose.waitForIdle()
    }

    /** Into the one field on the screen, in place of what stood in it. */
    private fun types(words: String) {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextReplacement(words)
        compose.waitForIdle()
    }

    /** As a screen reader marks it: a finger's press on a word of the wheel is `ToolsScreenTest`'s. */
    private fun marksTheNextWord() {
        val band = SemanticsMatcher("offers to mark a word") { node ->
            node.config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label == NEXT_WORD }
        }
        until { compose.onAllNodes(band).fetchSemanticsNodes().isNotEmpty() }
        val mark = compose.onNode(band).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { mark.first { it.label == NEXT_WORD }.action() }
        compose.waitForIdle()
    }

    /** The phone's own way back closes a sheet, and leaves the page under it. */
    private fun closesTheStage() {
        goesBack()
        gone("في البث")
    }

    private fun goesBack() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
    }

    private companion object {
        const val PHONE = "this-phone"
        const val NUDGE = "نكز القارئ"
        const val STAGE = "طلبات الانضمام والمنصة"
        const val NEXT_WORD = "علّم الكلمة التالية"
        const val GO_TO = "اذهب إلى آية"
        const val GO = "انقل الموضع إلى هذه الآية"
        const val NOTHING_WAITS = "لا بلاغات الآن."
        val A_MOMENT = 400.milliseconds
        const val WAIT = 30_000L
    }
}
