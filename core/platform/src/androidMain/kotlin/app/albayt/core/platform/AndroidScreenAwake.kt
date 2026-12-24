package app.albayt.core.platform

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.WindowManager

/**
 * The screen stays on through the keep-screen-on flag of the window in front, which Android itself drops when that
 * window is no longer shown: nothing is held from the phone, and no permission is asked.
 *
 * It follows which of the app's screens is in front, so the flag is on that window and no other, and a window that
 * comes to the front while the screen is held (the app's one activity, made again) is given it too.
 */
internal class AndroidScreenAwake(context: Context) : ScreenAwake {
    private var front: Activity? = null
    private var kept = false

    init {
        (context.applicationContext as? Application)?.registerActivityLifecycleCallbacks(Front())
    }

    override fun keep(on: Boolean) {
        kept = on
        front?.let(::apply)
    }

    private fun apply(activity: Activity) {
        val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (kept) activity.window.addFlags(flag) else activity.window.clearFlags(flag)
    }

    /** The activity in front is the last one resumed, until it is destroyed; letting go reaches it after its pause. */
    private inner class Front : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            front = activity
            apply(activity)
        }

        override fun onActivityDestroyed(activity: Activity) {
            if (front === activity) front = null
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }
}
