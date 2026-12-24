package app.albayt.core.platform

import android.content.Context
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** Whether TalkBack reads the screen, as Android says it: now, and each time it is turned on or off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidScreenReaderTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val android = shadowOf(context.getSystemService(AccessibilityManager::class.java))

    @Test
    fun it_says_what_android_says_now_and_follows_the_person_turning_it_on_and_off() = runBlocking {
        val seen = mutableListOf<Boolean>()
        val watching = launch(Dispatchers.Unconfined) { AndroidScreenReader(context).on.collect(seen::add) }
        assertEquals(listOf(false), seen, "off when the reader opens")
        android.setTouchExplorationEnabled(true)
        assertEquals(listOf(false, true), seen, "turned on while the reader is open")
        android.setTouchExplorationEnabled(false)
        assertEquals(listOf(false, true, false), seen)
        watching.cancel()
    }

    @Test
    fun a_screen_reader_that_is_already_on_is_seen_at_once() = runBlocking {
        android.setTouchExplorationEnabled(true)
        val seen = mutableListOf<Boolean>()
        val watching = launch(Dispatchers.Unconfined) { AndroidScreenReader(context).on.collect(seen::add) }
        assertEquals(listOf(true), seen)
        watching.cancel()
    }
}
