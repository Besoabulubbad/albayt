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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import app.albayt.core.live.Role as HouseRole

/**
 * The request to become a reciter as the people who meet it do (ADR 0054; docs/specs/screens/account.md, "The
 * request to recite"), in the real shell, with the stand-in for the service bound in the service's place as a
 * developer's build binds it. The stand-in runs the real rules (`decideRequest`), so what a page may do here is what
 * the service will let it do.
 *
 * - A member writes, leaves, closes the app, returns to what was written, sends, talks and takes the request back.
 * - An owner finds the request in «إدارة البيت», writes, accepts, and reads the line in the record; the person
 *   then reads the answer.
 * - A «مشرف أول» finds the requests in الإعدادات and declines with a sentence; the person reads it, and cannot ask
 *   again for a week, on the page or at the service.
 * - A member, a «مشرف» and a «قارئ» have no way to the requests, and a person who holds a role is not offered to ask.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecitingRequestJourneyTest {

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

    /** The service. Its first moment is Friday, 1 January 2027, at six in the evening of its own clock. */
    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val sent = RecordingSink()

    /** The phone's clock keeps the service's time, so that "today" on a page is the day a thing was done. */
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
    fun a_member_writes_leaves_returns_sends_talks_and_takes_the_request_back() {
        signedIn(Cast.sara)
        start()
        val owner = phoneOf(Cast.owner)

        // حسابي offers it to a member, and the page says what a request is before anything is asked.
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        see("اكتب طلبك ، ويقرؤه الملّاك والمشرف الأول")
        tap(ASK)
        see("اطلب أن تتلو في البيت")
        see("لا يصلك تنبيه بالرد أو برسالة بعد: تجدهما هنا حين تفتح البيت.")
        assertTrue("screen_view{screen_name=reciting_request, from=account}" in sent.events)
        tap("ابدأ الطلب")
        see(QUESTIONS.first())
        QUESTIONS.forEach(::see)
        see("يُرسل مع طلبك توقيت هاتفك: ⁨UTC⁩ ، ليُفهم أي ساعة تقصد.")

        // Three answers, and the page is left: what was typed is kept, and nobody else reads it.
        type(0, FORM.wouldRecite)
        type(1, FORM.lookingFor)
        type(2, FORM.riwayah)
        back()
        see("طلبك أن تتلو")
        see("لم يُرسل بعد")
        until { mine()?.form?.riwayah == FORM.riwayah }
        assertEquals(emptyList(), owner.requests.state.value.toAnswer, "still being written, it is its person's alone")

        // The app is closed and opened: the request is found as it was left.
        closed()
        start()
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        tap("طلبك أن تتلو")
        see(FORM.wouldRecite)
        see(FORM.riwayah)
        // It is not sent before every question has words.
        see("أجب عن الأسئلة الخمسة ليُرسل الطلب.")
        type(3, FORM.recitedBefore)
        type(4, FORM.suitableTimes)
        gone("أجب عن الأسئلة الخمسة ليُرسل الطلب.")
        tapScrolled("أرسل الطلب")
        see("أُرسل طلبك")
        see("أُرسل اليوم ، ٦:٠٠ م.")
        val asked = assertNotNull(owner.requests.state.value.toAnswer).single()
        assertEquals(FORM.copy(timeZone = "UTC"), asked.form, "those who answer read it whole")

        // The conversation: the house writes, and the person reads it on returning to the page, and answers.
        runBlocking { owner.requests.say(Cast.sara.id, "أهلًا بك. متى نكتب إليك؟") }
        back()
        see("في محادثة")
        tap("طلبك أن تتلو")
        see("طلبك في محادثة")
        see("أهلًا بك. متى نكتب إليك؟")
        type(0, "في المساء")
        tapScrolled("أرسل")
        until { mine()?.conversation?.map { it.text } == listOf("أهلًا بك. متى نكتب إليك؟", "في المساء") }
        assertEquals(listOf(false, true), mine()?.conversation?.map { it.byThePerson })

        takesItBackAfterTheQuestion(owner)

        // Counted: the screen's name, and nothing of the request.
        assertTrue(sent.events.none { "request" in it && !it.startsWith("screen_view{") }, "${sent.events}")
    }

    /** Taken back after the one question: «ليس الآن» changes nothing, the other answer deletes it at once. */
    private fun takesItBackAfterTheQuestion(owner: StandInPhone) {
        tapScrolled("اسحب الطلب")
        see("تسحب طلبك؟")
        tap("ليس الآن")
        gone("تسحب طلبك؟")
        assertNotNull(mine())
        tapScrolled("اسحب الطلب")
        see("تسحب طلبك؟")
        tap("اسحب الطلب")
        see("اطلب أن تتلو في البيت")
        see("حُذف طلبك وما كُتب فيه")
        assertNull(mine())
        assertEquals(emptyList(), owner.requests.state.value.toAnswer, "nothing of it can be read")
        back()
        see(ASK)
    }

    @Test
    fun an_owner_answers_from_the_owners_page_and_the_person_reads_the_answer() {
        asks(Cast.nour)
        signedIn(Cast.owner)
        start()
        val counted = sent.events.toList()

        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        // An owner is not offered to ask.
        see(SETTINGS)
        gone(ASK)
        tap(SETTINGS)
        tap(HOUSE)
        see("طلب واحد ينتظر ردًّا")
        tap(REQUESTS)
        see("تنتظر ردًّا")
        see("في البيت منذ أكتوبر ٢٠٢٦")
        see("أُرسل اليوم ، ٦:٠٠ م")
        tap(FORM.wouldRecite)

        // The whole request, as it was written.
        see("طلب تلاوة")
        listOf(FORM.wouldRecite, FORM.lookingFor, FORM.riwayah, FORM.recitedBefore, FORM.suitableTimes).forEach(::see)
        see("لا رسالة بعد.")
        type(0, "أهلًا بك")
        tapScrolled("أرسل")
        until { requestOf(Cast.nour)?.conversation?.map { it.text } == listOf("أهلًا بك") }

        // «اقبل» asks first, and gives the role through the rule that gives any role.
        tapScrolled("اقبل")
        see("تقبل طلب: ${isolated("نور")}؟")
        tap("تراجع")
        gone("تقبل طلب: ${isolated("نور")}؟")
        assertEquals(HouseRole.Member, role(Cast.nour))
        tapScrolled("اقبل")
        see("تقبل طلب: ${isolated("نور")}؟")
        tap("اقبل")
        until { role(Cast.nour) == HouseRole.Reciter }
        see("قُبل هذا الطلب اليوم ، ٦:٠٠ م.")
        see("أُجيب عن الطلب ، فلا يُكتب في محادثته بعدها.")
        gone("اعتذر")

        // The list keeps it among the answered; the owner's page counts none waiting; the record has its line.
        back()
        see("أُجيب عنها")
        gone("تنتظر ردًّا")
        back()
        see("لا طلب ينتظر ردًّا")
        tap(RECORD)
        see("أُعطي دور القارئ إلى: ${isolated("نور")}")
        see("من قِبل: ${isolated("فاطمة")} ، اليوم ، ٦:٠٠ م")
        assertEquals(counted, sent.events, "nothing of these pages is counted")

        // The person opens the app: the answer is on their page, with what the house wrote, and nothing to press.
        becomes(Cast.nour)
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        see("طلبك أن تتلو")
        see("قُبل")
        tap("طلبك أن تتلو")
        see("قُبل طلبك")
        see("قُبل اليوم ، ٦:٠٠ م ، وصار لك دور القارئ.")
        see("أهلًا بك")
        gone("اسحب الطلب")
        gone("أرسل")
    }

    @Test
    fun a_senior_moderator_declines_with_a_sentence_and_the_person_cannot_ask_again_for_a_week() {
        asks(Cast.sara)
        signedIn(Cast.seniorModerator)
        start()

        // A «مشرف أول» has no owner's page: the requests are a row of الإعدادات, under «الأدوار».
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        tap(SETTINGS)
        see("الأدوار")
        see("طلب واحد ينتظر ردًّا")
        tap(REQUESTS)
        tap(FORM.wouldRecite)
        tapScrolled("اعتذر")
        see("تعتذر عن طلب: ${isolated("سارة")}؟")
        type(1, SENTENCE)
        tap("اعتذر")
        until { requestOf(Cast.sara)?.request?.state == RequestState.Declined }
        see("كُتب مع الاعتذار:")
        see(SENTENCE)
        assertEquals(HouseRole.Member, role(Cast.sara))

        // The person reads the sentence and the day, and is offered nothing to press before it.
        becomes(Cast.sara)
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        see("اعتُذر عنه")
        tap("طلبك أن تتلو")
        see("اعتُذر عن طلبك")
        see(SENTENCE)
        see("تستطيع أن تطلب من جديد من يوم ٨ يناير.")
        gone("اطلب من جديد")
        // The service says the same, in the rules' own reason.
        assertEquals(RequestRefusal.NotYet, runBlocking { phone.requests.begin() }.refusalOrNull())

        // A week later, the page offers it and the service takes it.
        runBlocking { house.pass(7.days) }
        back()
        tap("طلبك أن تتلو")
        see("تستطيع أن تطلب من جديد الآن. حين تبدأ طلبًا جديدًا يُحذف هذا الطلب ومحادثته.")
        tapScrolled("اطلب من جديد")
        see(QUESTIONS.first())
        until { mine()?.request?.state == RequestState.BeingWritten }
        assertEquals(RequestForm(), mine()?.form, "a new request begins with nothing of the old one")
    }

    @Test
    fun nobody_else_has_a_way_to_the_requests_and_a_person_who_holds_a_role_is_not_offered_to_ask() {
        asks(Cast.sara)
        signedIn(Cast.moderator)
        start()
        for (person in listOf(Cast.moderator, Cast.reciter, Cast.nour)) {
            if (person != Cast.moderator) becomes(person)
            compose.onNodeWithContentDescription(ACCOUNT).performClick()
            see(SETTINGS)
            // Only a member is offered to ask.
            if (person == Cast.nour) see(ASK) else gone(ASK)
            tap(SETTINGS)
            see("الخصوصية")
            gone(REQUESTS)
            gone(HOUSE)
            back()
            back()
            see(QURAN)
        }
    }

    // ---- The app's process, and the people

    /** [person] is signed in on this phone, as a kept sign-in starts the app. */
    private fun signedIn(person: CastMember) {
        runBlocking { phone.signInAs(person) }
    }

    /** The app starts, with whoever is signed in on this phone. */
    private fun start() {
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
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
        assertIs<SessionState.SignedIn>(phone.session.state.value)
    }

    /** The app is closed: its screen and everything it held in memory are gone. The service is as it was. */
    private fun closed() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        compose.waitForIdle()
        stopKoin()
    }

    /** The person on this phone signs out and [person] signs in; the app is then back on the main page. */
    private fun becomes(person: CastMember) {
        runBlocking {
            phone.session.signOut()
            phone.signInAs(person)
        }
        compose.waitForIdle()
        while (!shows(QURAN)) back()
    }

    /** [member] on a phone of their own. */
    private fun phoneOf(member: CastMember): StandInPhone =
        house.phone("${member.id.value}-phone").also { runBlocking { it.signInAs(member) } }

    /** [member] sends a request, from a phone of their own. */
    private fun asks(member: CastMember) {
        val theirs = phoneOf(member)
        runBlocking {
            theirs.requests.begin()
            theirs.requests.write(FORM)
            theirs.requests.send()
        }
    }

    /** The request of the person on this phone, as the service has it. */
    private fun mine() = phone.requests.state.value.mine

    /** [member]'s request, as the service has it for its own person. */
    private fun requestOf(member: CastMember) =
        house.phone("${member.id.value}-phone").requests.state.value.mine

    private fun role(of: CastMember): HouseRole = assertNotNull(house.accountOf(of)).role

    /** A name as a sentence holds it: set apart from the words around it. */
    private fun isolated(name: String): String = "⁨$name⁩"

    // ---- The steps

    /** Types [words] in the page's field number [field], from the top, brought onto the screen first. */
    private fun type(field: Int, words: String) {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size > field }
        compose.onAllNodes(hasSetTextAction())[field].performScrollTo()
        compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(words)
        compose.waitForIdle()
    }

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words) or hasContentDescription(words)).fetchSemanticsNodes().size

    private fun shows(label: String): Boolean = saying(label) > 0

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    /** A press on the button that says [text]: the last of them, which is a sheet's when one is open. */
    private fun tap(text: String) {
        see(text)
        until { compose.onAllNodes(hasText(text) and button).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(text) and button).onLast().performClick()
        compose.waitForIdle()
    }

    /** A press on a button of a long page, brought onto the screen first. */
    private fun tapScrolled(text: String) {
        see(text)
        until { compose.onAllNodes(hasText(text) and button).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasText(text) and button).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val ACCOUNT = "حسابي"
        const val SETTINGS = "الإعدادات"
        const val HOUSE = "إدارة البيت"
        const val REQUESTS = "طلبات التلاوة"
        const val RECORD = "سجل التغييرات"
        const val ASK = "اطلب أن تتلو"
        const val SENTENCE = "نرجو أن تعود بعد أن تتمّ جزء عمّ."
        const val WAIT = 30_000L

        val QUESTIONS = listOf(
            "ماذا تحب أن تتلو ، ولمن؟",
            "ما الذي تبحث عنه في التلاوة هنا؟",
            "بأي رواية تتلو؟",
            "ماذا تلوت لغيرك من قبل؟",
            "أي الأيام والساعات تناسبك؟",
        )

        /** A request as a person would write it. */
        val FORM = RequestForm(
            wouldRecite = "جزء عمّ ، لمن يبدأ الحفظ",
            lookingFor = "أن أتلو لمن يستمع ويتابع في مصحفه",
            riwayah = "حفص عن عاصم",
            recitedBefore = "في حلقة الحي ، كل أسبوع",
            suitableTimes = "مساء الجمعة والسبت ، بعد العشاء",
        )
    }
}
