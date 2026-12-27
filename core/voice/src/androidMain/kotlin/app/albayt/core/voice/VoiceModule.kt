package app.albayt.core.voice

import android.content.Context
import android.os.Build
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.localNetworkAllowed
import app.albayt.core.platform.microphoneAllowed
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The sound of a room by LiveKit's library, in place of "no voice" (docs/specs/realtime.md, "The voice";
 * ADR 0058). It is given after the app's own modules, by the build that holds the library.
 *
 * **Null when this build was given no address of a voice server** ([address] is the build's setting
 * `albayt.voiceServer`, as it was written into the app), or one that is no address: over TLS anywhere, or plain on
 * the house's own network and nowhere else ([VoiceAddress]; ADR 0059). The app is then bound to nothing, as before.
 * The app's own build does not even carry this module without the setting (`app/android/build.gradle.kts`).
 *
 * With an address, the build is said to hold the voice library ([VoiceLibrary], which «مصادر النص والصوت» reads),
 * and the voice is bound, but for a phone whose kind of processor the app carries no library for ([carries]): that
 * phone holds the file and has no voice.
 *
 * No key is here or anywhere in the app: the way in is a pass a function makes (ADR 0054).
 */
fun voiceModule(context: Context, address: String): Module? {
    val server = VoiceAddress.of(address) ?: return null
    val app = context.applicationContext
    val runs = carries(Build.SUPPORTED_ABIS)
    return module {
        single<VoiceLibrary> { VoiceLibrary.Held }
        if (runs) {
            single<Voice> {
                val network = get<NetworkInfo>()
                RoomVoice(
                    address = server,
                    engines = { LiveKitEngine(app) },
                    hold = AndroidVoiceHold(app),
                    phone = AndroidVoicePhone(app) { network.connected.first() },
                    scope = CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default),
                )
            }
        }
    }
}

/**
 * What only the phone knows, on Android: its connection as [online] says it, and the person's two leaves, which are
 * read where the app asks for them (`:core:platform`).
 */
internal class AndroidVoicePhone(private val context: Context, private val online: suspend () -> Boolean) : VoicePhone {
    override suspend fun connected(): Boolean = online()
    override fun microphoneAllowed(): Boolean = microphoneAllowed(context)
    override fun microphone(): Flow<Float> = PhoneMicrophone.levels()
    override fun localNetworkAllowed(): Boolean = localNetworkAllowed(context)
}

/**
 * The kinds of processor the app carries the voice library's native code for: the two every phone of today has.
 * The library's code for the two kinds of an Intel processor, which no phone the app runs on has, is left out of
 * the app (`app/android/build.gradle.kts`): it is 31 MB, and for one of the two the library has no code at all.
 */
internal val CARRIED = setOf("arm64-v8a", "armeabi-v7a")

/** Whether a phone with these kinds of processor, in its own order, can run the voice library the app carries. */
internal fun carries(processors: Array<String>): Boolean = processors.firstOrNull() in CARRIED
