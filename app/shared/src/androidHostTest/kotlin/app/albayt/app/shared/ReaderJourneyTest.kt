package app.albayt.app.shared

import android.content.Context
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.ListeningSettings
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.SleepTimer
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The reader as a person uses it, in the real shell over the real Quran with the app's own parts (design answers,
 * B.6): its top bar leaves by itself and comes back on a tap outside the words, the page's own lines stay, Back
 * leaves at once, and with TalkBack on the bar never leaves.
 *
 * And «إعدادات القراءة» (Q5) in the same shell: «لون الصفحة» is kept and turns the phone's bars to the page's side in
 * the reader only, and the screen is held on only while the reader is the screen in front; and its two listening
 * rows: a sleep timer and an end for «استمع حتى» are chosen in the row's own sheet, the row says so, and the
 * player's settings hold them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class ReaderJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Context = RuntimeEnvironment.getApplication()

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { app } }) }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held:
        // nothing is fetched while the journey walks.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_top_bar_leaves_by_itself_a_tap_on_the_page_bar_brings_it_back_and_back_leaves_at_once() {
        openTheFirstPage()
        BAR.forEach(::see)
        pass(REST)
        BAR.forEach(::gone)
        // The line over the page and the page bar are the page's own: they stay.
        PAGE.forEach { assertTrue(shows(it), "$it stays") }

        compose.onNodeWithText(OF_ALL).performClick()
        BAR.forEach(::see)
        pass(REST)
        BAR.forEach(::gone)

        // Back does not first bring the bar: one press leaves the reader.
        back()
        see(FIRST_SURAH)
        // The index says «الصفحة ١» too, of its first surah; the end of the page bar is the reader's alone.
        gone(OF_ALL)
    }

    @Test
    fun with_talkback_on_the_top_bar_never_leaves_and_turning_it_off_lets_it_leave() {
        val android = shadowOf(app.getSystemService(AccessibilityManager::class.java))
        android.setTouchExplorationEnabled(true)
        openTheFirstPage()
        BAR.forEach(::see)
        pass(REST * 3)
        BAR.forEach { assertTrue(shows(it), "$it stays for a person who cannot tap an empty place") }

        android.setTouchExplorationEnabled(false)
        compose.waitForIdle()
        pass(REST)
        BAR.forEach(::gone)
        android.setTouchExplorationEnabled(true)
        BAR.forEach(::see)
    }

    @Test
    fun the_page_s_colour_is_kept_and_the_phone_s_bars_follow_the_page_in_the_reader_only() {
        openTheFirstPage()
        assertTrue(barsForALightGround(), "a light app, and a page as the app")

        compose.onNodeWithContentDescription(SETTINGS).performClick()
        tap("داكن")
        // The ground behind the phone's bars is now the dark paper, so their icons turn light.
        compose.waitUntil(WAIT) { !barsForALightGround() }
        val kept = runBlocking { GlobalContext.get().get<ReaderSettings>().theme.first() }
        assertEquals(PageTheme.Dark, kept, "kept on the device")
        // The sheet is the app's, not the page's: it is still there, and Back closes it.
        assertTrue(shows("لون الصفحة"))
        back()
        gone("لون الصفحة")

        // Outside the reader nothing of the app's look changed: the bars are the app's again.
        back()
        see(FIRST_SURAH)
        compose.waitUntil(WAIT) { barsForALightGround() }
        tap(FIRST_SURAH)
        see(OF_ALL)
        compose.waitUntil(WAIT) { !barsForALightGround() }
    }

    @Test
    fun the_screen_is_held_on_only_while_the_reader_is_in_front_and_its_switch_is_on() {
        // In the app its parts are made before its first screen. Here the screen came first, so the app is put
        // behind and brought back: from then on the phone's part knows which screen is in front.
        toTheBackground()
        toTheFront()
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see("قُرآن")
        assertFalse(keepsTheScreenOn(), "on the main page the phone sleeps as it is set to")
        tap("قُرآن")
        see(FIRST_SURAH)
        assertFalse(keepsTheScreenOn(), "and in the index")
        tap(FIRST_SURAH)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        compose.waitUntil(WAIT) { keepsTheScreenOn() }

        toTheBackground()
        assertFalse(keepsTheScreenOn(), "the app is no longer in front")
        toTheFront()
        compose.waitUntil(WAIT) { keepsTheScreenOn() }

        // Another page opened over the reader lets go, and coming back to the reader holds again.
        showTheTopBar()
        compose.onNodeWithContentDescription(SEARCH).performClick()
        gone(OF_ALL)
        compose.waitUntil(WAIT) { !keepsTheScreenOn() }
        back()
        see(OF_ALL)
        compose.waitUntil(WAIT) { keepsTheScreenOn() }

        // The switch, in the sheet: off lets go at once, on holds again.
        showTheTopBar()
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        tap(KEEP_ON)
        compose.waitUntil(WAIT) { !keepsTheScreenOn() }
        tap(KEEP_ON)
        compose.waitUntil(WAIT) { keepsTheScreenOn() }
        back()
        gone(KEEP_ON)

        // Leaving the reader lets go.
        back()
        see(FIRST_SURAH)
        compose.waitUntil(WAIT) { !keepsTheScreenOn() }
    }

    @Test
    fun a_sleep_timer_and_an_end_are_chosen_from_the_reading_settings_and_their_rows_say_so() {
        openTheFirstPage()
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        see(SLEEP_TIMER)
        assertTrue(shows("متوقف") && shows("نهاية السورة"), "what holds until the person chooses")

        // The row's choices take the settings' place, and Back comes back to the settings with nothing changed.
        tap(SLEEP_TIMER)
        see(HALF_AN_HOUR)
        gone(PAGE_COLOUR)
        back()
        see(PAGE_COLOUR)
        gone(HALF_AN_HOUR)
        assertTrue(shows("متوقف"))

        tap(SLEEP_TIMER)
        tap("١٥ دقيقة")
        // The settings again, and the row says what was chosen.
        see(PAGE_COLOUR)
        gone(HALF_AN_HOUR)
        gone("متوقف")
        assertTrue(shows("١٥ دقيقة"))
        val settings = GlobalContext.get().get<ListeningSettings>()
        assertEquals(SleepTimer.Fifteen, runBlocking { settings.sleepTimer.first() }, "the player's settings hold it")

        tap(LISTEN_UNTIL)
        tap("نهاية الحزب")
        see(PAGE_COLOUR)
        gone("نهاية الربع")
        gone("نهاية السورة")
        assertTrue(shows("نهاية الحزب"))
        assertEquals(ListenUntil.HizbEnd, runBlocking { settings.until.first() })

        // One Back closes the settings: the choices are not left open under them.
        back()
        gone(PAGE_COLOUR)
        see(OF_ALL)
    }

    /** The top bar may have left by itself meanwhile: a tap on the page bar brings it back. */
    private fun showTheTopBar() {
        if (!shows(SETTINGS)) compose.onNodeWithText(OF_ALL).performClick()
        see(SETTINGS)
    }

    /** Whether the phone's bars are drawn for a light ground: dark icons. */
    private fun barsForALightGround(): Boolean {
        val window = compose.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    private fun keepsTheScreenOn(): Boolean =
        compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0

    private fun toTheBackground() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
    }

    private fun toTheFront() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
    }

    /** From the main page to page 1, with the reader's one question on mobile data answered. */
    private fun openTheFirstPage() {
        compose.setContent { App() }
        // The app prepares القرآن behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        tap("قُرآن")
        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing. While the question is open the bar stays; its wait starts when the sheet is closed.
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
    }

    private fun pass(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val FIRST_SURAH = "الفاتحة"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val PAGE_ONE = "الصفحة ١"
        const val OF_ALL = "من ٦٠٤"
        const val SETTINGS = "إعدادات القراءة"
        const val SEARCH = "ابحث"
        const val KEEP_ON = "أبقِ الشاشة مضيئة"
        const val PAGE_COLOUR = "لون الصفحة"
        const val LISTEN_UNTIL = "استمع حتى"
        const val SLEEP_TIMER = "مؤقت النوم"

        /** A choice of the timer that is only in the timer's own sheet while «متوقف» or «١٥ دقيقة» holds. */
        const val HALF_AN_HOUR = "٣٠ دقيقة"

        /** The top bar's three controls, by what a screen reader hears; and the page's own lines. */
        val BAR = listOf("رجوع", "ابحث", "إعدادات القراءة")
        val PAGE = listOf("سورة الفاتحة", PAGE_ONE, OF_ALL)

        /** The design's wait before the bar leaves. */
        const val REST = 4_000L
        const val WAIT = 10_000L
    }
}
