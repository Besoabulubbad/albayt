package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.albayt.core.testing.FakeScreenAwake
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * «أبقِ الشاشة مضيئة» (docs/specs/screens.md, «إعدادات القراءة»): the screen is held only while the reader is the
 * screen in front, and let go the moment it leaves, the app goes to the background, or the switch is turned off. The
 * same in the real shell, on the app's own window: `ReaderJourneyTest` in `app:shared`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeepScreenOnTest {

    @get:Rule
    val compose = createComposeRule()

    private val awake = FakeScreenAwake()
    private val screen = Screen()
    private var on by mutableStateOf(true)
    private var reading by mutableStateOf(true)

    @Test
    fun the_screen_is_held_while_the_reader_is_in_front_and_the_switch_is_on() {
        show()
        assertEquals(listOf(true), awake.asked)
    }

    @Test
    fun with_the_switch_off_nothing_is_asked_of_the_phone() {
        on = false
        show()
        assertEquals(emptyList(), awake.asked)
    }

    @Test
    fun turning_the_switch_off_lets_go_at_once_and_turning_it_on_holds_again() {
        show()
        on = false
        compose.waitForIdle()
        assertEquals(listOf(true, false), awake.asked)
        on = true
        compose.waitForIdle()
        assertEquals(listOf(true, false, true), awake.asked)
    }

    @Test
    fun leaving_the_reader_lets_go() {
        show()
        reading = false // Back, or another page opened over the reader
        compose.waitForIdle()
        assertEquals(listOf(true, false), awake.asked)
        assertEquals(false, awake.held)
    }

    @Test
    fun the_app_going_to_the_background_lets_go_and_coming_back_holds_again() {
        show()
        screen.goes(Lifecycle.State.STARTED) // paused: another window is in front
        assertEquals(listOf(true, false), awake.asked, "no longer in front")
        screen.goes(Lifecycle.State.CREATED)
        assertEquals(listOf(true, false), awake.asked, "let go once")
        screen.goes(Lifecycle.State.RESUMED)
        assertEquals(listOf(true, false, true), awake.asked)
    }

    @Test
    fun a_reader_that_is_not_in_front_yet_holds_nothing_until_it_is() {
        screen.goes(Lifecycle.State.STARTED)
        show()
        assertEquals(emptyList(), awake.asked)
        screen.goes(Lifecycle.State.RESUMED)
        assertEquals(listOf(true), awake.asked)
    }

    private fun show() {
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screen) { if (reading) KeepScreenOn(on, awake) }
        }
        compose.waitForIdle()
    }

    /** The screen the reader is on, in front until the test says otherwise. */
    private inner class Screen : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry

        fun goes(state: Lifecycle.State) {
            compose.runOnUiThread { registry.currentState = state }
            compose.waitForIdle()
        }
    }
}
