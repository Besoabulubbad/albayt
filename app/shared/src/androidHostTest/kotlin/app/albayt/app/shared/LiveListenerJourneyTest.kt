package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Phase
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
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
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A listener's way into a live and out of it, as a person meets it (design v10 W2, L6, L3a, L3c, L3d, L4a, L6a,
 * L6b, L5; docs/specs/screens/live.md, "The listener's page"), in the real shell over the app's own Quran, with the
 * stand-in for the service bound in the service's place as a developer's build binds it, and its one scripted live
 * stepped. The stand-in runs the real rules, so what the page shows here is what the service will send.
 *
 * - From ذِكر's card, «ادخل البث» opens the live's page; the phone is in the live and is counted; the wheel shows
 *   the place a person set, from the verse data, and follows it; the stage opens as a sheet; a break, the
 *   recitation again, the reciter away and back; and the way back leaves the live.
 * - The person moves the wheel, sees where the reciter is, and returns.
 * - The phone's own connection drops and returns.
 * - The live ends while a member is in it: the page says so, and opens the schedule in its place.
 * - A build with no service has no way into a live.
 *
 * Nothing here plays a sound, and nothing of a live is counted: both come with the next piece.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveListenerJourneyTest {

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
    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val offersMoves = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)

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
    fun a_visitor_enters_the_live_from_its_card_follows_it_through_a_break_and_leaves() {
        start()
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        see(EVENING)
        tap(JOIN)

        // L3a: the live's own page. The phone is in the live, and is counted like anyone.
        see(FOLLOWING)
        see("مباشر ، تلاوة")
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen.view
        assertEquals(Phase.Reciting, seen.phase)
        see("${digits(seen.listeners)} يستمعون")
        // The place is the one the reciter set, and its verse is the bundled data's own, heard by where it is.
        see("البقرة ١٤٢")
        see("الجزء ٢")
        until { verse(142) }
        until { verse(141) && verse(143) && verse(144) }
        // It is followed with the eye, and nobody touches the phone: the screen is held lit.
        until { lit() }
        // The sound is not in this version, and the page says so.
        see(NO_SOUND)

        // A moderator moves the place, and the wheel rolls.
        step(LiveScript.PLACE_MOVES)
        see("البقرة ١٤٣")
        until { verse(145) }

        // L3c: the stage, from its strip.
        compose.onNode(hasContentDescription(OPEN_STAGE, substring = true) and button).performClick()
        see("في البث")
        see("أثناء التلاوة يُسمع القارئ وحده.")
        back()
        gone("في البث")

        // L4a: a break. The wheel gives way to the fixed ayah, which is the last one recited; the chat is open.
        step(LiveScript.BREAK)
        see("مباشر ، استراحة")
        until { said("آخر آية تُليت ، البقرة ١٤٣ ، ") }
        see("لا رسائل بعد")
        see("اكتب للجميع")
        gone(FOLLOWING)
        until { !lit() }
        // What two people write in it, read by a visitor too.
        step(LiveScript.CHAT)
        until { said("السلام عليكم") && said("الصوت واضح") }

        // The recitation again; then the reciter's connection drops (L6b), and he returns.
        step(LiveScript.RECITING_AGAIN)
        see(FOLLOWING)
        until { lit() }
        // Another app in front, or the screen turned off by its button: nothing is held, until the page is back.
        checkNotNull(screen).pause()
        until { !lit() }
        checkNotNull(screen).resume()
        until { lit() }
        step(LiveScript.RECITER_DROPS)
        see("انقطع اتصال القارئ ، ننتظر عودته")
        until { !lit() }
        step(LiveScript.RECITER_RETURNS)
        see("عاد القارئ")
        gone("انقطع اتصال القارئ ، ننتظر عودته")

        // The way back leaves the live: ذِكر again, and the service no longer holds this phone.
        back()
        see(JOIN)
        until { phone.lives.state.value == LiveLink.Out }
        // Nothing of a live is counted yet: its events join with its sound.
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_") || "screen_name=live," in it })
    }

    @Test
    fun a_member_moves_the_wheel_sees_where_the_reciter_is_and_returns() {
        start(signedIn = Cast.layla)
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see(FOLLOWING)

        // A press on the ayah after the band chooses it (L3d), once the verses are read from the phone.
        until { verse(143) }
        compose.onNode(hasContentDescription("البقرة ١٤٣ ، ", substring = true) and button).performClick()
        see("تتصفّح")
        gone(FOLLOWING)
        until { said("القارئ هنا ، البقرة ١٤٢ ، ") }
        tap("عُد مع القارئ ، الآية ١٤٢")
        see(FOLLOWING)
        gone("تتصفّح")
    }

    @Test
    fun a_member_throws_the_wheel_across_the_app_s_own_quran_and_every_verse_is_there() {
        start(signedIn = Cast.layla)
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see(FOLLOWING)
        until { verse(142) }

        // Thrown on, and on again before it rests, from the band itself.
        repeat(4) { throwOn(up = true) }
        see("تتصفّح")
        until { band() > 150 }
        val far = band()
        assertTrue(verse(far - 1) && verse(far + 1), "ayah $far has the ones beside it")
        see("البقرة ${digits(far)}")

        // The other way, past the reciter.
        repeat(8) { throwOn(up = false) }
        until { band() in 1 until 142 }

        // Twenty seconds without a touch: it is with the reciter again, by itself.
        compose.waitUntil(WAIT) {
            compose.mainClock.advanceTimeBy(1_000)
            shows(FOLLOWING)
        }
        until { band() == 142 }
        gone("تتصفّح")
    }

    /** The ayah of البقرة in the wheel's band: the one that a screen reader is offered to move. 0 while it rolls. */
    private fun band(): Int {
        val nodes = compose.onAllNodes(offersMoves).fetchSemanticsNodes()
        val said = nodes.singleOrNull()?.config?.get(SemanticsProperties.ContentDescription)?.first().orEmpty()
        return Regex("^البقرة ([٠-٩]+) ، ").find(said)?.groupValues?.get(1)
            ?.map { it - ARABIC_INDIC_ZERO }?.fold(0) { number, digit -> number * 10 + digit } ?: 0
    }

    private fun throwOn(up: Boolean) {
        compose.onNode(offersMoves).performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, if (up) -80f else 80f), delayMillis = 10) }
            up()
        }
        compose.waitForIdle()
    }

    /** Whether the phone's screen is held lit by the window in front. */
    private fun lit(): Boolean =
        checkNotNull(screen).get().window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0

    @Test
    fun the_phones_connection_drops_and_returns_and_each_is_said() {
        start()
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see(FOLLOWING)

        // L6a: the pill turns grey, the wheel holds, and the page says on its tint what the cut waits for. This
        // phone, Robolectric's, says itself that it has no network, so the line is the one for that. The recitation
        // is still what is on the page: the screen does not go dark under it.
        runBlocking { phone.dropConnection() }
        see("يُكمل وحده حين يعود الاتصال")
        until { lit() }
        see("متوقف")
        gone("مباشر ، تلاوة")

        runBlocking { phone.comeBack() }
        see("عدت إلى البث")
        see("مباشر ، تلاوة")
        see(FOLLOWING)
    }

    @Test
    fun the_live_ends_while_a_member_is_in_it_and_the_page_opens_the_schedule_in_its_place() {
        start(signedIn = Cast.layla)
        step(LiveScript.RECITER_RETURNS)
        tap(DHIKR)
        tap(JOIN)
        see("مباشر ، استراحة")

        step(LiveScript.ENDS)
        see("انتهى البث")
        gone("مباشر ، استراحة")
        tap(SCHEDULE)
        // «مواعيد البث» stands in the live's place: Back from it is ذِكر, not a live that is over.
        see(DAWN)
        gone("انتهى البث")
        back()
        see("البث القادم")
        gone("انتهى البث")
    }

    @Test
    fun a_build_with_no_service_has_no_way_into_a_live() {
        start(service = false)
        tap(DHIKR)
        see("تلاوة اليوم")
        listOf(JOIN, "البث المباشر", NO_SOUND).forEach { words -> assertTrue(!shows(words), "«$words» is on ذِكر") }
    }

    /** L3e and L3f: a question about the ayah the wheel holds, sent, taken back, and sent again. */
    @Test
    fun a_member_asks_about_an_ayah_takes_it_back_and_asks_again() {
        start(signedIn = Cast.layla)
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see("البقرة ١٤٢")
        tap("اسأل عن الآية ١٤٢")
        see("سؤالك عن البقرة ١٤٢")
        choose("معنى كلمة")
        tap("أرسل السؤال")
        gone("سؤالك عن البقرة ١٤٢")
        see("تراجع")
        until { asked().isNotEmpty() }
        assertEquals(listOf(142), asked().map { it.ayah.ayah })
        tap("تراجع")
        until { asked().isEmpty() }

        tap("اسأل عن الآية ١٤٢")
        choose("معنى كلمة")
        tap("أرسل السؤال")
        until { asked().isNotEmpty() }
        // It is theirs to see: the subject is not offered twice, and the other one is.
        tap("اسأل عن الآية ١٤٢")
        see("أُرسل من قبل")
        choose("في التلاوة")
        tap("أرسل السؤال")
        until { asked().size == 2 }
    }

    /** What this person asked, as the live says it to them. */
    private fun asked() = assertIs<LiveLink.In>(phone.lives.state.value).seen.view.me.asked

    private fun choose(subject: String) {
        val option = hasText(subject) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        compose.waitUntil("the subject «$subject»", WAIT) {
            compose.onAllNodes(option).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(option).performClick()
        compose.waitForIdle()
    }

    // ---- The app

    private fun start(signedIn: CastMember? = null, service: Boolean = true) {
        if (signedIn != null) runBlocking { phone.signInAs(signedIn) }
        startKoin {
            modules(
                appModules + listOfNotNull(standInModule(house, PHONE).takeIf { service }) + module {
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

    // ---- The steps

    /** The scripted live is taken as far as [name], by its own people. */
    private fun step(name: String) {
        runBlocking { house.script.stepTo(name) }
        compose.waitForIdle()
    }

    private fun digits(number: Int): String = number.toString().map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")

    /** Whether something on the page is heard as beginning with [words]. */
    private fun said(words: String): Boolean =
        compose.onAllNodes(hasContentDescription(words, substring = true)).fetchSemanticsNodes().isNotEmpty()

    /** Whether ayah [number] of البقرة is on the page, heard by where it is and then its own words. */
    private fun verse(number: Int): Boolean = said("البقرة ${digits(number)} ، ")

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        val pressed = compose.onAllNodes(hasText(text) and button).fetchSemanticsNodes().size
        // A button is read as one with its words; a word that is no button is pressed as it stands.
        if (pressed > 0) {
            compose.onAllNodes(hasText(text) and button).onLast().performClick()
        } else {
            compose.onNodeWithText(text).performClick()
        }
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
        const val DHIKR = "ذِكر"
        const val EVENING = "تلاوة المساء"
        const val DAWN = "تلاوة الفجر"
        const val JOIN = "ادخل البث"
        const val FOLLOWING = "يتبع القارئ"
        const val SCHEDULE = "مواعيد البث"
        const val OPEN_STAGE = "اضغط لترى من في البث"
        const val NO_SOUND = "الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة."
        const val ARABIC_INDIC_ZERO = '٠'
        const val WAIT = 30_000L
    }
}
