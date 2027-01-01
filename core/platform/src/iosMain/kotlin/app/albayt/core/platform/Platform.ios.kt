package app.albayt.core.platform

import app.albayt.core.common.KeptApart
import app.albayt.core.localization.KeptLanguage
import app.albayt.core.localization.LanguageChoice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSUserDefaults
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsVoiceOverRunning
import platform.UIKit.UIAccessibilityVoiceOverStatusDidChangeNotification
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.darwin.dispatch_get_main_queue

internal class IosShareSheet : ShareSheet {
    override fun shareText(text: String) {
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        UIApplication.sharedApplication.keyWindow?.rootViewController
            ?.presentViewController(controller, animated = true, completion = null)
    }
}

internal class IosMotionSettings : MotionSettings {
    override val reduceMotion: Boolean
        get() = UIAccessibilityIsReduceMotionEnabled()
}

internal class IosScreenReader : ScreenReader {
    override val on: Flow<Boolean> = callbackFlow {
        val center = NSNotificationCenter.defaultCenter
        val observer = center.addObserverForName(
            name = UIAccessibilityVoiceOverStatusDidChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> trySend(UIAccessibilityIsVoiceOverRunning()) }
        trySend(UIAccessibilityIsVoiceOverRunning())
        awaitClose { center.removeObserver(observer) }
    }.distinctUntilChanged()
}

/** The idle timer dims and locks the iPhone; turned off, the screen stays on while the app is in front. */
internal class IosScreenAwake : ScreenAwake {
    override fun keep(on: Boolean) {
        UIApplication.sharedApplication.idleTimerDisabled = on
    }
}

/**
 * The iPhone's word on its connection, from the system's path monitor: the path now, as soon as the monitor starts,
 * and each new path after it. A path that is "satisfied" can carry a request. Whether it spends mobile data is not
 * asked until the iPhone app downloads over it (ADR 0010).
 */
internal class IosNetworkInfo : NetworkInfo {
    override fun metered(): Boolean = false

    override val connected: Flow<Boolean> = callbackFlow {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            trySend(nw_path_get_status(path) == nw_path_status_satisfied)
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }.distinctUntilChanged()
}

/** The iPhone app opens no microphone yet, so nobody asks it of a call. Its word comes with a live's voice there. */
private object NoPhoneCalls : PhoneCalls {
    override val calling: Flow<Boolean> = flowOf(false)
}

/**
 * What the iPhone keeps apart from the person's database: its user defaults, under names of the app's own. They are
 * written at once (`synchronize` is not needed since iOS 12), and a write is taken as kept.
 */
internal class IosKeptApart : KeptApart {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun get(key: String): String? = defaults.stringForKey(PREFIX + key)

    override fun put(key: String, value: String?): Boolean {
        if (value == null) defaults.removeObjectForKey(PREFIX + key) else defaults.setObject(value, PREFIX + key)
        return true
    }

    private companion object {
        const val PREFIX = "usage."
    }
}

actual val platformModule: Module = module {
    single<LanguageChoice> { KeptLanguage() }
    single<ShareSheet> { IosShareSheet() }
    single<MotionSettings> { IosMotionSettings() }
    single<ScreenReader> { IosScreenReader() }
    single<ScreenAwake> { IosScreenAwake() }
    single<LocationProvider> { IosLocationProvider() }
    single<Compass> { IosCompass() }
    // The iPhone app does not remind yet (STATUS.md, "Owed").
    single<Reminders> { NoReminders }
    single<Alarms> { NoAlarms }
    single<NetworkInfo> { IosNetworkInfo() }
    single<PhoneCalls> { NoPhoneCalls }
    single<KeptApart> { IosKeptApart() }
    single<PhoneWallpaper> { IosPhoneWallpaper() }
    // The iPhone app is updated by Apple's ways (ADR 0041).
    single<AppUpdates> { NoAppUpdates(runningVersion()) }
}

/** The version in the app's bundle: its build number and the name people read. */
private fun runningVersion(): AppVersion {
    val info = NSBundle.mainBundle.infoDictionary
    val build = (info?.get("CFBundleVersion") as? String)?.toIntOrNull() ?: 0
    return AppVersion(build, info?.get("CFBundleShortVersionString") as? String ?: "")
}
