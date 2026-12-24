package app.albayt.core.platform

import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSBundle
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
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

actual val platformModule: Module = module {
    single<ShareSheet> { IosShareSheet() }
    single<MotionSettings> { IosMotionSettings() }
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
