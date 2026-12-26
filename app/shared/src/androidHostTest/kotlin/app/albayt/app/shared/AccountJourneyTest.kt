package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Role
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.runBlocking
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

/**
 * An account as a person meets it (design v10 A1, A1b, A1c, A4, A4b, A7, A9; docs/specs/screens/account.md), in the
 * real shell, with the stand-in for the service bound in the service's place as a developer's build binds it
 * (docs/specs/realtime.md, "What is bound"): signing in from the main page, choosing the name people see, changing
 * the picture and the name, the app closed and opened, signing out; a person who holds a role; a phone with no
 * connection; and a visitor who only wanted الإعدادات.
 *
 * No published build shows any of this: `NavigationJourneyTest` walks the same pages over the app's own modules,
 * which bind no service, and finds none of it.
 *
 * The app's process is closed and opened as `NotesKilledJourneyTest` does it: a new object graph and a new screen.
 * What stays is the house, which stands for the service, and with it the sign-in this phone holds, as an
 * implementation that keeps a sign-in across starts must (the seam's promise, "signed in starts signed in").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountJourneyTest {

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

    /** The service, which outlives the app's process. Google signs in a newcomer; Apple one of the house. */
    private val house = StandInHouse()
    private val phone = house.phone(PHONE).holds(Cast.newcomer, SignInProvider.Google)

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_person_signs_in_chooses_a_name_and_a_picture_closes_the_app_and_is_still_there_then_signs_out() {
        val sent = RecordingSink()
        start(sent)
        signsInForTheFirstTimeAndChoosesHerName()
        val number = digits(account().number.digits)
        see("رقم الحساب $number")
        choosesAPictureAndChangesHerName()

        // The main page's head is her circle now (H1): it says «حسابي» aloud, and «دخول» is gone.
        back()
        see(QURAN)
        gone(SIGN_IN)
        until { shows(ACCOUNT) }
        until { "screen_view{screen_name=picture, from=sign_in}" in sent.events }
        assertTrue("sign_in_prompt{reason=account}" in sent.events)
        assertTrue("sign_in_result{result=done, provider=google}" in sent.events)
        assertTrue("screen_view{screen_name=sign_in, from=main}" in sent.events)

        // The app is closed and opened: she is still signed in, from the first frame.
        closed()
        start(RecordingSink())
        see(QURAN)
        gone(SIGN_IN)
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        see("ريم")
        see("رقم الحساب $number")
        gone("اختر اسمًا يراه الناس")

        signsOutAfterBeingAsked()
        back()
        see(SIGN_IN)
        // Nothing of the account was deleted: signing in again finds it, with its name and its picture.
        tap(SIGN_IN)
        tap(GOOGLE)
        see("ريم")
        see("رقم الحساب $number")
        gone("اختر اسمًا يراه الناس")
        assertEquals(YOUNG_WOMAN_HIJAB, account().picture)
    }

    /** From the main page's «دخول» (H1c) through the sheet (A4) and the name people see (A4b) to حسابي (A1). */
    private fun signsInForTheFirstTimeAndChoosesHerName() {
        see(QURAN)
        tap(SIGN_IN)
        see("ادخل لتسأل وتشارك")
        see(
            "القراءة والتلاوة والإذاعة والاستماع للبث بلا حساب. " +
                "الحساب للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام.",
        )
        see(APPLE)
        see(
            "نحفظ الاسم الذي تختاره ، وصورتك ، وبريد دخولك ، وأسئلتك. " +
                "كل ما نحفظه مكتوب في «ما نحفظه عنك». بدخولك تقبل قواعد البيت.",
        )

        // A first sign-in: the name people see is asked for, over a حسابي that shows nothing of the account yet.
        tap(GOOGLE)
        see("اختر اسمًا يراه الناس")
        see("يظهر في المحادثة وعلى المنصة. اسمك الكامل وبريدك لا يراهما الناس.")
        see("من حرفين إلى ٣٠ حرفًا. تغيّره متى شئت من حسابي.")
        gone(SIGN_OUT)
        assertEquals("ريم", typed(), "the field starts with the first name the provider gave")
        field().performTextReplacement("ريم السعيد")
        tap("تابع")

        // حسابي, signed in (A1): the head, the rows whose pages exist, and خروج.
        gone("اختر اسمًا يراه الناس")
        see("ريم السعيد")
        // The stand-in's house begins on 1 January 2027, and she joined today.
        see("في البيت منذ يناير ٢٠٢٧")
        listOf("عدّل", SETTINGS, RULES, ABOUT, SIGN_OUT).forEach(::see)
        gone(SIGN_IN)
        // A member holds no role: no tag beside the name.
        listOf("مالك", "مشرف", "مشرف أول", "قارئ").forEach(::gone)
    }

    /** The circle opens the pictures (A1c), where a press chooses and saves at once; «عدّل» keeps a new name. */
    private fun choosesAPictureAndChangesHerName() {
        compose.onNodeWithContentDescription("صورتك").performClick()
        see("يراها الناس مع اسمك في المحادثة وعلى المنصة. اختر ما يشبهك ، أو شيئًا تحبه.")
        listOf("حرف اسمك", "يظهر ما لم تختر صورة", "رجال", "نساء").forEach(::see)
        compose.onNodeWithContentDescription("شابة بحجاب").performClick()
        until { account().picture == YOUNG_WOMAN_HIJAB }
        back()
        see("ريم السعيد")

        tap("عدّل")
        see("الاسم الذي يراه الناس")
        see("من حرفين إلى ٣٠ حرفًا.")
        assertEquals("ريم السعيد", typed())
        field().performTextReplacement("ريم")
        tap("احفظ")
        gone("الاسم الذي يراه الناس")
        until { account().name == "ريم" }
        see("ريم")
    }

    /** خروج asks first: «ليس الآن» changes nothing, and «خروج» in the question signs out. */
    private fun signsOutAfterBeingAsked() {
        tap(SIGN_OUT)
        see("تخرج من حسابك؟")
        see("ما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك. وتعود إلى حسابك متى دخلت من جديد.")
        tap("ليس الآن")
        gone("تخرج من حسابك؟")
        assertIs<SessionState.SignedIn>(phone.session.state.value)

        tap(SIGN_OUT)
        see("تخرج من حسابك؟")
        compose.onAllNodesWithText(SIGN_OUT).onLast().performClick()
        until { phone.session.state.value is SessionState.SignedOut }
        // The page is a visitor's again, with its way in.
        see("للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام")
        gone("ريم")
        gone(SIGN_OUT)
    }

    @Test
    fun a_person_who_holds_a_role_has_its_tag_and_the_line_in_the_switchs_place_and_is_never_counted() {
        phone.holds(Cast.owner.identity, SignInProvider.Apple)
        val sent = RecordingSink()
        start(sent)
        until { "screen_view{screen_name=main, from=launch}" in sent.events }
        tap(SIGN_IN)
        tap(APPLE)
        see("فاطمة")
        see("مالك")
        assertEquals(Role.Owner, account().role)

        // From the moment she is signed in nothing more is counted, whatever her switch says: not the sign-in's
        // own result, and no screen she opens.
        compose.waitForIdle()
        val before = sent.events.toList()
        assertFalse(before.any { it.startsWith("sign_in_result") }, "$before")
        tap(SETTINGS)
        see("اسمك ، وأسئلتك ، وما نعدّه")
        tap(WHAT_WE_KEEP)
        see("عندنا")
        listOf(
            "الاسم الذي يراه الناس",
            "رقمها بين ٣٦ صورة",
            "رقم حسابك",
            "يراه الملّاك وحدهم",
            "دورك ، ومتى انضممت",
        ).forEach(::see)
        scrollTo("لا نعدّ استخدامك ، لأن لك دورًا في البيت.")
        see("يحفظ هاتفك أنّ لك دورًا ، لا أيّ دور هو ، لئلا يُعدّ استخدامك وهو بلا اتصال.")
        gone(SWITCH)
        compose.waitForIdle()
        assertEquals(before, sent.events, "a person who holds a role is never counted")

        // Closed and opened: she holds her role from the app's first moment, and its opening is not counted.
        closed()
        val again = RecordingSink()
        start(again)
        see(QURAN)
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        see("مالك")
        compose.waitForIdle()
        assertEquals(emptyList(), again.events)
    }

    @Test
    fun a_phone_with_no_connection_says_so_in_the_sheet_and_signs_in_once_it_is_back() {
        phone.holds(Cast.sara.identity, SignInProvider.Apple)
        runBlocking { phone.dropConnection() }
        start(RecordingSink())
        tap(SIGN_IN)
        tap(APPLE)
        see("تعذّر الدخول ، لا اتصال الآن.")
        // The sheet stays, with both ways in, and nobody is signed in.
        see(GOOGLE)
        assertIs<SessionState.SignedOut>(phone.session.state.value)

        runBlocking { phone.comeBack() }
        tap("أعد المحاولة")
        see("سارة")
        gone("تعذّر الدخول ، لا اتصال الآن.")
        see("في البيت منذ مايو ٢٠٢٦")
    }

    @Test
    fun a_visitor_who_closes_the_sheet_finds_the_settings_the_rules_and_the_way_back() {
        start(RecordingSink())
        tap(SIGN_IN)
        see(GOOGLE)
        // The sheet's last line leads to the two pages it names, and Back returns to the sheet.
        tap(WHAT_WE_KEEP)
        see("على هاتفك")
        gone("عندنا")
        back()
        see(GOOGLE)
        compose.onAllNodesWithText(RULES).onLast().performClick()
        see(FIRST_RULE)
        see("بلّغ عمّا يسيء ، واحجب من لا تريد أن ترى رسائله.")
        back()
        see(GOOGLE)

        // Back closes the sheet and leaves the visitor on حسابي, where الإعدادات and «عن البيت» are.
        back()
        gone(GOOGLE)
        listOf(SIGN_IN, SETTINGS, RULES, ABOUT).forEach(::see)
        gone(SIGN_OUT)
        tap(ABOUT)
        see("بيت هادئ للقرآن والذكر. غير ربحي ، بلا إعلانات.")
        tap(RULES)
        see(FIRST_RULE)
        back()
        back()
        // The row «دخول» opens the sheet again.
        tap(SIGN_IN)
        see(GOOGLE)
        back()
        back()
        see(QURAN)
        see(SIGN_IN)
    }

    // ---- The app's process

    /** The app starts in a new process: a new object graph over the same service, and a new screen. */
    private fun start(sink: RecordingSink) {
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Context> { app }
                    single<AnalyticsSink> { sink }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    /** The app is closed: its screen and everything it held in memory are gone. The service is as it was. */
    private fun closed() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        compose.waitForIdle()
        stopKoin()
    }

    // ---- The steps

    /** The account signed in on this phone, as the service holds it. */
    private fun account() = assertIs<SessionState.SignedIn>(phone.session.state.value).account

    private fun digits(latin: String): String = latin.map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")

    private fun field() = compose.onNode(hasSetTextAction()).also {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
    }

    private fun typed(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun scrollTo(text: String) {
        see(text)
        compose.onNodeWithText(text).performScrollTo()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT) {
        compose.waitForIdle()
        condition()
    }

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val SIGN_IN = "دخول"
        const val ACCOUNT = "حسابي"
        const val GOOGLE = "تابع بحساب Google"
        const val APPLE = "تابع بحساب Apple"
        const val SETTINGS = "الإعدادات"
        const val RULES = "قواعد البيت"
        const val ABOUT = "عن البيت"
        const val SIGN_OUT = "خروج"
        const val WHAT_WE_KEEP = "ما نحفظه عنك"
        const val SWITCH = "ساعدنا بتحسين البيت"
        const val FIRST_RULE = "البيت للقرآن وذكر الله."
        const val YOUNG_WOMAN_HIJAB = 10
        const val ARABIC_INDIC_ZERO = '٠'
        const val WAIT = 30_000L
    }
}
