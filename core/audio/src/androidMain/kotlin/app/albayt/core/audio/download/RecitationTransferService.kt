package app.albayt.core.audio.download

import android.app.Notification
import android.app.job.JobParameters
import android.app.job.JobService
import android.os.Build
import androidx.annotation.RequiresApi
import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.audio.SurahNames
import app.albayt.core.common.Connections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The application, which holds what the system's own creations need: the app's downloaders, and the names. */
interface RecitationDownloaderOwner {
    val recitationDownloaders: RecitationDownloaders
    val surahNames: SurahNames
}

/**
 * Runs the download queue as a user-initiated data transfer (Android 14 and later, ADR 0034): it goes on after leaving
 * or closing the app, waits for the network the reader chose, and shows its progress in a notification.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class RecitationTransferService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val owner = application as RecitationDownloaderOwner
        val downloaders = owner.recitationDownloaders
        val notifications = DownloadNotifications(this, owner.surahNames)
        // The system needs a notification at once.
        show(params, notifications.starting())
        work = scope.launch {
            // The system woke this for a Wi-Fi network; one that spends mobile data all the same (a phone's hotspot)
            // is not what «Wi-Fi فقط» allows. It waits, and is run again later.
            val wifiOnly = params.extras.getBoolean(AndroidRecitationScheduler.WIFI_ONLY, false)
            if (wifiOnly && Connections.metered(this@RecitationTransferService)) {
                notifications.waiting()
                jobFinished(params, true)
                return@launch
            }
            val outcome = downloaders.run { downloader ->
                val before = downloader.load()
                val shown = launch { notifications.follow(downloader.downloads) { show(params, it) } }
                val outcome = downloader.run()
                shown.cancel()
                notifications.ended(outcome, before, downloader.downloads.value)
                outcome
            }
            val again = outcome == RecitationOutcome.NoConnection
            if (!again) AndroidRecitationScheduler.cancelResume(this@RecitationTransferService)
            jobFinished(params, again)
        }
        return true
    }

    private fun show(params: JobParameters, notification: Notification) =
        setNotification(params, DownloadNotifications.RUNNING, notification, JOB_END_NOTIFICATION_POLICY_REMOVE)

    /** The transfer uses the phone's network of the moment: a file cut off by the change is taken up again. */
    override fun onNetworkChanged(params: JobParameters) = Unit

    /** The network went, or the reader stopped it from the system's running tasks. What is here of a file is kept. */
    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        when (params.stopReason) {
            JobParameters.STOP_REASON_USER -> AndroidRecitationScheduler.cancelResume(this)
            // Started again under another choice of networks, or let go: nothing to say.
            JobParameters.STOP_REASON_CANCELLED_BY_APP -> Unit
            else -> DownloadNotifications(this, (application as RecitationDownloaderOwner).surahNames).waiting()
        }
        return params.stopReason != JobParameters.STOP_REASON_USER
    }
}
