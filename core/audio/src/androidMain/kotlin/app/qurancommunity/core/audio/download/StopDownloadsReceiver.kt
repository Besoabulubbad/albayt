package app.qurancommunity.core.audio.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** «أوقف التنزيل» in the notification: the same as in «التنزيلات», every surah still asked for is let go. */
class StopDownloadsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val downloader = (context.applicationContext as RecitationDownloaderOwner).recitationDownloader
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                downloader.cancel(downloader.load().queue)
            } finally {
                pending.finish()
            }
        }
    }
}
