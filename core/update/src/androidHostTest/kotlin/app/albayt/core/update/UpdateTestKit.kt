package app.albayt.core.update

import android.app.Activity
import android.app.ActivityManager
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.app.OnNewIntentProvider
import androidx.core.util.Consumer
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAppTask

/** A published version: «٠٫١٫١», 8.4 MB, as the design's examples are shaped. */
internal fun testRelease(code: Int = 1001, lowestAllowed: Int = 0) = AppRelease(
    version = AppVersion(code, "0.1.${code - 1000}"),
    url = "https://example.org/albayt-$code.apk",
    size = 8_812_345,
    sha256 = "c".repeat(64),
    notes = "",
    lowestAllowed = lowestAllowed,
)

/**
 * An updater the test moves by hand, and which counts what is asked of it. «حدّث» moves it as the cycle does: a found
 * version starts to download, and nothing else changes.
 */
internal class HandUpdater(start: UpdateState = UpdateState.UpToDate) : AppUpdates {
    override val supported = true
    override val running = AppVersion(1000, "0.1.0")
    override val state = MutableStateFlow(start)
    override val checking = MutableStateFlow(false)
    override val installing = MutableStateFlow(false)
    override val afterInstall = MutableStateFlow(AfterInstall.OpensAgain)
    override val lastCheck = MutableStateFlow<LastCheck?>(null)
    override val installAsked = MutableStateFlow(false)
    var checks = 0
    var downloads = 0

    /** What a check brings back in a process that has just started: the version found before it. */
    var remembered: UpdateState? = null

    override suspend fun check(): CheckOutcome {
        checks++
        remembered?.let { state.value = it }
        return CheckOutcome.Known
    }

    override fun download() {
        val found = state.value as? UpdateState.Found ?: return
        if (found is UpdateState.Downloading || found is UpdateState.Ready) return
        downloads++
        state.value = UpdateState.Downloading(found.release, found.required, fraction = 0f)
    }

    /** The download moves on to [fraction] of the file. */
    fun fetched(fraction: Float) {
        state.value = (state.value as UpdateState.Downloading).copy(fraction = fraction)
    }

    override fun install() = InstallStart.NotReady
    override fun openInstallPermission() = Unit
    override fun installTaken() {
        installAsked.value = false
    }
}

/** The app's screen, as the notification's taps open it: it hands on an intent that reaches it while it is open. */
internal class Screen :
    Activity(),
    OnNewIntentProvider {
    private val listeners = mutableListOf<Consumer<Intent>>()

    override fun addOnNewIntentListener(listener: Consumer<Intent>) {
        listeners += listener
    }

    override fun removeOnNewIntentListener(listener: Consumer<Intent>) {
        listeners -= listener
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        listeners.forEach { it.accept(intent) }
    }
}

/** Makes [Screen] the screen the launcher opens, so a tap on the notification has an app to open. */
internal fun Context.launchesScreen() {
    val screen = ComponentName(this, Screen::class.java)
    val packages = shadowOf(packageManager)
    packages.addActivityIfNotPresent(screen)
    packages.addIntentFilterForActivity(
        screen,
        IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
    )
}

/** «ثبّت» was pressed and the app installed its own update: Android keeps which app installed it. */
internal fun Context.installedByItself() {
    shadowOf(packageManager).setInstallSourceInfo(packageName, packageName, packageName)
}

/** What Android says of the app's own screens: [screens] in one task of it, or no task at all with null. */
internal fun Context.hasScreens(screens: Int?) {
    val tasks = listOfNotNull(
        screens?.let {
            ShadowAppTask.newInstance().also { task ->
                shadowOf(task).setTaskInfo(ActivityManager.RecentTaskInfo().apply { numActivities = it })
            }
        },
    )
    shadowOf(getSystemService(ActivityManager::class.java)).setAppTasks(tasks)
}

internal fun Notification.title(): String? = extras.getString(Notification.EXTRA_TITLE)

internal fun Notification.text(): String? = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

/** The words on its buttons, in order. */
internal fun Notification.buttons(): List<String> = actions.orEmpty().map { it.title.toString() }

internal fun Notification.ongoing(): Boolean = flags and Notification.FLAG_ONGOING_EVENT != 0
