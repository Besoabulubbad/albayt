package app.albayt.core.voice

import android.app.Application
import android.os.Build
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.NoVoice
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceLibrary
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
    fun a_plain_address_outside_the_house_and_anything_that_carries_a_key_is_no_address() {
        phoneOf("arm64-v8a")
        assertNull(voiceModule(app, "ws://voice.example.org:7880"))
        assertNotNull(voiceModule(app, "ws://192.168.1.23:7880"), "the house's own Wi-Fi (ADR 0059)")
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
        assertFalse(before.get<VoiceLibrary>().held)
        // Given after the app's own modules, it takes the place of "no voice"; nothing is joined by binding it.
        val after = koinApplication { modules(realtimeModule, needs, voice) }.koin
        val bound = after.get<Voice>()
        assertIs<RoomVoice>(bound)
        assertEquals(VoiceState.Left, bound.state.value)
        // And the build says that it holds the library, for the page that names what the app holds from others.
        assertTrue(after.get<VoiceLibrary>().held)
    }

    @Test
    fun the_local_network_is_the_persons_to_allow_since_android_16_and_nobodys_before() {
        assertTrue(localNetworkAllowed(app, sdk = 35))
        assertFalse(localNetworkAllowed(app, sdk = 36), "not asked yet, so not allowed")
        org.robolectric.Shadows.shadowOf(app).grantPermissions(LOCAL_NETWORK)
        assertTrue(localNetworkAllowed(app, sdk = 36))
    }

    @Test
    fun a_phone_whose_processor_the_app_carries_no_library_for_has_no_voice() {
        phoneOf("x86_64", "arm64-v8a")
        // The file is the same on every phone, so the library is still said to be held; the voice is not bound.
        val onIntel = koinApplication {
            modules(realtimeModule, assertNotNull(voiceModule(app, "wss://voice.example.org")))
        }.koin
        assertSame<Voice>(NoVoice, onIntel.get<Voice>())
        assertTrue(onIntel.get<VoiceLibrary>().held)
        assertTrue(carries(arrayOf("arm64-v8a", "armeabi-v7a", "armeabi")))
        assertTrue(carries(arrayOf("armeabi-v7a", "armeabi")))
        // The first is the one whose code the phone loads: an Intel device that can also run ARM's loads Intel's.
        assertFalse(carries(arrayOf("x86_64", "x86", "arm64-v8a", "armeabi-v7a")))
        assertFalse(carries(arrayOf("x86")))
        assertFalse(carries(emptyArray()))
    }
}
