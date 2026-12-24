package app.albayt.core.platform

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsVoiceOverRunning
import platform.UIKit.UIAccessibilityVoiceOverStatusDidChangeNotification
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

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

actual val platformModule: Module = module {
    single<ShareSheet> { IosShareSheet() }
    single<MotionSettings> { IosMotionSettings() }
    single<ScreenReader> { IosScreenReader() }
    single<ScreenAwake> { IosScreenAwake() }
    single<LocationProvider> { IosLocationProvider() }
    single<Compass> { IosCompass() }
    // The iPhone app does not remind yet (STATUS.md, "Owed").
    single<Reminders> { NoReminders }
    single<NetworkInfo> {
        object : NetworkInfo {
            override fun metered(): Boolean = false
        }
    }
    // The iPhone app is updated by Apple's ways (ADR 0041).
    single<AppUpdates> { NoAppUpdates(runningVersion()) }
}

/** The version in the app's bundle: its build number and the name people read. */
private fun runningVersion(): AppVersion {
    val info = NSBundle.mainBundle.infoDictionary
    val build = (info?.get("CFBundleVersion") as? String)?.toIntOrNull() ?: 0
    return AppVersion(build, info?.get("CFBundleShortVersionString") as? String ?: "")
}
