package app.albayt.core.audio.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** «أوقف التنزيل» in the notification: the same as in «التنزيلات», every surah still asked for is let go. */
class StopDownloadsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val downloaders = (context.applicationContext as RecitationDownloaderOwner).recitationDownloaders
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                downloaders.letGo()
            } finally {
                pending.finish()
            }
        }
    }
}
