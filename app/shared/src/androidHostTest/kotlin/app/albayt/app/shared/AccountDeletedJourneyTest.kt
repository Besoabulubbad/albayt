package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.valueOrNull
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
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * «احذف حسابي» as a person meets it (docs/specs/screens/account.md, "«احذف حسابي»"), in the real shell over the
 * stand-in for the service: the row under خروج, the question and what it says, «ليس الآن», the deletion, the page
 * that is a visitor's after it, the app closed and opened and still signed out, and the same person signing in
 * again to a NEW account, with no name yet and another number. And an owner of the house, who is not offered it.
 *
 * The same flow against the Firebase emulator suite, with Firebase's own library, is `EmulatorFlowTest` of
 * `:core:accounts`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountDeletedJourneyTest {

    /** The app's screen as `MainActivity` makes it. */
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

    /** The service, which outlives the app's process. Google signs in a newcomer; Apple an owner of the house. */
    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
        .holds(Cast.newcomer, SignInProvider.Google)
        .holds(Cast.owner.identity, SignInProvider.Apple)

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_person_deletes_her_account_is_a_visitor_at_once_and_after_a_restart_and_signs_in_to_a_new_one() {
        start()
        tap(SIGN_IN)
        tap(GOOGLE)
        see("اختر اسمًا يراه الناس")
        field().performTextReplacement("ريم")
        tap("تابع")
        see("ريم")
        val first = account()
        see("رقم الحساب ${digits(first.number.digits)}")

        // The row stands under خروج. The question says what goes and what stays, and «ليس الآن» deletes nothing.
        see(SIGN_OUT)
        tap(DELETE)
        see("تحذف حسابك؟")
        see(
            "يُحذف الآن اسمك وصورتك وبريد دخولك ودورك ، ولا يُستعاد شيء منها. " +
                "وإن دخلت بعدها فهو حساب جديد برقم جديد.",
        )
        see(
            "يبقى رقم حسابك محجوزًا بلا صاحب ، وسطور سجلّ الأدوار بعلامة مكان اسمك. وعند Google: نُسخها " +
                "الاحتياطية حتى ١٨٠ يومًا ، وقاعدة البيانات كما كانت قبل ساعة ، وعنوان اتصال دخولك بضعة أسابيع. " +
                "وما على هاتفك يبقى عليه: علاماتك ومجموعاتك وملاحظاتك.",
        )
        tap("ليس الآن")
        gone("تحذف حسابك؟")
        assertIs<SessionState.SignedIn>(phone.session.state.value)

        // «احذف حسابي» in the question deletes: the page is a visitor's, with its way in, and the service has
        // nobody by that number.
        tap(DELETE)
        see("تحذف حسابك؟")
        compose.onAllNodesWithText(DELETE).onLast().performClick()
        until { phone.session.state.value is SessionState.SignedOut }
        gone("تحذف حسابك؟")
        see("للسؤال عن آية ، والكتابة في الاستراحة ، وطلب الانضمام")
        listOf("ريم", SIGN_OUT, DELETE).forEach(::gone)
        assertNull(phone.account.state.value.account)
        val found = runBlocking {
            val owner = house.phone("an-owner").apply { signInAs(Cast.topOwner) }
            owner.house.find(first.number.digits).valueOrNull()
        }
        assertEquals(emptyList(), found, "the service has nobody by that number")

        // Closed and opened: nobody is signed in, from the first frame.
        closed()
        start()
        see(QURAN)
        see(SIGN_IN)
        assertIs<SessionState.SignedOut>(phone.session.state.value)

        // The same Google account signs in again: a new account. Its name is asked for anew, and its number is new.
        tap(SIGN_IN)
        tap(GOOGLE)
        see("اختر اسمًا يراه الناس")
        field().performTextReplacement("ريم")
        tap("تابع")
        val second = account()
        assertNotEquals(first.number, second.number)
        assertNotEquals(first.id, second.id)
        see("رقم الحساب ${digits(second.number.digits)}")
        gone("رقم الحساب ${digits(first.number.digits)}")
    }

    @Test
    fun an_owner_of_the_house_is_not_offered_the_deletion() {
        start()
        tap(SIGN_IN)
        tap(APPLE)
        see("فاطمة")
        see("مشرف عام")
        see(SIGN_OUT)
        gone(DELETE)
    }

    // ---- The app's process

    /** The app starts in a new process: a new object graph over the same service, and a new screen. */
    private fun start() {
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Context> { app }
                    single<AnalyticsSink> { RecordingSink() }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    private fun closed() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        compose.waitForIdle()
        stopKoin()
    }

    // ---- The steps

    private fun account() = assertIs<SessionState.SignedIn>(phone.session.state.value).account

    private fun digits(latin: String): String = latin.map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")

    private fun field() = compose.onNode(hasSetTextAction()).also {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
    }

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT) {
        compose.waitForIdle()
        condition()
    }

    private companion object {
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val SIGN_IN = "دخول"
        const val GOOGLE = "تابع بحساب Google"
        const val APPLE = "تابع بحساب Apple"
        const val SIGN_OUT = "خروج"
        const val DELETE = "احذف حسابي"
        const val ARABIC_INDIC_ZERO = '٠'
        const val WAIT = 30_000L
    }
}
