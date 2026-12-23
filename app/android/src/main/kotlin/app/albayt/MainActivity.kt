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
        // The splash is the mark alone, and leaves with the first frame (design v10 I3).
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Only when it is new: turning the phone creates it again with the same intent.
        if (savedInstanceState == null) open(intent)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    /** A notification's tap says which page it is about. */
    private fun open(intent: Intent) {
        if (intent.getStringExtra(EXTRA_OPEN) == OPEN_DOWNLOADS) AppEntry.openDownloads()
    }
}
