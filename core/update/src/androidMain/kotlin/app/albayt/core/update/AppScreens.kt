package app.albayt.core.update

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.core.app.OnNewIntentProvider
import androidx.core.util.Consumer

/**
 * Watches the app's own screens, for the update's notification (design v10 U6):
 * - whether the app is on screen. The notification is for a person who is not in the app: it goes once the app is on
 *   screen, and is not shown while it is;
 * - whether it was «ثبّت» on the notification that opened the app. The app's screens are then asked to install, as
 *   their own «ثبّت» does ([askInstall]).
 *
 * The person coming back to a screen may have changed what the phone lets the app do, in its settings or in a
 * question of its own: what the update says of the phone is read again ([resumed]).
 *
 * The person leaving the app's last screen is told too ([left]), so that a download they started is taken up by the
 * notification (design v10, the answers to round 4, point 8). A turn of the phone stops the screen and starts it
 * again at once: nobody left, and nothing is told.
 */
internal class AppScreens(
    private val notifications: UpdateNotifications,
    private val resumed: () -> Unit = {},
    private val left: () -> Unit = {},
    private val askInstall: () -> Unit,
) : Application.ActivityLifecycleCallbacks {

    private var started = 0
    private val arrivals = Consumer<Intent> { arrived(it) }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // Only when it is new: turning the phone creates it again with the same intent.
        if (savedInstanceState == null) arrived(activity.intent)
        // A screen that is already open is handed the intent instead.
        (activity as? OnNewIntentProvider)?.addOnNewIntentListener(arrivals)
    }

    private fun arrived(intent: Intent?) {
        if (intent == null || !intent.getBooleanExtra(UpdateNotifications.EXTRA_INSTALL, false)) return
        // Opened again from the recent apps, the screen comes with the intent it was first opened by: nobody
        // pressed «ثبّت» this time.
        val again = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (!again) askInstall()
    }

    override fun onActivityStarted(activity: Activity) {
        started++
        notifications.appInFront()
    }

    override fun onActivityStopped(activity: Activity) {
        started--
        if (started > 0) return
        notifications.appLeft()
        if (!activity.isChangingConfigurations) left()
    }

    override fun onActivityResumed(activity: Activity) = resumed()

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
