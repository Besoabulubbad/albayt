package app.albayt.core.voice

import android.app.Application
import android.os.Build
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.NoVoice
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.realtimeModule
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Where the voice is bound (docs/specs/realtime.md, "The voice"): only in a build that was given the address of a
 * voice server, over TLS, and only on a phone the app carries the library's native code for. Everywhere else the
 * app has no voice, as before.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceModuleTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun phoneOf(vararg processors: String) {
        ReflectionHelpers.setStaticField(Build::class.java, "SUPPORTED_ABIS", processors)
    }

    @Test
    fun a_build_that_was_given_no_address_has_no_voice() {
        phoneOf("arm64-v8a")
        assertNull(voiceModule(app, ""))
        assertNull(voiceModule(app, "  "))
    }

    @Test
    fun a_published_build_takes_no_plain_address_and_nothing_that_carries_a_key() {
        phoneOf("arm64-v8a")
        assertNull(voiceModule(app, "ws://192.168.1.23:7880"))
        assertNull(voiceModule(app, "https://voice.example.org"))
        assertNull(voiceModule(app, "wss://key:secret@voice.example.org"))
        assertNull(voiceModule(app, "wss://voice.example.org?key=secret"))
    }

    @Test
    fun a_build_with_an_address_binds_the_voice_in_place_of_none() {
        phoneOf("arm64-v8a", "armeabi-v7a")
        val voice = assertNotNull(voiceModule(app, "wss://voice.example.org"))
        val needs = module {
            single<NetworkInfo> { object : NetworkInfo { override fun metered() = false } }
            single<DispatcherProvider> { DefaultDispatcherProvider() }
        }
        val before = koinApplication { modules(realtimeModule, needs) }.koin
        assertSame<Voice>(NoVoice, before.get<Voice>())
        // Given after the app's own modules, it takes the place of "no voice"; nothing is joined by binding it.
        val bound = koinApplication { modules(realtimeModule, needs, voice) }.koin.get<Voice>()
        assertIs<RoomVoice>(bound)
        assertEquals(VoiceState.Left, bound.state.value)
    }

    @Test
    fun a_phone_whose_processor_the_app_carries_no_library_for_has_no_voice() {
        phoneOf("x86_64", "arm64-v8a")
        assertNull(voiceModule(app, "wss://voice.example.org"))
        assertTrue(carries(arrayOf("arm64-v8a", "armeabi-v7a", "armeabi")))
        assertTrue(carries(arrayOf("armeabi-v7a", "armeabi")))
        // The first is the one whose code the phone loads: an Intel device that can also run ARM's loads Intel's.
        assertFalse(carries(arrayOf("x86_64", "x86", "arm64-v8a", "armeabi-v7a")))
        assertFalse(carries(arrayOf("x86")))
        assertFalse(carries(emptyArray()))
    }
}
