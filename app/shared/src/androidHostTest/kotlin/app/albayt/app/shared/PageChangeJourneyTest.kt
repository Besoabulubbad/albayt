package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.platform.MotionSettings
import app.albayt.core.testing.FakeMotionSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import kotlin.test.assertTrue

/**
 * One page gives way to the next in the design's own time (docs/specs/screens.md, "One page gives way to the next").
 * The real shell, with the test's own clock: the navigation library's own change takes 700 ms on Android, and the
 * first two tests fail with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageChangeJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @After
    fun close() = stopKoin()

    @Test
    fun going_in_is_over_within_the_designs_time_for_a_page() {
        open(reduceMotion = false)
        change(after = Durations.slow + SLACK) { compose.onNodeWithText(QURAN).performClick() }
        assertTrue(left(ONLY_ON_THE_MAIN_PAGE), "the main page is still there after the time for a page")
    }

    @Test
    fun coming_back_is_over_within_the_designs_time_for_a_page() {
        open(reduceMotion = false)
        compose.onNodeWithText(QURAN).performClick()
        see(ONLY_IN_QURAN)
        change(after = Durations.slow + SLACK) {
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        }
        assertTrue(left(ONLY_IN_QURAN), "قُرآن is still there after the time for a page")
    }

    @Test
    fun with_reduced_motion_the_page_changes_at_once() {
        open(reduceMotion = true)
        change(after = SLACK) { compose.onNodeWithText(QURAN).performClick() }
        assertTrue(left(ONLY_ON_THE_MAIN_PAGE), "the main page is still there though nothing should move")
    }

    /** Does [act] with the clock held, lets exactly [after] milliseconds pass, and leaves the clock held. */
    private fun change(after: Int, act: () -> Unit) {
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        act()
        compose.mainClock.advanceTimeBy(after.toLong())
    }

    private fun left(text: String): Boolean = compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()

    private fun see(text: String) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun open(reduceMotion: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        val setting = module {
            single<Context> { app }
            single<MotionSettings> { FakeMotionSettings(reduceMotion) }
        }
        startKoin { modules(appModules + setting) }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see(QURAN)
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val ONLY_ON_THE_MAIN_PAGE = "ذِكر"
        const val ONLY_IN_QURAN = "الفاتحة"
        const val WAIT = 10_000L

        /** Room for the frames in which the change is set up and taken down: four frames, far from 700 ms. */
        const val SLACK = 64
    }
}
