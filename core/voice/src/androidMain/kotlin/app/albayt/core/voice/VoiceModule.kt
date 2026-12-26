package app.albayt.core.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The sound of a room by LiveKit's library, in place of "no voice" (docs/specs/realtime.md, "The voice";
 * ADR 0058). It is given after the app's own modules, by the build that holds the library.
 *
 * **Null when this build has no voice,** and the app is then bound to nothing, as before:
 * - a build that was given no address of a voice server ([address] is the build's setting `albayt.voiceServer`,
 *   as it was written into the app), or one that is not an address over TLS ([VoiceAddress]);
 * - a phone whose kind of processor the app carries no voice library for ([carries]).
 *
 * No key is here or anywhere in the app: the way in is a pass a function makes (ADR 0054).
 */
fun voiceModule(context: Context, address: String): Module? {
    val server = VoiceAddress.of(address) ?: return null
    if (!carries(Build.SUPPORTED_ABIS)) return null
    val app = context.applicationContext
    return module {
        single<Voice> {
            val network = get<NetworkInfo>()
            RoomVoice(
                address = server,
                engines = { LiveKitEngine(app) },
                hold = AndroidVoiceHold(app),
                connected = { network.connected.first() },
                microphoneAllowed = { microphoneAllowed(app) },
                scope = CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default),
            )
        }
    }
}

/** Whether the person lets the app use the microphone. The phone asks them when a screen has them open it. */
internal fun microphoneAllowed(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/**
 * The kinds of processor the app carries the voice library's native code for: the two every phone of today has.
 * The library's code for the two kinds of an Intel processor, which no phone the app runs on has, is left out of
 * the app (`app/android/build.gradle.kts`): it is 31 MB, and for one of the two the library has no code at all.
 */
internal val CARRIED = setOf("arm64-v8a", "armeabi-v7a")

/** Whether a phone with these kinds of processor, in its own order, can run the voice library the app carries. */
internal fun carries(processors: Array<String>): Boolean = processors.firstOrNull() in CARRIED
