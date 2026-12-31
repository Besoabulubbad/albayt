package app.albayt.core.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val state = remember { NotificationState(context) }
    // The person may have changed it in the phone's settings by themselves, and come back.
    LifecycleResumeEffect(state) {
        state.read()
        onPauseOrDispose {}
    }
    // Back from the settings: read the answer again.
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { state.read() }
    val dialog = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        state.read()
        // Refused for good: the system no longer shows its dialog, and does not even offer to explain.
        val final = activity == null ||
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (!state.allowed && state.orSettings && final) settings.launch(settingsOf(context))
    }
    return remember(dialog, settings) {
        object : NotificationPermission {
            override val allowed get() = state.allowed

            override fun request(orSettings: Boolean) {
                state.orSettings = orSettings
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        dialog.launch(Manifest.permission.POST_NOTIFICATIONS)
                    orSettings -> settings.launch(settingsOf(context))
                }
            }
        }
    }
}

private class NotificationState(private val context: Context) {
    var allowed by mutableStateOf(enabled())
        private set
    var orSettings = false

    fun read() {
        allowed = enabled()
    }

    private fun enabled() = NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun settingsOf(context: Context) = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
