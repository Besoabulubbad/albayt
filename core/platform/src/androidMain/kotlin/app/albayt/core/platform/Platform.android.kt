package app.albayt.core.platform

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.pm.PackageInfoCompat
import app.albayt.core.common.Connections
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.module.Module
import org.koin.dsl.module

internal class AndroidShareSheet(private val context: Context) : ShareSheet {
    override fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

internal class AndroidMotionSettings(private val context: Context) : MotionSettings {
    override val reduceMotion: Boolean
        get() = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}

/** TalkBack reads the screen by touch exploration; other accessibility services leave it off. */
internal class AndroidScreenReader(context: Context) : ScreenReader {
    private val manager = context.getSystemService(AccessibilityManager::class.java)

    override val on: Flow<Boolean> = callbackFlow {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled -> trySend(enabled) }
        manager.addTouchExplorationStateChangeListener(listener)
        trySend(manager.isTouchExplorationEnabled)
        awaitClose { manager.removeTouchExplorationStateChangeListener(listener) }
    }.distinctUntilChanged()
}

internal class AndroidNetworkInfo(private val context: Context) : NetworkInfo {
    /** A VPN counts as what carries it: Wi-Fi behind a VPN is not mobile data ([Connections]). */
    override fun metered(): Boolean = Connections.metered(context)
}

actual val platformModule: Module = module {
    single<ShareSheet> { AndroidShareSheet(get()) }
    single<MotionSettings> { AndroidMotionSettings(get()) }
    single<ScreenReader> { AndroidScreenReader(get()) }
    // Made with the app, before its first screen: it learns which screen is in front as each one comes there.
    single<ScreenAwake>(createdAtStart = true) { AndroidScreenAwake(get()) }
    single<LocationProvider> { AndroidLocationProvider(get()) }
    single<Compass> { AndroidCompass(get()) }
    single<Reminders> { AndroidReminders(get()) }
    single<NetworkInfo> { AndroidNetworkInfo(get()) }
    // The app handed out as a file puts its own updater here (ADR 0010); the store build keeps this.
    single<AppUpdates> { NoAppUpdates(get<Context>().runningVersion()) }
}

/** The version of the app that is running, as Android knows it. */
fun Context.runningVersion(): AppVersion {
    val info = packageManager.getPackageInfo(packageName, 0)
    return AppVersion(PackageInfoCompat.getLongVersionCode(info).toInt(), info.versionName.orEmpty())
}
