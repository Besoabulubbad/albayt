package app.albayt.core.platform

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.util.Consumer

@Composable
actual fun ReminderOpened(onOpened: (channel: String) -> Unit) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val told by rememberUpdatedState(onOpened)
    DisposableEffect(activity) {
        fun arrived(intent: Intent?) {
            val channel = intent?.getStringExtra(AndroidReminders.EXTRA_CHANNEL) ?: return
            // Told once: turning the phone, or opening the app again from the recent apps, brings the same intent.
            intent.removeExtra(AndroidReminders.EXTRA_CHANNEL)
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) told(channel)
        }
        arrived(activity.intent)
        val arrivals = Consumer<Intent> { arrived(it) }
        activity.addOnNewIntentListener(arrivals)
        onDispose { activity.removeOnNewIntentListener(arrivals) }
    }
}
