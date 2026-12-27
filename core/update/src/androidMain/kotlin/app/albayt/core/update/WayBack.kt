package app.albayt.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import app.albayt.core.platform.AfterInstall

/**
 * What brings the app back once Android has replaced it. Android ends the app for its update on every version, and
 * has no option that would spare it: the one that keeps an app running is for a part added to it, not for a new
 * version (`SessionParams.setDontKillApp`). What follows is a matter of the phone's Android, never of who made it:
 *
 * - **From Android 17** the system opens the app again by itself, when it was on screen.
 * - **Up to Android 9** an app may open its own screen while it is not on screen, so the new version opens itself.
 * - **From Android 10 to 16** neither: Android stops an app that is not on screen from opening a screen, and an
 *   update is not among its exceptions
 *   (https://developer.android.com/guide/components/activities/background-starts). There the way back is the
 *   update's own notice, or, for a person who does not let the app notify, its icon.
 *
 * The old version asks this to tell the person before the app closes ([after]); the new one asks it to come back
 * ([UpdatedReceiver]).
 */
internal class WayBack(
    private val context: Context,
    private val notifications: UpdateNotifications,
    /** This phone's Android level. */
    android: Int = Build.VERSION.SDK_INT,
) {
    /** Whether Android lets the app open its own screen while it is not on screen. */
    private val mayOpenItself: Boolean = android < Build.VERSION_CODES.Q

    /** Whether the app is open again without the person doing anything. */
    val opensAgain: Boolean = android >= ANDROID_OPENS_IT || mayOpenItself

    /** What becomes of the app after an install, on this phone as it stands now. */
    fun after(): AfterInstall = when {
        opensAgain -> AfterInstall.OpensAgain
        notifications.tellsDone() -> AfterInstall.NoticeOpens
        else -> AfterInstall.StaysClosed
    }

    /** Opens the app's own screen, where Android lets it; elsewhere it does nothing. */
    fun openItself() {
        if (!mayOpenItself) return
        val screen = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        try {
            context.startActivity(screen)
        } catch (_: ActivityNotFoundException) {
            // Nothing opens: the notice that follows is the way back.
        }
    }

    /**
     * Whether the install that has just replaced the app was the app's own, which only «ثبّت» starts: Android keeps
     * which app each install came from. A developer's install over the app, or a store's, names another or none.
     */
    fun updatedItself(): Boolean = installer() == context.packageName

    private fun installer(): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION") // the only way to ask it before Android 11
            context.packageManager.getInstallerPackageName(context.packageName)
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private companion object {
        /** Android 17: the first that opens an updated app again by itself (docs/specs/screens/shell.md). */
        const val ANDROID_OPENS_IT = 37
    }
}
