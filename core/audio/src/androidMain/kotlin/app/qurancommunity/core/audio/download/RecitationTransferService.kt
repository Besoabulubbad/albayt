package app.qurancommunity.core.audio.download

import android.app.job.JobParameters
import android.app.job.JobService
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The application, which holds the app's one downloader: the system creates [RecitationTransferService] itself. */
interface RecitationDownloaderOwner {
    val recitationDownloader: RecitationDownloader
}

/**
 * Runs the download queue as a user-initiated data transfer (Android 14 and later, ADR 0034): it goes on after leaving
 * the app, waits for the network the reader chose, and is listed in the system's running tasks, where it can be
 * stopped.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class RecitationTransferService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val downloader = (application as RecitationDownloaderOwner).recitationDownloader
        val notification = DownloadNotification(this)
        // The system needs the notification at once.
        setNotification(params, DownloadNotification.ID, notification.build(0), JOB_END_NOTIFICATION_POLICY_REMOVE)
        work = scope.launch {
            val shown = launch {
                notification.follow(downloader.downloads) {
                    setNotification(params, DownloadNotification.ID, it, JOB_END_NOTIFICATION_POLICY_REMOVE)
                }
            }
            val outcome = downloader.run()
            shown.cancel()
            jobFinished(params, outcome == RecitationOutcome.NoConnection)
        }
        return true
    }

    /** The transfer uses the phone's network of the moment: a file cut off by the change is taken up again. */
    override fun onNetworkChanged(params: JobParameters) = Unit

    /** The network went, or the reader stopped it from the system. What is here of a file is kept. */
    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return params.stopReason != JobParameters.STOP_REASON_USER
    }
}
