package app.albayt.app.shared

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Ask
import app.albayt.core.live.LiveView
import app.albayt.core.live.Phase
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.PhoneCalls
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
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
import org.robolectric.Shadows
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A person who listens raises a hand, speaks in a break and comes down again, as they meet it (design v10 L3g, X2,
 * L4c; docs/specs/screens/live.md, "The hand, and speaking"), in the real shell over the app's own Quran, with the
 * stand-in for the service, which runs the real rules, and a voice the test answers for as the voice server would. The
 * reciter is on a phone of his own.
 *
 * The hand is raised while he recites and answered in his break; the phone is asked for its microphone only then, and
 * nothing opens until the person presses; they are silent the moment he goes on, and nothing of theirs opens by itself
 * in the next break, after the app was left, nor when a call is over; and they come down by themselves.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveSeatJourneyTest {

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
    private val voice = FakeVoice()
    private val calls = FakePhoneCalls()
    private val network = FakeNetworkInfo()
    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val live get() = house.scriptedLive

    /** The phone's clock keeps the service's time. */
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
    }

    private val lit: Boolean
        get() = checkNotNull(screen).get().window.attributes.flags and
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_listener_raises_a_hand_speaks_in_the_break_is_silent_when_he_goes_on_and_comes_down() {
        start()
        raisesAHandWhileHeRecites()
        isAcceptedAndAllowsTheMicrophone()
        opensTheMicrophoneAndIsHeard()
        isSilentAsHeGoesOn()
        leavesTheAppAndIsCalled()
        comesDown()
        // Nothing of a live is counted yet.
        assertEquals(emptyList(), sent.events.filter { "live_" in it })
    }

    private fun raisesAHandWhileHeRecites() {
        tap("ذِكر")
        tap("انضم للبث")
        see("مباشر ، تلاوة")
        until { voice.state.value is VoiceState.In }
        tap(HAND)
        see("أُرسل طلب الانضمام.")
        assertEquals(listOf(Cast.sara.id), view().running?.hands?.map { it.person })
        // Taken back from its own line, and raised again.
        tap("ألغِ")
        gone("أُرسل طلب الانضمام.")
        assertEquals(emptyList(), view().running?.hands)
        tap(HAND)
        see(HAND_UP)
        assertFalse(shows(ALLOW), "the phone is asked for nothing")
    }

    private fun isAcceptedAndAllowsTheMicrophone() {
        reciterAsks(StateAsk.StartBreak)
        see("مباشر ، استراحة")
        see(HAND_UP)
        reciterAsks(StageAsk.Accept(Cast.sara.id))
        see("افتح الميكروفون لتتكلم")
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        tap(ALLOW)
        gone("افتح الميكروفون لتتكلم")
        see(MIC_SHUT)
        see("ميكروفونك مغلق ، اضغطه لتتكلم.")
        assertFalse(isSent() || seenOpen(), "a hand that was accepted opens nothing")
    }

    private fun opensTheMicrophoneAndIsHeard() {
        opens()
        assertTrue(lit, "the phone does not lock over a person who speaks")
        see("أنت ، ميكروفونك مفتوح", part = true)
        // Their own line closes it, and opens it.
        tap("أغلق الميكروفون")
        see(MIC_SHUT)
        until { !isSent() && !seenOpen() }
        opens()
    }

    private fun isSilentAsHeGoesOn() {
        // The voice server puts them out before the live is said to recite, as the service orders it (ADR 0058).
        voice.sentOut(SentOut.Removed)
        see(MIC_SHUT)
        assertFalse(isSent())
        reciterAsks(StateAsk.Resume)
        see("مغلق أثناء التلاوة")
        see("عادت التلاوة ، فأُغلق ميكروفونك.")
        // Back in the room by themselves, as a listener.
        until { voice.state.value is VoiceState.In }
        assertFalse(isSent() || seenOpen())
        // The next break finds the seat theirs and the microphone closed.
        reciterAsks(StateAsk.StartBreak)
        see(MIC_SHUT)
        assertFalse(isSent())
    }

    private fun leavesTheAppAndIsCalled() {
        opens()
        val activity = checkNotNull(screen)
        activity.pause()
        until { !isSent() && !seenOpen() }
        activity.stop().start().resume()
        see("أُغلق ميكروفونك حين غادرت التطبيق.")
        assertFalse(isSent(), "coming back opens nothing")

        opens()
        compose.runOnIdle { calls.calling.value = true }
        see("أُغلق ميكروفونك لمكالمة في هاتفك.")
        until { !isSent() && !seenOpen() }
        compose.runOnIdle { calls.calling.value = false }
        compose.waitForIdle()
        assertFalse(isSent())
    }

    private fun comesDown() {
        opens()
        tap("غادر المنصة")
        see("تغادر المنصة؟")
        tap("ابقَ")
        gone("تغادر المنصة؟")
        assertTrue(isSent(), "a question changes nothing")
        tap("غادر المنصة")
        tap("غادر")
        see("غادرت المنصة ، وما زلت تسمع البث.")
        see(HAND)
        until { !isSent() }
        assertEquals(listOf(Cast.reciter.id), view().stage.map { it.person })
        assertEquals(Phase.Break, view().phase)
    }

    /** They open their microphone, and the voice server gives them leave once the live let it. */
    private fun opens() {
        tap("افتح الميكروفون")
        until { seenOpen() }
        compose.runOnIdle { voice.leave(has = true) }
        see("ميكروفونك مفتوح")
        until { isSent() }
    }

    // ---- What the service and the voice hold

    private fun view(): LiveView = assertIs<LiveLink.In>(reciter.lives.state.value).seen.view
    private fun seenOpen() = view().stage.any { it.person == Cast.sara.id && it.micOpen }
    private fun isSent() = (voice.state.value as? VoiceState.In)?.now?.microphoneOpen == true

    private fun reciterAsks(ask: Ask) {
        runBlocking { assertIs<Answer.Done<*>>(reciter.lives.ask(live, ask), "$ask") }
        compose.waitForIdle()
    }

    // ---- The app

    private fun start() {
        runBlocking {
            phone.signInAs(Cast.sara)
            reciter.signInAs(Cast.reciter)
            house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        }
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Voice> { voice }
                    single<Context> { app }
                    single<AnalyticsSink> { sent }
                    single<AppClock> { clock }
                    single<PhoneCalls> { calls }
                    // Robolectric's phone has no connection of its own, which would close a microphone at once.
                    single<NetworkInfo> { network }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see("قُرآن")
        reciterAsks(StateAsk.Begin)
    }

    // ---- The steps

    private fun shows(label: String, part: Boolean = false): Boolean =
        compose.onAllNodes(hasText(label, part) or hasContentDescription(label, part) or hasStateDescription(label))
            .fetchSemanticsNodes().isNotEmpty()

    private fun see(label: String, part: Boolean = false) =
        compose.waitUntil("«$label»", WAIT) { shows(label, part) }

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
        compose.onAllNodes(pressed).onLast().performClick()
        compose.waitForIdle()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val HAND = "اطلب الانضمام"
        const val HAND_UP = "ألغِ طلب الانضمام"
        const val ALLOW = "اسمح"
        const val MIC_SHUT = "ميكروفونك مغلق"
        const val WAIT = 30_000L
    }
}
