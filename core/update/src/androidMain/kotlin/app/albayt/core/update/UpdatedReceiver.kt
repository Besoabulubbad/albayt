package app.albayt.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import app.albayt.core.common.net
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Android tells the new version that it has replaced the old one. Android ends the app for its update; on some
 * phones it is open again by itself, and on others it stays closed ([WayBack]; found on the owner's phones, 23 and
 * 27 December 2026). Where it stays closed the new version says that the update is done, in the update's
 * notification, and a tap opens the app.
 *
 * After an update the person asked for with «ثبّت», that notice comes up over the screen. After any other (a
 * developer's install over the app) it waits in the shade.
 *
 * Only in a build that updates itself: one that asks nowhere for updates has no [UpdateParts], and says nothing when
 * a developer installs over it. Android starts the process only to hand this over when the app is not running, which
 * it never is after an update; the application has put its parts together by then (`UpdateSchedule.start`).
 */
internal class UpdatedReceiver(private val android: Int = Build.VERSION.SDK_INT) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val parts = UpdateParts.current ?: return
        val way = WayBack(context, parts.notifications, android)
        val asked = way.updatedItself()
        val comesBack = asked && way.opensAgain
        if (comesBack) way.openItself() else parts.notifications.done(parts.updates.running, over = asked)
        // What is left takes a moment, and Android is asked to keep the process until then.
        val held: PendingResult? = goAsync()
        // Under the net: a second look that fails is reported, and does not end the app.
        CoroutineScope(parts.dispatchers.default + net()).launch {
            try {
                if (comesBack) parts.sayIfClosed() else parts.lookAgain()
            } finally {
                held?.finish()
            }
        }
    }

    /**
     * Android may still be taking away the notifications of the app it replaced, the new version's notice with them:
     * the notice is looked at once more.
     */
    private suspend fun UpdateParts.lookAgain() {
        delay(LOOK_AGAIN)
        notifications.doneStill()
    }

    /**
     * The app is on its way back by itself, and nothing is said while it comes. Should it not come (the person had
     * left it, or this phone does not do what its Android does), the notice is the way back after all.
     */
    private suspend fun UpdateParts.sayIfClosed() {
        val open = withTimeoutOrNull(COMES_BACK) { notifications.inFront.first { it } }
        if (open == null) notifications.done(updates.running, over = true)
    }
}

/**
 * How long after the notice it is looked at again. Android's own clearing came up to 1.3 seconds after the process
 * started, on an emulator kept busy; a receiver may hold its process for ten seconds.
 */
private val LOOK_AGAIN = 3.seconds

/** How long the app is given to be on screen again by itself, before the notice says that it is not. */
private val COMES_BACK = 4.seconds
