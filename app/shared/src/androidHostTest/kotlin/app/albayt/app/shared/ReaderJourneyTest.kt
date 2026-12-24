package app.albayt.app.shared

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.PrepareQuran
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
import kotlin.test.assertTrue

/**
 * The reader as a person uses it, in the real shell over the real Quran with the app's own parts (design answers,
 * B.6): its top bar leaves by itself and comes back on a tap outside the words, the page's own lines stay, Back
 * leaves at once, and with TalkBack on the bar never leaves.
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

        /** The top bar's three controls, by what a screen reader hears; and the page's own lines. */
        val BAR = listOf("رجوع", "ابحث", "إعدادات القراءة")
        val PAGE = listOf("سورة الفاتحة", PAGE_ONE, OF_ALL)

        /** The design's wait before the bar leaves. */
        const val REST = 4_000L
        const val WAIT = 10_000L
    }
}
