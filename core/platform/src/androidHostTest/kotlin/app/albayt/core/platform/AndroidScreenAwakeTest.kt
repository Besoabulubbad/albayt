package app.albayt.core.platform

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** «أبقِ الشاشة مضيئة» as Android is asked for it: the keep-screen-on flag of the window in front, and no other. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidScreenAwakeTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val awake = AndroidScreenAwake(context)

    @Test
    fun the_window_in_front_keeps_the_screen_on_while_it_is_held_and_lets_go_when_told() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        assertEquals(false, activity.keepsScreenOn(), "nothing is held until it is asked for")
        awake.keep(true)
        assertEquals(true, activity.keepsScreenOn())
        awake.keep(false)
        assertEquals(false, activity.keepsScreenOn())
    }

    @Test
    fun letting_go_after_the_app_went_to_the_background_still_reaches_its_window() {
        val screen = Robolectric.buildActivity(Activity::class.java).setup()
        awake.keep(true)
        screen.pause().stop()
        awake.keep(false)
        assertEquals(false, screen.get().keepsScreenOn())
    }

    @Test
    fun a_window_that_comes_to_the_front_while_the_screen_is_held_is_given_the_flag() {
        awake.keep(true) // asked before any screen of the app is in front
        val first = Robolectric.buildActivity(Activity::class.java).setup()
        assertEquals(true, first.get().keepsScreenOn())
        // The activity is made again (the phone is turned, the look is changed): the new window holds too.
        first.pause().stop().destroy()
        val second = Robolectric.buildActivity(Activity::class.java).setup().get()
        assertEquals(true, second.keepsScreenOn())
        awake.keep(false)
        assertEquals(false, second.keepsScreenOn())
    }

    private fun Activity.keepsScreenOn(): Boolean =
        window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
}
