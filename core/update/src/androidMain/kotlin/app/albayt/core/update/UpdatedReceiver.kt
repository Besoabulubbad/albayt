package app.albayt.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Android tells the new version that it has replaced the old one, and the new version sees to it that the person has
 * their way back to the app ([AfterTheUpdate]).
 *
 * Only in a build that updates itself: one that asks nowhere for updates has no [UpdateParts], and says nothing when
 * a developer installs over it. Android starts the process only to hand this over when the app is not running, which
 * it never is after an update; the application has put its parts together by then (`UpdateSchedule.start`).
 */
internal class UpdatedReceiver(private val android: Int = Build.VERSION.SDK_INT) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val parts = UpdateParts.current ?: return
        val left = AfterTheUpdate(parts, WayBack(context, parts.notifications, android)).told() ?: return
        // What is left takes a moment, and Android is asked to keep the process until then.
        val held: PendingResult? = goAsync()
        left.invokeOnCompletion { held?.finish() }
    }
}
