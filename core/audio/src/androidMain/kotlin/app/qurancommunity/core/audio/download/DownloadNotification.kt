package app.qurancommunity.core.audio.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import app.qurancommunity.core.audio.R
import app.qurancommunity.core.model.RecitationDownloads
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.seconds

/** The quiet notification while the recitation downloads: a title and how far the surah is. A tap opens the app. */
internal class DownloadNotification(private val context: Context) {

    fun build(percent: Int): Notification {
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.recitation_download_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(context.getString(R.string.recitation_download_title))
            .setProgress(WHOLE, percent, percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .build()
    }

    /** Calls [show] as the downloads move, at most once a second. */
    suspend fun follow(downloads: StateFlow<RecitationDownloads>, show: suspend (Notification) -> Unit) {
        downloads.map { (it.fraction * WHOLE).toInt() }.distinctUntilChanged().conflate().collect { percent ->
            show(build(percent))
            delay(1.seconds)
        }
    }

    companion object {
        const val ID = 41
        private const val CHANNEL = "recitation-downloads"
        private const val WHOLE = 100
    }
}
