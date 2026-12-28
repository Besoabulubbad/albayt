package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.PhoneCalls
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Voice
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
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A listener in the live's chat, as they meet it (design v10 L3i, L3j, L4a, L4e, and «المحجوبون» of A3; docs/specs/
 * screens/live.md, "The listener's chat"), in the real shell over the app's own Quran, with the stand-in for the
 * service, which runs the real rules. The reciter and another listener are on phones of their own.
 *
 * He turns the chat on while he recites: its button says what is new, and the sheet under the ayah is read and written
 * in. His play closes it for everyone. In his break it is on the page, where a message is reported, that is taken back,
 * and its writer is blocked. Once the live is left they are found in الإعدادات and let go, and what was typed and never
 * sent was in no event.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveChatJourneyTest {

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
    private val omar = house.phone("another-phone")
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

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_listener_reads_writes_reports_and_blocks_and_lets_go() {
        start()
        opensItWhileHeRecites()
        hisPlayClosesIt()
        reportsAndBlocksInHisBreak()
        letsThemGoInTheSettings()
        assertEquals(emptyList(), sent.events.filter { "live_" in it || SAID in it || TYPED in it })
    }

    private fun opensItWhileHeRecites() {
        tap("ذِكر")
        tap("ادخل البث")
        see("مباشر ، تلاوة")
        reciterAsks(PlaceAsk.MovePlace(Ayah(2, 142)))
        see("البقرة ١٤٢")
        assertFalse(shows(CHAT), "a chat that is off has no button")
        reciterAsks(ChatAsk.OpenChat)
        see(CHAT)
        omarWrites("1", SAID)
        see("رسالة جديدة")
        tap(CHAT)
        see(SAID, part = true)
        // The recitation goes on over it, and what is written arrives with who wrote it.
        reciterAsks(PlaceAsk.MovePlace(Ayah(2, 143)))
        see("البقرة ١٤٣")
        write(ANSWER)
        tap("أرسل الرسالة")
        until { view().messages.any { it.text == ANSWER && it.by == Cast.sara.id } }
        see(ANSWER, part = true)
        // Typed, and not sent.
        write(TYPED)
    }

    private fun hisPlayClosesIt() {
        reciterAsks(StateAsk.StartBreak)
        see("مباشر ، استراحة")
        see(TYPED, part = true)
        reciterAsks(StateAsk.Resume)
        see("مباشر ، تلاوة")
        // Off for everyone, and the words that were not sent are kept for their writer.
        assertFalse(view().chatOpen)
        assertEquals(Phase.Reciting, view().phase)
        reciterAsks(StateAsk.StartBreak)
        see("أغلق القارئ المحادثة")
        see(TYPED, part = true)
        reciterAsks(ChatAsk.OpenChat)
        gone("أغلق القارئ المحادثة")
        see(TYPED, part = true)
    }

    private fun reportsAndBlocksInHisBreak() {
        see(SAID, part = true)
        val menu = "${Cast.omar.name} ، خيارات الرسالة"
        tap(menu)
        tapPart("بلّغ")
        see("وصل بلاغك للمشرفين.")
        assertEquals(1, view().running?.reportedMessages?.size)
        tap("تراجع")
        until { view().running?.reportedMessages?.isEmpty() == true }
        tap(menu)
        tapPart("احجب")
        see("تم الحجب. تجد القائمة في الإعدادات ، «المحجوبون».")
        until { !shows(SAID, part = true) }
        // Nobody is told, and he reads it as before.
        assertTrue(view().messages.any { it.text == SAID })
    }

    private fun letsThemGoInTheSettings() {
        tap("رجوع")
        // The live goes on beside the app, and its card opens it again.
        see("افتح البث")
        tap("رجوع")
        tap("حسابي")
        tap("الإعدادات")
        // The page is there once its settings are read.
        see("المحجوبون")
        compose.onNode(hasText("المحجوبون")).performScrollTo().performClick()
        see(checkNotNull(Cast.omar.name))
        tap("ألغِ الحجب")
        see("لا أحد")
        assertEquals(emptyList(), phone.account.state.value.blocked)
    }

    /** Another listener writes from a phone of their own. */
    private fun omarWrites(id: String, words: String) = runBlocking {
        assertIs<Answer.Done<*>>(omar.lives.ask(live, ChatAsk.Write(MessageId("omar-$id"), words)))
        compose.waitForIdle()
    }

    private fun write(words: String) {
        compose.waitUntil("the field", WAIT) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1
        }
        compose.onNode(hasSetTextAction()).performTextInput(words)
        compose.waitForIdle()
    }

    // ---- What the service and the voice hold

    private fun view(): LiveView = assertIs<LiveLink.In>(reciter.lives.state.value).seen.view

    private fun reciterAsks(ask: Ask) {
        runBlocking { assertIs<Answer.Done<*>>(reciter.lives.ask(live, ask), "$ask") }
        compose.waitForIdle()
    }

    // ---- The app

    private fun start() {
        runBlocking {
            phone.signInAs(Cast.sara)
            reciter.signInAs(Cast.reciter)
            omar.signInAs(Cast.omar)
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
        runBlocking { omar.lives.ask(live, PresenceAsk.Enter()) }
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

    /** A button known by a part of what it says: an act with a line under it. */
    private fun tapPart(label: String) = tap(label, part = true)

    private fun tap(label: String, part: Boolean = false) {
        val pressed = (hasText(label, part) or hasContentDescription(label, part)) and button
        compose.waitUntil("the button «$label»", WAIT) {
            compose.onAllNodes(pressed).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(pressed).onLast().performClick()
        compose.waitForIdle()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val CHAT = "المحادثة"

        /** Made up, and in no log and no event of the app. */
        const val SAID = "أول ما كتبه عمر"
        const val ANSWER = "جواب ليس فيه شيء"
        const val TYPED = "كلمات لم تُرسل"
        const val WAIT = 30_000L
    }
}
