package app.albayt.core.accounts

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/**
 * The activity that is in front, which Google's sheet is shown over; whether there is one at all; and the moment
 * the app returns to the front, when the service is asked who this person is now. The seam's interfaces never carry
 * an activity: it is handed in here, where the Android side is bound (docs/specs/realtime.md, "The session").
 *
 * It is set going when the app starts, before any activity exists, and holds an activity only while it lives.
 */
internal class FrontActivity(application: Application) : Application.ActivityLifecycleCallbacks {

    @Volatile
    private var started = 0
    private var front = WeakReference<Activity>(null)

    /** Called each time the app comes to the front after being wholly behind. */
    @Volatile
    var onFront: (() -> Unit)? = null

    val activity: Activity? get() = front.get()

    /** Whether the app is in front now. It is read on whichever thread a word of the messaging service arrives. */
    val inFront: Boolean get() = started > 0

    init {
        application.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        front = WeakReference(activity)
        started += 1
        if (started == 1) onFront?.invoke()
    }

    override fun onActivityResumed(activity: Activity) {
        front = WeakReference(activity)
    }

    override fun onActivityStopped(activity: Activity) {
        started = (started - 1).coerceAtLeast(0)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (front.get() === activity) front = WeakReference(null)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
