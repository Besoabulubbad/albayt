package app.qurancommunity.core.audio.download

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Runs the download queue on Android 13 and earlier, where [RecitationTransferService] does not exist: a worker in the
 * foreground, so a long surah is not cut off after ten minutes.
 */
class RecitationDownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val downloader: RecitationDownloader,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = coroutineScope {
        val notification = DownloadNotification(applicationContext)
        val shown = launch { notification.follow(downloader.downloads, ::toForeground) }
        val outcome = downloader.run()
        shown.cancel()
        if (outcome == RecitationOutcome.NoConnection) Result.retry() else Result.success()
    }

    /** Refused when the system runs the work again with the app in the background: it then goes on as short work. */
    private suspend fun toForeground(notification: Notification) {
        runCatching {
            setForeground(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ForegroundInfo(
                        DownloadNotification.ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                    )
                } else {
                    ForegroundInfo(DownloadNotification.ID, notification)
                },
            )
        }
    }
}

/** Builds [RecitationDownloadWorker] with the app's downloader; other workers fall through. */
class RecitationWorkerFactory(private val downloader: RecitationDownloader) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == RecitationDownloadWorker::class.qualifiedName) {
            RecitationDownloadWorker(appContext, workerParameters, downloader)
        } else {
            null
        }
}
