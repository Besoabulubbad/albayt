package app.albayt.core.update

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import app.albayt.core.platform.AfterInstall
import kotlin.time.Duration.Companion.seconds

/**
 * What brings the app back once Android has replaced it. Android ends the app for its update on every version, and
 * has no option that would spare it: the one that keeps an app running is for a part added to it, not for a new
 * version (`SessionParams.setDontKillApp`). What follows is a matter of the phone's Android, never of who made it:
 *
 * - **From Android 17** the system opens the app again by itself, when it was on screen; and now and then it takes
 *   that back a moment later, and the app stays closed ([AfterTheUpdate]).
 * - **Up to Android 9** an app may open its own screen while it is not on screen, so the new version opens itself.
 * - **From Android 10 to 16** neither: Android stops an app that is not on screen from opening a screen, and an
 *   update is not among its exceptions
 *   (https://developer.android.com/guide/components/activities/background-starts). There the way back is the
 *   update's own notice, or, for a person who does not let the app notify, its icon.
 *
 * The old version asks this to tell the person before the app closes ([after]); the new one asks it to come back
 * ([AfterTheUpdate]).
 */
internal class WayBack(
    private val context: Context,
    private val notifications: UpdateNotifications,
    /** This phone's Android level. */
    private val android: Int = Build.VERSION.SDK_INT,
    /** The phone's clock, which is also what Android writes an install's time by. */
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Whether Android lets the app open its own screen while it is not on screen. */
    private val mayOpenItself: Boolean = android < Build.VERSION_CODES.Q

    /** Whether the app may be open again without the person doing anything. */
    val mayComeBack: Boolean = android >= ANDROID_OPENS_IT || mayOpenItself

    /** What becomes of the app after an install, on this phone as it stands now. */
    fun after(): AfterInstall = when {
        mayOpenItself -> AfterInstall.OpensAgain
        android >= ANDROID_OPENS_IT ->
            if (notifications.tellsDone()) AfterInstall.OpensOrNotice else AfterInstall.OpensOrStays
        notifications.tellsDone() -> AfterInstall.NoticeOpens
        else -> AfterInstall.StaysClosed
    }

    /** Whether a screen of the app is on its way or here: Android has a task of the app's with a screen in it. */
    fun screenComes(): Boolean =
        context.getSystemService(ActivityManager::class.java).appTasks.any { task ->
            try {
                (task.taskInfo?.numActivities ?: 0) > 0
            } catch (_: IllegalArgumentException) {
                false // the task has just gone
            }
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

    /** Whether the app's own install has put this version here a moment ago, and not one from days before. */
    fun justUpdatedItself(): Boolean {
        val mine = context.packageManager.getPackageInfo(context.packageName, 0)
        val since = now() - mine.lastUpdateTime
        val replacedNow = mine.lastUpdateTime > mine.firstInstallTime && since in 0..JUST_NOW.inWholeMilliseconds
        return replacedNow && updatedItself()
    }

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

        /** The process that follows an update starts within a second or two of it, on a slow phone some more. */
        val JUST_NOW = 30.seconds
    }
}
