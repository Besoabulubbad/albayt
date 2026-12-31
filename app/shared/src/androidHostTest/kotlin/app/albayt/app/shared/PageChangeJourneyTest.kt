package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
    fun going_in_takes_the_designs_time_for_a_page() {
        open(reduceMotion = false)
        val took = timeToLeave(ONLY_ON_THE_MAIN_PAGE) { compose.onNodeWithText(QURAN).performClick() }
        assertTrue(took in aPage, "the main page left after $took ms, not about ${Durations.slow}")
    }

    @Test
    fun coming_back_takes_the_designs_time_for_a_page() {
        open(reduceMotion = false)
        compose.onNodeWithText(QURAN).performClick()
        see(ONLY_IN_QURAN)
        val took = timeToLeave(ONLY_IN_QURAN) {
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        }
        assertTrue(took in aPage, "قُرآن left after $took ms, not about ${Durations.slow}")
    }

    @Test
    fun with_reduced_motion_the_page_changes_at_once() {
        open(reduceMotion = true)
        val took = timeToLeave(ONLY_ON_THE_MAIN_PAGE) { compose.onNodeWithText(QURAN).performClick() }
        assertTrue(took <= SLACK, "the main page left after $took ms though nothing should move")
    }

    /** Does [act] with the clock held, then lets it run frame by frame until [text] has left. The time that took. */
    private fun timeToLeave(text: String, act: () -> Unit): Int {
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        act()
        var passed = 0
        while (!left(text) && passed < GIVE_UP) {
            compose.mainClock.advanceTimeByFrame()
            passed += FRAME
        }
        return passed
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

        const val FRAME = 16

        /** Room for the frames in which the change is set up and taken down: four frames, far from 700 ms. */
        const val SLACK = 4 * FRAME
        const val GIVE_UP = 3_000

        /** About the design's time for a page: not the library's 700 ms, and not at once either. */
        val aPage = (Durations.slow - SLACK)..(Durations.slow + SLACK)
    }
}
