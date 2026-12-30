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
 * «تلاوة اليوم» as a person meets it (ADR 0062; docs/specs/screens/daily-reading.md), in the real shell over the real
 * Quran: from its card on ذِكر to its page, the first «ابدأ», the Mushaf in the reading's mode with its bar, a page
 * turned, the way back, a recitation's sheet, and the page a call opens. The hizbs are the Mushaf's own: the first
 * is its pages 1 to 11.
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
        // Before the beginning the card names the first hizb and the three recitations.
        see("الفجر ، الصباح ، المساء")
        compose.onNode(hasText(DAILY) and button).performClick()

        // The page: the Mushaf's first hizb, three times that no city gave, and the advice.
        see(TIMES)
        listOf("الحزب ١", "الصفحة ١ من ١١", "الفاتحة", "الفجر", "الصباح", "المساء").forEach(::see)
        listOf("٥:٠٠ ص ، إشعار", "٦:٣٠ ص ، إشعار", "٦:٠٠ م ، إشعار", NO_CITY, ADVICE).forEach(::see)
        assertFalse(kept.begun, "nothing calls before the first «ابدأ»")

        // «ابدأ» opens the Mushaf at the hizb's first page, with the reading's bar.
        compose.onNode(hasText("ابدأ") and button).performClick()
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts.
        tap(WIFI_ONLY)
        wait { !shows(WIFI_ONLY) }
        see("الحزب ١ ، الصفحة ١ من ١١")
        see("تُحسب الصفحة حين تقلبها")
        wait { kept.begun }

        // A page turned is a page read.
        turnThePage()
        see("الحزب ١ ، الصفحة ٢ من ١١")
        wait { kept.place == DailyPlace(hizb = 1, page = 2) }

        // «توقّف هنا» goes back to the reading's page, which says where the person is.
        compose.onNode(hasText("توقّف هنا") and button).performClick()
        see(TIMES)
        see("الصفحة ٢ من ١١")
        compose.onNode(hasText("تابع من الصفحة ٢") and button).assertExists()

        // And the card on ذِكر says the same.
        back()
        see("الصفحة ٢ من ١١")
        assertEquals(emptyList(), sent.events.filter { "daily" in it }, "nothing of the reading is counted")
    }

    @Test
    fun a_recitations_sheet_keeps_each_change_and_the_row_says_it() {
        tap(DHIKR)
        compose.onNode(hasText(DAILY) and button).performClick()
        see(TIMES)
        compose.onNode(hasText("المساء") and button).performScrollTo().performClick()
        see("تلاوة المساء")
        tap("منبّه")
        wait { kept.times.first { it.id == DailyRules.EVENING }.call == DailyCall.Alarm }
        compose.onNode(hasContentDescription("الساعة التالية")).performClick()
        wait { kept.times.first { it.id == DailyRules.EVENING }.own == SEVEN_IN_THE_EVENING }
        back()
        see("٧:٠٠ م ، منبّه")
        // The person's own time has no «مع الشمس», with a city or without one.
        assertFalse(shows("مع الشمس"))
    }

    @Test
    fun a_notification_of_the_reading_opens_its_page_and_an_alarms_read_now_goes_on_to_the_mushaf() {
        see(DHIKR)
        // A call comes only to a person who has begun.
        runBlocking { store.update { it.copy(begun = true) } }
        arrives(channel = "daily")
        see(TIMES)
        see("الحزب ١")

        // «اقرأ الآن» of an alarm: the Mushaf in the reading's mode, over the reading's page. Back is that page,
        // and it stays there; Back again is where the person was.
        arrives(channel = Alarms.READ_NOW)
        tap(WIFI_ONLY)
        wait { !shows(WIFI_ONLY) }
        see("الحزب ١ ، الصفحة ١ من ١١")
        back()
        see(TIMES)
        assertFalse(shows("تُحسب الصفحة حين تقلبها"), "the Mushaf does not open again by itself")
        back()
        see(DHIKR)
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
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val NO_CITY = "الأوقات لا تتبع الشمس بعد"
        const val ADVICE = "حزبان في اليوم: تختم القرآن في شهر."
        const val EXTRA_CHANNEL = "app.albayt.reminder.channel"
        const val SEVEN_IN_THE_EVENING = 19 * 60
    }
}
