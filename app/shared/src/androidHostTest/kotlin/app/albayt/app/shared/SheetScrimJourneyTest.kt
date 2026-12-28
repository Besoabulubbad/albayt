package app.albayt.app.shared

import android.content.Context
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.MushafFonts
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Behind a sheet the whole screen is dimmed, the strip behind the phone's status bar too (docs/specs/screens.md,
 * "Every shape of screen", sheets). The real shell on a phone with a status bar: the test's phone has none of its
 * own, so the window is told of one as Android tells it, and the page is first seen to stand under it. Then a sheet
 * of قُرآن's index and one of the reader, where the light strip was seen (0.11.0 on the emulator).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SheetScrimJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin { modules(appModules + module { single<Context> { app } }) }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking {
            GlobalContext.get().get<PrepareQuran>()()
            // The reader's one question about mobile data is a sheet of its own; here it was answered long ago.
            GlobalContext.get().get<MushafFonts>().answer(allow = false)
        }
        see(QURAN)
        withAStatusBar()
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_scrim_of_a_sheet_of_the_index_reaches_the_top_of_the_screen() {
        tap(QURAN)
        see(FIRST_SURAH)
        assertUnderTheStatusBar(MENU)
        tap(MENU)
        see(DOWNLOADS)
        assertTheWholeScreenIsDimmed()
        // A tap on the strip is a tap beside the sheet: it closes it.
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { click(Offset(width / 2f, 2f)) }
        gone(DOWNLOADS)
    }

    @Test
    fun the_scrim_of_the_reader_s_settings_reaches_the_top_of_the_screen() {
        tap(QURAN)
        tap(FIRST_SURAH)
        see(OF_ALL)
        assertUnderTheStatusBar(READING_SETTINGS)
        tap(READING_SETTINGS)
        see(PAGE_COLOUR)
        assertTheWholeScreenIsDimmed()
    }

    /** Tells the window of a status bar [STRIP] tall, as Android does when the app is drawn behind the bars. */
    private fun withAStatusBar() {
        compose.runOnUiThread {
            val strip = (STRIP * compose.activity.resources.displayMetrics.density).toInt()
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, strip, 0, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.findViewById<View>(android.R.id.content), insets)
        }
        compose.waitForIdle()
    }

    /** The page's own top bar stands under the strip: the status bar is there for the app. */
    private fun assertUnderTheStatusBar(control: String) {
        val top = compose.onAllNodes(named(control)).onFirst().getBoundsInRoot().top
        assertTrue(top >= STRIP.dp, "«$control» is at $top, not under a status bar of $STRIP")
    }

    /** The scrim is the one thing to press that says nothing: it begins at the very top of the screen. */
    private fun assertTheWholeScreenIsDimmed() {
        val quiet = hasClickAction() and
            SemanticsMatcher.keyNotDefined(SemanticsProperties.Text) and
            SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
        val scrims = compose.onAllNodes(quiet)
        val tops = scrims.fetchSemanticsNodes().indices.map { scrims[it].getBoundsInRoot().top }
        assertEquals(listOf(0.dp), tops, "the scrim's top")
    }

    private fun tap(label: String) {
        see(label)
        compose.onAllNodes(named(label)).onFirst().performClick()
    }

    private fun see(label: String) =
        compose.waitUntil(WAIT) { compose.onAllNodes(named(label)).fetchSemanticsNodes().isNotEmpty() }

    private fun gone(label: String) =
        compose.waitUntil(WAIT) { compose.onAllNodes(named(label)).fetchSemanticsNodes().isEmpty() }

    private fun named(label: String) = hasText(label) or hasContentDescription(label)

    private companion object {
        const val QURAN = "قُرآن"
        const val FIRST_SURAH = "الفاتحة"
        const val MENU = "خيارات أخرى"
        const val DOWNLOADS = "التنزيلات"
        const val OF_ALL = "من ٦٠٤"
        const val READING_SETTINGS = "إعدادات القراءة"
        const val PAGE_COLOUR = "لون الصفحة"
        const val WAIT = 10_000L

        /** A phone's status bar, in dp. */
        const val STRIP = 24f
    }
}
