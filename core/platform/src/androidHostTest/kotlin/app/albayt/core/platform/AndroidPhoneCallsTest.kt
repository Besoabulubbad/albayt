package app.albayt.core.platform

import android.content.Context
import android.media.AudioManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * A call, as the phone says it (docs/specs/screens/live.md, "The hand, and speaking"): what closes a microphone that is
 * open. Before Android 12 the phone tells nobody, and is looked at.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class AndroidPhoneCallsTest {
    private val app: Context = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)

    @Test
    fun a_phone_that_rings_is_in_a_call_or_is_in_an_apps_call_is_taken_and_one_that_plays_is_not() {
        assertFalse(AndroidPhoneCalls.isACall(AudioManager.MODE_NORMAL))
        assertFalse(AndroidPhoneCalls.isACall(AudioManager.MODE_INVALID))
        listOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION).forEach {
            assertTrue(AndroidPhoneCalls.isACall(it), "mode $it")
        }
    }

    @Test
    fun a_call_is_told_when_it_comes_and_when_it_is_over() = runBlocking {
        val calls = AndroidPhoneCalls(app)
        withTimeout(10.seconds) {
            assertFalse(calls.calling.first(), "nothing rings")
            audio.mode = AudioManager.MODE_RINGTONE
            assertTrue(calls.calling.first { it })
            audio.mode = AudioManager.MODE_NORMAL
            assertFalse(calls.calling.first { !it })
        }
    }
}
