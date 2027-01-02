package app.albayt.core.audio.download

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.audio.SurahNames
import app.albayt.core.common.Connections
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Runs the download queue with WorkManager. On Android 13 and earlier it is the download itself, in the foreground, so
 * a long surah is not cut off after ten minutes. From Android 14 it is the net under [RecitationTransferService]: it
 * looks in now and then, and goes on with what a restart of the phone or an update of the app cut off.
 */
class RecitationDownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val downloaders: RecitationDownloaders,
    private val names: SurahNames,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = coroutineScope {
        if (!downloaders.waiting()) {
            AndroidRecitationScheduler.cancelResume(applicationContext)
            return@coroutineScope Result.success()
        }
        if (downloaders.running()) return@coroutineScope Result.success() // the transfer has it
        // «Wi-Fi فقط» does not allow a Wi-Fi that spends mobile data (a phone's hotspot): later, then.
        val wifiOnly = inputData.getBoolean(AndroidRecitationScheduler.WIFI_ONLY, false)
        if (wifiOnly && Connections.metered(applicationContext)) return@coroutineScope Result.retry()
        val notifications = DownloadNotifications(applicationContext, names)
        val outcome = downloaders.run { downloader ->
            val before = downloader.load()
            val shown = launch { notifications.follow(downloader.downloads, ::show) }
            val outcome = try {
                downloader.run()
            } finally {
                shown.cancel()
                manager.cancel(DownloadNotifications.RUNNING)
            }
            notifications.ended(outcome, before, downloader.downloads.value)
            outcome
        }
        if (outcome == RecitationOutcome.NoConnection) return@coroutineScope Result.retry()
        AndroidRecitationScheduler.cancelResume(applicationContext)
        Result.success()
    }

    private val manager = context.getSystemService(NotificationManager::class.java)

    /**
     * In the foreground before Android 14; the system refuses when it runs the work again with the app in the
     * background, and the work then goes on as short work, with a plain notification as from Android 14.
     */
    private suspend fun show(notification: Notification) {
        val foreground = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            runCatching { setForeground(foreground(notification)) }.isSuccess
        if (!foreground) manager.notify(DownloadNotifications.RUNNING, notification)
    }

    private fun foreground(notification: Notification) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ForegroundInfo(DownloadNotifications.RUNNING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    } else {
        ForegroundInfo(DownloadNotifications.RUNNING, notification)
    }
}

/** Builds [RecitationDownloadWorker] with the app's downloaders; other workers fall through. */
class RecitationWorkerFactory(
    private val downloaders: RecitationDownloaders,
    private val names: SurahNames,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == RecitationDownloadWorker::class.qualifiedName) {
            RecitationDownloadWorker(appContext, workerParameters, downloaders, names)
        } else {
            null
        }
}
