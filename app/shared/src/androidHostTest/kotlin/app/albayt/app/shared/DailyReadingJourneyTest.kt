package app.albayt.app.shared

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyPlace
import app.albayt.core.domain.DailyReadingStore
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.platform.Alarms
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * «تلاوة اليوم» as a person meets it (ADR 0062; docs/specs/screens/daily-reading.md; the board's T0 to T4), in the
 * real shell over the real Quran: from its card on ذِكر to its first opening, «ابدأ», the day's page, the Mushaf in
 * the reading's mode with its two bars, a page turned, the way back, a hizb finished, a recitation's sheet,
 * «أوقات التلاوة», and the page a call opens. The hizbs are the Mushaf's own: the first is its pages 1 to 11.
 *
 * The phone's clock is the real one, so nothing here says which recitation is the next or names the one a reading
 * belongs to: those are the rules' tests.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's pages is drawn into a picture
class DailyReadingJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private val store: DailyReadingStore get() = GlobalContext.get().get()
    private val kept get() = runBlocking { store.kept.first() }

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<AnalyticsSink> { sent }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_reading_is_begun_from_its_card_read_in_the_mushaf_and_found_where_it_was_left() {
        tap(DHIKR)
        // Before the beginning the card says what the reading is.
        see("ثلاث تلاوات في اليوم ، حزب في كل تلاوة.")
        compose.onNode(hasText(DAILY) and button).performClick()

        // The first opening: what it is, three times that no city gave, the way to choose one, and the advice.
        see("من حيث وقفت")
        listOf(
            "٥:٠٠ ص ، مع أول الضوء",
            "٧:٠٠ ص ، بعد الشروق بقليل",
            "٦:٠٠ م ، مع الغروب",
            NO_CITY,
            ADVICE,
        ).forEach(::see)
        assertFalse(shows("الحزب ١"), "no hizb and no count before the beginning")
        assertFalse(kept.begun, "nothing calls before «ابدأ»")

        // «ابدأ» begins the reading in place; the test phone has not let the app notify, so the app asks first.
        compose.onNode(hasText("ابدأ") and button).performClick()
        wait { kept.begun }
        if (shows(LEAVE)) tap("ليس الآن")
        see(TODAY)
        listOf("الحزب ١", "١١ صفحة", "الفاتحة", "الحزب ١ من ٦٠").forEach(::see)

        // The filled button opens the Mushaf at the hizb's first page, with the reading's two bars.
        compose.onNode(hasText("ابدأ الحزب ١") and button).performClick()
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts.
        tap(WIFI_ONLY)
        wait { !shows(WIFI_ONLY) }
        see("، ١ من ١١")
        see("الحزب ١ ، بقي ١٠ صفحات بعد هذه")
        see("تُحسب الصفحة حين تقلبها")

        // A page turned is a page read.
        turnThePage()
        // The reading's own bar stays through the turn: its marks are how the hizb is seen to move.
        see("، ٢ من ١١")
        see("الحزب ١ ، بقي ٩ صفحات بعد هذه")
        wait { kept.place == DailyPlace(hizb = 1, page = 2) }

        // «توقّف هنا» goes back to the reading's page, which says where the person is.
        compose.onNode(hasText("توقّف هنا") and button).performClick()
        see(TODAY)
        see("١ من ١١ صفحة")
        compose.onNode(hasText("تابع من الصفحة ٢") and button).assertExists()

        // And the card on ذِكر says the same, in one sentence.
        back()
        wait { hears("الحزب ١ ، ١ من ١١ صفحة") }
        assertEquals(emptyList(), sent.events.filter { "daily" in it }, "nothing of the reading is counted")
    }

    @Test
    fun a_hizb_finished_in_the_mushaf_closes_it_and_the_page_says_so_with_what_comes_next() {
        // On the first hizb's last page.
        runBlocking { store.update { it.copy(begun = true, place = DailyPlace(hizb = 1, page = 11)) } }
        tap(DHIKR)
        wait { hears("الحزب ١ ، ١٠ من ١١ صفحة") }
        // Ten of its pages are read: the card's press continues in the Mushaf.
        compose.onNode(hasContentDescription(DAILY, substring = true) and button).performClick()
        tap(WIFI_ONLY)
        wait { !shows(WIFI_ONLY) }
        see("، ١١ من ١١")
        see("نهاية الحزب ١")
        see("الحزب ١ ، الصفحة الأخيرة")

        compose.onNode(hasText("أتممت الحزب") and button).performClick()
        see("أتممت الحزب ١")
        see("١١ من ١١ صفحة")
        assertEquals(DailyPlace(hizb = 2), kept.place)
        assertEquals(listOf(1), kept.done.map { it.hizb })
        assertFalse(shows("تُحسب الصفحة حين تقلبها"), "the Mushaf is closed")
        compose.onNode(hasText("اقرأ من الحزب ٢ الآن") and button).assertExists()

        // «أوقات التلاوة» is one press away, and has the place.
        compose.onNode(hasContentDescription(TIMES) and button).performClick()
        see("التلاوات")
        see("الحزب ٢ من ٦٠")

        // Another hizb is chosen from the Mushaf's own sixty, and asked about once before the place moves.
        compose.onNode(hasText("ابدأ من حزب آخر") and button).performScrollTo().performClick()
        see("الجزء ١")
        compose.onNode(hasText("البقرة ، الآية ١٤٢") and button).performClick()
        see("تبدأ من الحزب ٣؟")
        assertEquals(DailyPlace(hizb = 2), kept.place, "the question moves nothing")
        compose.onNode(hasText("ابدأ من هنا") and button).performClick()
        see("الحزب ٣ من ٦٠")
        assertEquals(DailyPlace(hizb = 3), kept.place)
    }

    @Test
    fun a_recitations_sheet_keeps_each_change_and_the_row_says_it() {
        tap(DHIKR)
        compose.onNode(hasText(DAILY) and button).performClick()
        see("من حيث وقفت")
        compose.onNode(hasText("المساء") and button).performScrollTo().performClick()
        see("تلاوة المساء")
        see("يرنّ كمنبّه الساعة حتى تجيب ، ويضيء الشاشة.")
        tap("منبّه")
        wait { kept.times.first { it.id == DailyRules.EVENING }.call == DailyCall.Alarm }
        back()
        // The row's chip says how it calls now.
        wait { hears("تذكير المساء: منبّه") }
        assertFalse(kept.begun, "choosing how a recitation calls begins nothing")
    }

    @Test
    fun the_row_in_settings_names_the_recitations_and_opens_their_page() {
        tap("حسابي")
        tap("الإعدادات")
        see("الفجر ، الصباح ، المساء")
        compose.onNode(hasText(DAILY) and button).performScrollTo().performClick()
        see("التلاوات")
        // The dawn's switch turns it off, and its row says so.
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).onFirst().performClick()
        wait { !kept.times.first { it.id == DailyRules.DAWN }.on }
        see("متوقفة")
        back()
        see("الصباح ، المساء")
        assertFalse(shows("الفجر ، الصباح"))
    }

    @Test
    fun a_call_of_the_reading_opens_the_mushaf_at_the_place_over_the_readings_page() {
        see(DHIKR)
        // A call comes only to a person who has begun.
        runBlocking { store.update { it.copy(begun = true) } }
        listOf("daily", Alarms.READ_NOW).forEach { channel ->
            // The quiet line and an alarm's «اقرأ الآن» alike: the Mushaf in the reading's mode, over the
            // reading's page. Back is that page, and it stays there; Back again is where the person was.
            arrives(channel)
            if (channel == "daily") {
                tap(WIFI_ONLY)
                wait { !shows(WIFI_ONLY) }
            }
            see("، ١ من ١١")
            back()
            see(TODAY)
            see("الحزب ١")
            assertFalse(shows("تُحسب الصفحة حين تقلبها"), "the Mushaf does not open again by itself")
            assertFalse(shows("أتممت الحزب"), "nothing was finished")
            back()
            see(DHIKR)
        }
    }

    @Test
    fun while_a_hizb_is_being_read_the_cards_press_continues_from_its_page() {
        runBlocking { store.update { it.copy(begun = true, place = DailyPlace(hizb = 1, page = 3)) } }
        tap(DHIKR)
        wait { hears("الحزب ١ ، ٢ من ١١ صفحة") }
        compose.onNode(hasContentDescription(DAILY, substring = true) and button).performClick()
        tap(WIFI_ONLY)
        wait { !shows(WIFI_ONLY) }
        see("، ٣ من ١١")
        // Back is the reading's page, then ذِكر.
        back()
        see(TODAY)
        compose.onNode(hasText("تابع من الصفحة ٣") and button).assertExists()
        back()
        wait { hears("الحزب ١ ، ٢ من ١١ صفحة") }
    }

    /** The phone hands the app the tap on a notification, as it does while the app is open. */
    private fun arrives(channel: String) {
        val intent = Intent(compose.activity, ComponentActivity::class.java).putExtra(EXTRA_CHANNEL, channel)
        compose.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(compose.activity, intent)
        }
        compose.waitForIdle()
    }

    /** A swipe over the page, as a hand turns it. The Mushaf opens right to left: the next page comes from the left. */
    private fun turnThePage() {
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { swipeRight() }
        compose.waitForIdle()
    }

    /** Whether something on screen is heard as a sentence that has [part] in it. */
    private fun hears(part: String): Boolean =
        compose.onAllNodes(hasContentDescription(part, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label, substring = true) or hasContentDescription(label))
            .fetchSemanticsNodes().isNotEmpty()

    /** A look that lets the phone's own queue turn first: the pager settles and what is kept comes back. */
    private fun wait(done: () -> Boolean) = compose.waitUntil(WAIT) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(LOOK_MS))
        done()
    }

    private fun see(label: String) = wait { shows(label) }

    private fun tap(label: String) {
        see(label)
        compose.onAllNodes(hasText(label)).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val WAIT = 30_000L
        const val LOOK_MS = 50L
        const val DHIKR = "ذِكر"
        const val DAILY = "تلاوة اليوم"
        const val TIMES = "أوقات التلاوة"
        const val TODAY = "تلاوات اليوم"
        const val LEAVE = "نذكّرك بتلاوتك"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val NO_CITY = "اختر مدينتك"
        const val ADVICE = "نوصي بتلاوتين في اليوم على الأقل"
        const val EXTRA_CHANNEL = "app.albayt.reminder.channel"
    }
}
