package app.qurancommunity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.qurancommunity.app.shared.App
import app.qurancommunity.app.shared.AppEntry
import app.qurancommunity.core.audio.download.EXTRA_OPEN
import app.qurancommunity.core.audio.download.OPEN_DOWNLOADS

/** The single Activity: edge-to-edge, hosting the shared UI. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
