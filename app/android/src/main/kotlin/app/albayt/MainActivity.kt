package app.albayt

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.albayt.app.shared.App
import app.albayt.app.shared.AppEntry
import app.albayt.core.audio.download.EXTRA_OPEN
import app.albayt.core.audio.download.OPEN_DOWNLOADS

/** The single Activity: edge-to-edge, hosting the shared UI. */
class MainActivity : ComponentActivity() {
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Kept as the window's own: when the app's process had died and its window was only remembered, a tap
        // arrives here before anything is drawn, so nobody listens yet, and the page reads it from here once it is
        // drawn (found on the emulator, 30 December 2026: an alarm's «اقرأ الآن» opened the main page).
        setIntent(intent)
        open(intent)
    }

    /** A notification's tap says which page it is about. */
    private fun open(intent: Intent) {
        if (intent.getStringExtra(EXTRA_OPEN) == OPEN_DOWNLOADS) AppEntry.openDownloads()
        // What only one of the two apps can be opened by: a notice of the account, in the app that has accounts.
        Flavor.opened(intent)
    }
}
