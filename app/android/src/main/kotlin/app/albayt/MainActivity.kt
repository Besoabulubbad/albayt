package app.albayt

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import app.albayt.app.shared.App
import app.albayt.app.shared.AppEntry
import app.albayt.app.shared.OutsidePlace
import app.albayt.app.shared.outside.WidgetDoorIntent
import app.albayt.core.audio.download.EXTRA_OPEN
import app.albayt.core.audio.download.OPEN_DOWNLOADS
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** The single Activity: edge-to-edge, hosting the shared UI. */
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        inAppLanguage(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash is the mark alone (design v10 I3). It stays until the app knows the look the person chose, so
        // the first thing drawn is already in it.
        var ready = false
        installSplashScreen().setKeepOnScreenCondition { !ready }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Only when it is new: turning the phone creates it again with the same intent.
        if (savedInstanceState == null) open(intent)
        setContent { App(onReady = { ready = true }) }
        // Another language is another window: Android's own parts of it take theirs only as it is made. The page the
        // person is on is kept, as it is when the phone is turned.
        lifecycleScope.launch { appLanguage.language.drop(1).collect { recreate() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Kept as the window's own: when the app's process had died and its window was only remembered, a tap
        // arrives here before anything is drawn, so nobody listens yet, and the page reads it from here once it is
        // drawn (found on the emulator, 30 December 2026: an alarm's «اقرأ الآن» opened the main page).
        setIntent(intent)
        open(intent)
    }

    /** A notification's tap says which page it is about; a shortcut's action, or a widget's, names its place. */
    private fun open(intent: Intent) {
        // A window that was closed and is opened again from the recent apps is handed its first intent once more.
        // Nobody pressed anything then: the radio's shortcut would begin its sound by itself.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        Shortcuts[intent.action]?.let(AppEntry::openShortcut)
        WidgetDoorIntent.read(intent)?.let(AppEntry::openWidget)
        if (intent.getStringExtra(EXTRA_OPEN) == OPEN_DOWNLOADS) AppEntry.openDownloads()
        // What only one of the two apps can be opened by: a notice of the account, in the app that has accounts.
        Flavor.opened(intent)
    }

    private companion object {
        /** The actions of the shortcuts, as the file that declares them writes them. */
        val Shortcuts: Map<String?, OutsidePlace> = mapOf(
            "app.albayt.open.SEARCH" to OutsidePlace.Search,
            "app.albayt.open.INDEX" to OutsidePlace.Index,
            "app.albayt.open.RADIO" to OutsidePlace.Radio,
            "app.albayt.open.DAILY" to OutsidePlace.Daily,
        )
    }
}
