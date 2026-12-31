package app.albayt.core.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Whether the person lets the app use the phone's microphone. */
fun microphoneAllowed(context: Context): Boolean = granted(context, Manifest.permission.RECORD_AUDIO)

/**
 * Whether the person lets the app reach devices on the phone's own network. Android asks since 17: "Starting in
 * Android 17 (API level 37), local network protections are enforced for apps targeting Android 17 or higher"
 * (developer.android.com, "Local network permission"). Before it nothing is asked, "local network access is open",
 * and the leave has no name there, so asking after it would always be answered no.
 */
fun localNetworkAllowed(context: Context, sdk: Int = Build.VERSION.SDK_INT): Boolean =
    sdk < LOCAL_NETWORK_SINCE || granted(context, LOCAL_NETWORK)

/** `Manifest.permission.ACCESS_LOCAL_NETWORK`, by its name: Android has it since 17. */
const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SINCE = 37

internal fun granted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
actual fun rememberMicrophonePermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission =
    rememberPhonePermission(Manifest.permission.RECORD_AUDIO, ::microphoneAllowed, onAnswer)

@Composable
actual fun rememberLocalNetworkPermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission =
    rememberPhonePermission(LOCAL_NETWORK, { localNetworkAllowed(it) }, onAnswer)

@Composable
actual fun rememberLocationPermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission =
    rememberPhonePermission(Manifest.permission.ACCESS_COARSE_LOCATION, ::locationAllowed, onAnswer)

/** One leave of Android's, by its [name]: its question, and the app's page in the phone's settings after it. */
@Composable
private fun rememberPhonePermission(
    name: String,
    held: (Context) -> Boolean,
    onAnswer: (allowed: Boolean) -> Unit,
): PhonePermission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val answered by rememberUpdatedState(onAnswer)
    val state = remember(name) { HeldLeave { held(context) } }

    // "Whether to show why": yes only after one "no", while the phone still shows its question.
    fun asksAgain() = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, name)

    fun read() {
        state.read()
        answered(state.allowed)
    }
    // The person may have changed it in the phone's settings by themselves, and come back.
    LifecycleResumeEffect(state) {
        state.read()
        onPauseOrDispose {}
    }
    // Back from the settings: read the answer again.
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { read() }
    val dialog = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Refused for good: the phone no longer shows its question, and does not even offer to explain.
        if (!granted && state.orSettings && !asksAgain()) settings.launch(settingsOf(context)) else read()
    }
    return remember(name, dialog, settings) {
        object : PhonePermission {
            override val allowed get() = state.allowed
            override val asksAgain get() = asksAgain()

            override fun request(orSettings: Boolean) {
                state.orSettings = orSettings
                if (held(context)) read() else dialog.launch(name)
            }
        }
    }
}

private class HeldLeave(private val held: () -> Boolean) {
    var allowed by mutableStateOf(held())
        private set
    var orSettings = false

    fun read() {
        allowed = held()
    }
}

/** The app's own page in the phone's settings, where every leave it was given or refused is changed. */
private fun settingsOf(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
