package app.albayt.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.albayt.core.common.net
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Android tells the new version that it has replaced the old one. On some phones the app stays closed after its
 * own update (found on the owner's phone, 23 December 2026), so the new version says that the update is done, in the
 * update's notification; a tap opens the app.
 *
 * Only in a build that updates itself: one that asks nowhere for updates has no [UpdateParts], and says nothing when
 * a developer installs over it. Android starts the process only to hand this over when the app is not running, which
 * it never is after an update; the application has put its parts together by then (`UpdateSchedule.start`).
 */
internal class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val parts = UpdateParts.current ?: return
        parts.notifications.done(parts.updates.running)
        // Android may still be taking away the notifications of the app it replaced, this one with them: the
        // notice is looked at once more, and Android is asked to keep the process until then.
        val held: PendingResult? = goAsync()
        // Under the net: a second look that fails is reported, and does not end the app.
        CoroutineScope(parts.dispatchers.default + net()).launch {
            try {
                delay(LOOK_AGAIN)
                parts.notifications.doneStill()
            } finally {
                held?.finish()
            }
        }
    }
}

/**
 * How long after the notice it is looked at again. Android's own clearing came up to 1.3 seconds after the process
 * started, on an emulator kept busy; a receiver may hold its process for ten seconds.
 */
private val LOOK_AGAIN = 3.seconds
