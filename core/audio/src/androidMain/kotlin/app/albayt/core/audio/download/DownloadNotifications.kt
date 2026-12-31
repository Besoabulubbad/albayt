package app.albayt.core.audio.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import app.albayt.core.audio.R
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.notificationLook
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.inAppLanguage
import app.albayt.core.localization.spokenLanguage
import app.albayt.core.model.RecitationDownloads
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.seconds

/**
 * What the phone shows while the recitation downloads (owner, 2026-12-22): the surah, how far it is and how many wait,
 * with «أوقف التنزيل»; then that it is done, or what it waits for. Quiet: no sound, no pop-up. A tap opens «التنزيلات».
 */
internal class DownloadNotifications(private val context: Context, private val names: SurahNames) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val look = context.notificationLook()
    private val format get() = AppFormatter(spokenLanguage())
    private val words get() = context.inAppLanguage()

    init {
        val channel = NotificationChannel(
            CHANNEL,
            words.getString(R.string.recitation_download_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    /** Before anything is known: the system wants a notification at once. */
    fun starting(): Notification = builder(R.string.recitation_download_title)
        .setProgress(WHOLE, 0, true)
        .setOngoing(true)
        .addAction(stopAction())
        .build()

    /** Calls [show] with the surah and its progress as they move, at most once a second. */
    suspend fun follow(downloads: StateFlow<RecitationDownloads>, show: suspend (Notification) -> Unit) {
        manager.cancel(ENDED) // «ينتظر الاتصال» from before
        downloads.map { Progress(it.current, (it.fraction * WHOLE).toInt(), it.queue.size - 1) }
            .distinctUntilChanged().conflate().collect { now ->
                if (now.surah != null) show(progress(now.surah, now))
                delay(1.seconds)
            }
    }

    /** How the run ended: done, what is missing, or what it waits for. Nothing when the reader stopped it. */
    fun ended(outcome: RecitationOutcome, before: RecitationDownloads, after: RecitationDownloads) = when (outcome) {
        RecitationOutcome.Done -> when {
            after.failed.any { it !in before.failed } ->
                end(R.string.recitation_download_partly, R.string.recitation_download_partly_details)
            after.present.size > before.present.size ->
                end(R.string.recitation_download_done, R.string.recitation_download_done_details)
            else -> Unit
        }
        RecitationOutcome.Stopped -> Unit
        RecitationOutcome.NoConnection -> waiting()
        RecitationOutcome.NoSpace ->
            end(R.string.recitation_download_paused, R.string.recitation_download_no_space)
    }

    fun waiting() = end(R.string.recitation_download_paused, R.string.recitation_download_waiting)

    private suspend fun progress(surah: Int, now: Progress): Notification {
        val title = words.getString(
            R.string.recitation_download_surah,
            names.of(surah)?.let(format::surah) ?: format.digits(surah),
        )
        val percent = format.percent(now.percent)
        val text = if (now.waiting > 0) {
            words.getString(R.string.recitation_download_queue, percent, format.digits(now.waiting))
        } else {
            percent
        }
        return builder(R.string.recitation_download_title)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(WHOLE, now.percent, false)
            .setOngoing(true)
            .addAction(stopAction())
            .build()
    }

    private fun end(@StringRes title: Int, @StringRes text: Int) = manager.notify(
        ENDED,
        builder(title).setContentText(words.getString(text)).setAutoCancel(true).build(),
    )

    /** The app's mark and accent (design v10 N1); the system's download icon where the app gives none. */
    private fun builder(@StringRes title: Int) = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(look?.smallIcon ?: android.R.drawable.stat_sys_download)
        .apply { look?.let { color = it.accent } }
        .setContentTitle(words.getString(title))
        .setOnlyAlertOnce(true)
        .setContentIntent(openDownloads())

    private fun openDownloads(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(EXTRA_OPEN, OPEN_DOWNLOADS)
        return PendingIntent.getActivity(context, 0, launch, UPDATE)
    }

    private fun stopAction(): NotificationCompat.Action {
        val stop = PendingIntent.getBroadcast(context, 0, Intent(context, StopDownloadsReceiver::class.java), UPDATE)
        return NotificationCompat.Action(0, words.getString(R.string.recitation_download_stop), stop)
    }

    /** [surah] being fetched, [percent] of it here, and how many are [waiting] after it. */
    private data class Progress(val surah: Int?, val percent: Int, val waiting: Int)

    companion object {
        /** The notification of a run under way, and the one that says how it ended. */
        const val RUNNING = 41
        private const val ENDED = 42
        private const val CHANNEL = "recitation-downloads"
        private const val WHOLE = 100
        private const val UPDATE = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}

/** In the activity's intent when a download's notification was tapped: which page to open. */
const val EXTRA_OPEN = "app.albayt.open"
const val OPEN_DOWNLOADS = "downloads"
