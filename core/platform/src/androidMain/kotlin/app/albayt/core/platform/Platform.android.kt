package app.albayt.core.platform

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.pm.PackageInfoCompat
import app.albayt.core.common.Connections
import app.albayt.core.common.KeptApart
import app.albayt.core.localization.KeptLanguage
import app.albayt.core.localization.LanguageChoice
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

    /**
     * Android tells of each network that reaches the internet as it comes and as it goes ([Connections.any], a VPN
     * included); the phone is connected while at least one is there. What it is now is asked first, since Android
     * says nothing at all when no such network exists.
     */
    override val connected: Flow<Boolean> = callbackFlow {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val here = mutableSetOf<Network>()
        val listener = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                here += network
                trySend(true)
            }

            override fun onLost(network: Network) {
                here -= network
                trySend(here.isNotEmpty())
            }
        }
        trySend(Connections.connected(context))
        connectivity?.registerNetworkCallback(Connections.any(), listener)
        awaitClose { connectivity?.unregisterNetworkCallback(listener) }
    }.distinctUntilChanged()
}

/**
 * What the phone keeps apart from the person's database: the preferences file `usage`, which the app's backup rules
 * leave out, so it is neither copied to another phone nor brought back by a restore. `core:firebase` keeps the
 * install that waits to be forgotten in the same file. A write is waited for (`commit`), since whoever asks needs to
 * know that it was kept.
 */
internal class AndroidKeptApart(context: Context) : KeptApart {
    private val file = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun get(key: String): String? = file.getString(key, null)

    override fun put(key: String, value: String?): Boolean {
        val edit = file.edit()
        return (if (value == null) edit.remove(key) else edit.putString(key, value)).commit()
    }

    private companion object {
        const val FILE = "usage"
    }
}

actual val platformModule: Module = module {
    // The app gives the one it began with in its place, which was read before anything else of the app.
    single<LanguageChoice> { KeptLanguage(get<Context>()) }
    single<ShareSheet> { AndroidShareSheet(get()) }
    single<MotionSettings> { AndroidMotionSettings(get()) }
    single<ScreenReader> { AndroidScreenReader(get()) }
    // Made with the app, before its first screen: it learns which screen is in front as each one comes there.
    single<ScreenAwake>(createdAtStart = true) { AndroidScreenAwake(get()) }
    single<LocationProvider> { AndroidLocationProvider(get()) }
    single<Compass> { AndroidCompass(get()) }
    single<Reminders> { AndroidReminders(get()) }
    // The app's own process sets the alarms; the alarm's own process rings them (ADR 0064).
    single<Alarms> { AndroidAlarms(get(), afar = true) }
    single<NetworkInfo> { AndroidNetworkInfo(get()) }
    single<PhoneCalls> { AndroidPhoneCalls(get()) }
    single<KeptApart> { AndroidKeptApart(get()) }
    single<PhoneWallpaper> { AndroidPhoneWallpaper(get()) }
    // The app handed out as a file puts its own updater here (ADR 0010); the store build keeps this.
    single<AppUpdates> { NoAppUpdates(get<Context>().runningVersion()) }
}

/** The version of the app that is running, as Android knows it. */
fun Context.runningVersion(): AppVersion {
    val info = packageManager.getPackageInfo(packageName, 0)
    return AppVersion(PackageInfoCompat.getLongVersionCode(info).toInt(), info.versionName.orEmpty())
}
