package app.albayt.app.shared

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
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
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * A reciter begins a live, recites, pauses and ends it, as he meets it (design v10 S0, S1, S2, S3, S3b, S4, S7;
 * docs/specs/screens/live.md, "The reciter's page"), in the real shell over the app's own Quran, with the stand-in for
 * the service and a voice the test answers for. A second person, on a second phone, listens: what he does is read
 * where it is meant to arrive.
 *
 * - An owner, who recites with no other role, sets a live for now, is asked for the microphone, begins, says where he
 *   is on the printed page, shows an ayah, pauses, goes on, and ends it. His microphone is open exactly while he
 *   recites. Back never ends it by accident.
 * - A «قارئ» begins the live he had set, from his line on ذِكر once it is near; the app is closed while he recites,
 *   and his line is the way back into it.
 * - A build with no voice offers nothing of beginning.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveReciterJourneyTest {

    /** The app's screen as `MainActivity` makes it: the app is drawn from the moment the screen is created. */
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { CompositionLocalProvider(LocalHapticFeedback provides Felt) { App() } }
        }
    }

    /** What the phone was made to feel, in order. */
    private object Felt : HapticFeedback {
        val all = CopyOnWriteArrayList<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            all += hapticFeedbackType
        }
    }

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null

    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val listener = house.phone("a-listener")

    // The service gives a live's reciter leave to speak with his pass, so his phone has it from the start.
    private val voice = FakeVoice().apply {
        joinsWithLeave = true
        onThisNetwork = true
        microphone.value = 0.4f
    }
    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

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
        closeTheApp()
    }

    @Test
    fun an_owner_sets_a_live_for_now_begins_it_recites_pauses_and_ends_it_and_a_listener_follows() {
        start(Cast.owner)
        setsALiveForNow()
        allowsTheMicrophoneAndBegins()
        saysWhereHeIsAndChoosesAnAyah()
        closesHisMicrophoneAndOpensIt()
        isNudgedAndReadsOn()
        pausesAndGoesOn()
        letsSomeoneSpeakInTheBreak()
        answersAQuestionInTheBreak()
        readsAndWritesInTheChat()
        losesHisMicrophoneAndOpensIt()
        endsIt()
        // Whoever holds a role is never counted, and nothing of a live is counted yet.
        assertEquals(emptyList(), sent.events.filter { "live" in it })
    }

    private fun setsALiveForNow() {
        tap(DHIKR)
        see("لك أن تتلو في البيت")
        tap("بث جديد")

        // S1: «الآن» is chosen already; a title is all that is missing.
        see("ماذا ستقرأ؟")
        compose.onNode(hasSetTextAction()).performTextInput(TITLE)
        scrollTo(NEXT)
        tap(NEXT)
    }

    private fun allowsTheMicrophoneAndBegins() {
        // S2: the check, with the microphone's leave asked for by a press. Nothing is on air.
        see(CHECK)
        see("لا يبدأ البث دون الميكروفون.")
        val live = setLive()
        assertEquals(Phase.AboutToBegin, card(live)?.phase)
        assertEquals(VoiceState.Left, voice.state.value)
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        // The voice server is on the house's Wi-Fi: this phone needs no leave for it, and the check says so.
        see("مسموح بالوصول إلى الجهاز الذي يحمل صوتك.")
        tap("اسمح")
        // Her microphone is measured for the check that is in front, in no room.
        see("تكلّم لترى المستوى ، ولا يُرسل شيء بعد.")
        assertTrue(voice.isChecked)
        assertEquals(VoiceState.Left, voice.state.value)
        // What he announced begins here, and so does the live.
        see("تبدأ من")
        see("الفاتحة ١")
        assertFalse(lit)

        // S3: on air, heard, and the screen stays lit.
        tap(BEGIN)
        see("مباشر ، تلاوة")
        see(MIC_OPEN)
        until { inVoice()?.microphoneOpen == true }
        assertTrue(lit, "he reads from the page: the phone does not dim over it")
        runBlocking { listener.lives.ask(live, PresenceAsk.Enter()) }
        assertEquals(Phase.Reciting, seen().phase)
        assertFalse(voice.isChecked, "the live has the microphone now")
        see("واحد يستمع")
        assertEquals(Ayah(1, 1), seen().place, "who enters is shown where he begins")
    }

    private fun saysWhereHeIsAndChoosesAnAyah() {
        // One press on an ayah of the printed page is where he is; a finger held on one has its two acts (S3b).
        see("موضعك عند المستمعين: الفاتحة ١")
        pressAyah(2)
        see("موضعك عند المستمعين: الفاتحة ٢")
        assertEquals(Ayah(1, 2), seen().place, "the listener is shown where he is")
        pressAyah(5, held = true)
        see("أنا هنا")
        tap("اعرضها")
        see("الفاتحة ٥ تُعرض للمستمعين في الاستراحة القادمة.")
        assertEquals(Ayah(1, 2), seen().place, "and nothing of that before the break")

        // Back asks, and «تراجع» goes on.
        back()
        see(END_TITLE)
        tap("تراجع")
        gone(END_TITLE)
        assertEquals(Phase.Reciting, seen().phase)
        assertEquals(true, inVoice()?.microphoneOpen)
    }

    /** His own to close and to open, with nothing ended; and whoever listens is shown it. */
    private fun closesHisMicrophoneAndOpensIt() {
        tap("أغلق الميكروفون")
        see("أغلقت ميكروفونك ، فلا يسمعك أحد حتى تفتحه.")
        until { inVoice()?.microphoneOpen == false }
        until { seen().stage.none { it.micOpen } }
        assertEquals(Phase.Reciting, seen().phase)
        tap(OPEN_MIC)
        see(MIC_OPEN)
        until { seen().stage.single().micOpen }
    }

    /** S3c: a moderator hears a mistake. The phone is felt once, one line says whose, and reading on clears it. */
    private fun isNudgedAndReadsOn() {
        val khalid = house.phone("khalids-phone")
        val asks = { ask: Ask -> runBlocking { assertIs<Answer.Done<*>>(khalid.lives.ask(setLive(), ask)) } }
        runBlocking { khalid.signInAs(Cast.moderator) }
        asks(PresenceAsk.Enter())
        Felt.all.clear()
        asks(PlaceAsk.Nudge(Ayah(1, 2), word = 2))
        see("\u2068خالد\u2069 ، مشرف: نكزة عند هذه الكلمة.")
        assertEquals(listOf(HapticFeedbackType.LongPress), Felt.all.toList())
        tap("تمّ")
        gone("\u2068خالد\u2069 ، مشرف: نكزة عند هذه الكلمة.")

        runBlocking { house.pass(10.seconds) }
        asks(PlaceAsk.Nudge(Ayah(1, 2)))
        see("\u2068خالد\u2069 ، مشرف: نكزة عند الآية ٢.")
        pressAyah(3)
        gone("\u2068خالد\u2069 ، مشرف: نكزة عند الآية ٢.")
        pressAyah(2)
        see("موضعك عند المستمعين: الفاتحة ٢")
        asks(PresenceAsk.Leave)
    }

    private fun pausesAndGoesOn() {
        // S4: the break. His microphone is closed, and the listener is shown the ayah he chose, then another.
        tap(PAUSE)
        see("مباشر ، استراحة")
        see("الفاتحة ٥ معروضة للمستمعين. اضغط آية أخرى لتعرضها.")
        until { inVoice()?.microphoneOpen == false }
        assertEquals(Phase.Break, seen().phase)
        assertEquals(Ayah(1, 5), seen().place)
        pressAyah(6)
        see("الفاتحة ٦ معروضة للمستمعين. اضغط آية أخرى لتعرضها.")
        assertEquals(Ayah(1, 6), seen().place)
        // He may speak there too, and does it by opening his microphone himself.
        tap(OPEN_MIC)
        see("ميكروفونك مفتوح ، ويسمعك المستمعون.")
        until { seen().stage.single().micOpen }

        // The play: he recites on, and is heard again.
        tap("أكمل التلاوة")
        see("مباشر ، تلاوة")
        until { inVoice()?.microphoneOpen == true }
        see("موضعك عند المستمعين: الفاتحة ٢")
    }

    /** S5: a hand raised while she recites waits for the break. Accepted, its person speaks, and is silent at play. */
    private fun letsSomeoneSpeakInTheBreak() {
        val sara = house.phone("saras-phone")
        val asks = { ask: Ask -> runBlocking { assertIs<Answer.Done<*>>(sara.lives.ask(setLive(), ask)) } }
        runBlocking { sara.signInAs(Cast.sara) }
        asks(PresenceAsk.Enter())
        asks(StageAsk.RaiseHand)
        gone("المصحف")
        tap(PAUSE)
        goTo("الغرفة ١")
        see("على المنصة")
        see("سارة")
        tap("اقبل الطلب: ⁨سارة⁩")
        see("لا طلبات انضمام الآن")
        see("٢ من ٩")
        asks(StageAsk.OpenMic)
        until { seen().stage.any { it.person == Cast.sara.id && it.micOpen } }
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك ، ويغلق ميكروفونات غيرك")
        // The way back from the room is the page, and the play is there in both.
        back()
        gone("على المنصة")
        tap("أكمل التلاوة")
        see("مباشر ، تلاوة")
        until { seen().stage.none { it.person == Cast.sara.id && it.micOpen } }
        until { inVoice()?.microphoneOpen == true }
        gone("المصحف")
    }

    /**
     * S6 and S6b: what was asked while she recites waits for the break; its ayah is shown to whoever listens, on its
     * own page, and at the play she is on the page she stopped at.
     */
    private fun answersAQuestionInTheBreak() {
        val nour = house.phone("nours-phone")
        runBlocking {
            nour.signInAs(Cast.nour)
            assertIs<Answer.Done<*>>(nour.lives.ask(setLive(), PresenceAsk.Enter()))
            val subject = assertIs<LiveLink.In>(nour.lives.state.value).seen.subjects.first()
            assertIs<Answer.Done<*>>(nour.lives.ask(setLive(), PlaceAsk.AskAbout(Ayah(2, 30), subject.id)))
        }
        see("الصفحة ١")
        tap(PAUSE)
        goTo("الأسئلة ١")
        see("أسئلة الآيات")
        val asked = hasContentDescription("البقرة ٣٠ ، سؤال واحد", substring = true) and button
        until { compose.onAllNodes(asked).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(asked).performClick()
        until { seen().place == Ayah(2, 30) }
        see("القائمة")
        see("الصفحة ٦")
        gone("الصفحة ١")
        // Nothing else was asked: there is no next, and the way back is the list.
        tap("القائمة")
        see("أسئلة الآيات")
        tap("أكمل التلاوة")
        see("مباشر ، تلاوة")
        see("الصفحة ١")
        gone("الصفحة ٦")
        until { inVoice()?.microphoneOpen == true }
    }

    /**
     * S3d, S5 and M6: she turns the chat on while she recites and reads it over her page, answers from the room in the
     * break, takes a message away, and her play closes it for everyone.
     */
    private fun readsAndWritesInTheChat() {
        val omar = house.phone("omars-phone")
        val asks = { ask: Ask -> runBlocking { assertIs<Answer.Done<*>>(omar.lives.ask(setLive(), ask)) } }
        runBlocking { omar.signInAs(Cast.omar) }
        asks(PresenceAsk.Enter())
        val chat = hasContentDescription("المحادثة") and button
        until { compose.onAllNodes(chat).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(chat).performClick()
        see("المحادثة مغلقة")
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).performClick()
        until { seen().chatOpen }
        asks(ChatAsk.Write(MessageId("theirs"), "الصوت واضح من هنا"))
        val read = hasContentDescription("الصوت واضح من هنا", substring = true)
        until { compose.onAllNodes(read).fetchSemanticsNodes().isNotEmpty() }
        // Back closes what is on top: the message's menu, then the sheet, and the page is under it as it was.
        compose.onNode(hasContentDescription("خيارات الرسالة", substring = true) and button).performClick()
        see("أوقف الكتابة حتى نهاية البث")
        back()
        gone("أوقف الكتابة حتى نهاية البث")
        assertTrue(compose.onAllNodes(read).fetchSemanticsNodes().isNotEmpty())
        back()
        until { compose.onAllNodes(read).fetchSemanticsNodes().isEmpty() }

        tap(PAUSE)
        goTo("الغرفة ٢")
        see("المحادثة مفتوحة للجميع")
        compose.onNode(hasSetTextAction()).performTextInput("أهلًا بكم")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).performClick()
        until { seen().messages.any { it.text == "أهلًا بكم" } }
        val theirs = compose.onAllNodes(hasContentDescription("خيارات الرسالة", substring = true) and button)
        until { theirs.fetchSemanticsNodes().size == 2 }
        // The list is laid out from its end: her own is the first of the two, and theirs is over it.
        theirs[1].performClick()
        tap("احذف الرسالة")
        until { seen().messages.none { it.text == "الصوت واضح من هنا" } }
        tap("أكمل التلاوة")
        until { !seen().chatOpen }
        see("مباشر ، تلاوة")
        until { inVoice()?.microphoneOpen == true }
    }

    /** One of the places of a break. */
    private fun goTo(place: String) {
        val tab = hasContentDescription(place) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        until { compose.onAllNodes(tab).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(tab).performClick()
    }

    /** A call takes the microphone: he is told at once, and opens it himself. */
    private fun losesHisMicrophoneAndOpensIt() {
        voice.muted()
        see("لا يسمعك أحد")
        see("أغلق شيء آخر ميكروفونك.")
        tap(OPEN_MIC)
        see(MIC_OPEN)
        gone("لا يسمعك أحد")
    }

    private fun endsIt() {
        // S7: from the ⋯, with what is true today, and then the live is over for everyone.
        runBlocking { house.pass(42.minutes) }
        tap(END)
        see(END_TITLE)
        see("٤٢ دقيقة")
        compose.onAllNodes(hasText(END) and button).onLast().performClick()
        see("انتهى البث")
        until { voice.state.value == VoiceState.Left }
        assertEquals(Phase.Ended, seen().phase)
        assertFalse(lit)
        tap("حسنًا")
        see("لك أن تتلو في البيت")
        until { phone.lives.state.value == LiveLink.Out }
    }

    @Test
    fun a_reciter_begins_the_live_he_had_set_when_it_is_near_and_returns_to_it_after_the_app_was_closed() {
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        start(Cast.reciter)
        tap(DHIKR)
        see("بثك القادم: اليوم ٦:٢٠ م")
        assertFalse(shows(READY), "its time has not come")
        runBlocking { house.pass(10.minutes) }
        see("بثك جاهز: تلاوة المساء")
        tap(READY)
        see(CHECK)
        see("تلاوة المساء ، الحزب ٣ ، البقرة ١٤٢ إلى ٢٠٢")
        // Back from the check begins nothing.
        back()
        see(READY)
        assertEquals(Phase.AboutToBegin, card(house.scriptedLive)?.phase)
        tap(READY)
        tap(BEGIN)
        see("مباشر ، تلاوة")
        see(MIC_OPEN)
        // The Mushaf opens at the portion he announced.
        see("الصفحة ٢٢")

        // A moderator is in it, so that it waits; and the app is closed under him.
        val moderator = house.phone("a-moderator")
        runBlocking {
            moderator.signInAs(Cast.moderator)
            moderator.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        }
        closeTheApp()
        runBlocking { phone.lives.ask(house.scriptedLive, PresenceAsk.Leave) }
        runBlocking { house.pass(20.seconds) }
        assertEquals(Phase.ReciterAway, assertIs<LiveLink.In>(moderator.lives.state.value).seen.view.phase)

        start(signIn = null)
        tap(DHIKR)
        see("بثك مباشر الآن: تلاوة المساء")
        tap("عُد إلى بثك")
        see("مباشر ، استراحة")
        see("ميكروفونك مغلق")
        tap("أكمل التلاوة")
        see(MIC_OPEN)
        assertEquals(Phase.Reciting, assertIs<LiveLink.In>(moderator.lives.state.value).seen.view.phase)
    }

    @Test
    fun a_build_with_no_voice_offers_nothing_of_beginning() {
        start(Cast.reciter, heard = false)
        tap(DHIKR)
        runBlocking { house.pass(10.minutes) }
        see("لك دور القارئ في البيت")
        assertFalse(shows(READY))
        tap("بث جديد")
        see("ماذا ستقرأ؟")
        listOf("الآن", "لاحقًا", NEXT).forEach { assertFalse(shows(it), "«$it» is offered") }
        scrollTo(
            "بدء البث من التطبيق يأتي مع الصوت ، في إصدار قادم. " +
                "الآن تحدّد الموعد ، فيظهر في المواعيد ويُذكَّر به من طلب.",
        )
    }

    // ---- What the service and the voice hold

    /** The live as the listener's phone is sent it. */
    private fun seen(): LiveView = assertIs<LiveLink.In>(listener.lives.state.value).seen.view

    private fun inVoice(): InVoice? = (voice.state.value as? VoiceState.In)?.now

    private fun cards() = assertIs<ScheduleState.Known>(phone.schedule.state.value).lives

    private fun card(live: LiveId) = cards().firstOrNull { it.id == live }

    private fun setLive(): LiveId = cards().single { it.title == TITLE }.id

    // ---- The app

    private fun start(signIn: CastMember?, heard: Boolean = true) {
        if (signIn != null) runBlocking { phone.signInAs(signIn) }
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    if (heard) single<Voice> { voice }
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
        see(QURAN)
    }

    private fun closeTheApp() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    // ---- The steps

    /**
     * What says [label]. The reciter's «ابدأ» is a button of that word alone: the card «تلاوة اليوم» ends with the
     * same word before the reading is begun, among its own.
     */
    private fun saying(label: String): SemanticsMatcher = if (label == READY) {
        hasTextExactly(label)
    } else {
        hasText(label) or hasContentDescription(label) or hasStateDescription(label)
    }

    private fun shows(label: String): Boolean = compose.onAllNodes(saying(label)).fetchSemanticsNodes().isNotEmpty()

    private fun see(label: String) = compose.waitUntil("«$label»", WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil("no «$label»", WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT) {
        compose.waitForIdle()
        condition()
    }

    private fun tap(label: String) {
        val pressed = (if (label == READY) saying(label) else hasText(label) or hasContentDescription(label)) and button
        compose.waitUntil("the button «$label»", WAIT) {
            compose.onAllNodes(pressed).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(pressed).onLast().performClick()
        compose.waitForIdle()
    }

    private fun scrollTo(label: String) {
        compose.onAllNodes(hasText(label)).onLast().performScrollTo()
    }

    /** A press on ayah [number] of الفاتحة, or a finger [held] on it, as a screen reader's activation does it. */
    private fun pressAyah(number: Int, held: Boolean = false) {
        val ayah = hasContentDescription("الفاتحة ، الآية ${'٠' + number}", substring = true)
        compose.waitUntil("ayah $number", WAIT) { compose.onAllNodes(ayah).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(ayah).onLast().performSemanticsAction(
            if (held) SemanticsActions.OnLongClick else SemanticsActions.OnClick,
        )
        compose.waitForIdle()
    }

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val TITLE = "تلاوة الليل"
        const val NEXT = "التالي: فحص الصوت"
        const val CHECK = "فحص قبل البث"
        const val READY = "ابدأ"
        const val BEGIN = "ابدأ البث"
        const val PAUSE = "أوقف للاستراحة"
        const val MIC_OPEN = "ميكروفونك مفتوح"
        const val OPEN_MIC = "افتح الميكروفون"
        const val END = "أنهِ البث"
        const val END_TITLE = "أنهِ البث؟"
        const val WAIT = 30_000L
    }
}
