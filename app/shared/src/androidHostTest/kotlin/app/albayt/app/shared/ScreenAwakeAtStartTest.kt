package app.albayt.app.shared

import android.content.Context
import android.view.WindowManager
import androidx.activity.ComponentActivity
import app.albayt.core.platform.ScreenAwake
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/**
 * «أبقِ الشاشة مضيئة» needs the app to know which of its screens is in front, and Android only tells of a screen as
 * it comes there. So the part that holds the screen on is made when the app starts, before its first screen, not when
 * the reader first asks for it: asked for the first time with a screen already in front, it holds that screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScreenAwakeAtStartTest {

    private val app: Context = RuntimeEnvironment.getApplication()

    @After
    fun close() = stopKoin()

    @Test
    fun made_with_the_app_it_holds_the_screen_that_came_to_the_front_before_anything_asked_for_it() {
        startKoin { modules(appModules + module { single<Context> { app } }) }
        val screen = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        GlobalContext.get().get<ScreenAwake>().keep(true)
        val flags = screen.window.attributes.flags
        assertTrue(flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0, "the window in front is held")
    }
}
