package app.albayt.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Android tells the new version that it has replaced the old one. On some phones the app stays closed after its
 * own update (found on the owner's phone, 23 December 2026), so the new version says that the update is done, in the
 * update's notification; a tap opens the app.
 *
 * Only in a build that updates itself: one that asks nowhere for updates has no [UpdateParts], and says nothing when
 * a developer installs over it.
 */
internal class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val parts = UpdateParts.current ?: return
        parts.notifications.done(parts.updates.running)
    }
}
