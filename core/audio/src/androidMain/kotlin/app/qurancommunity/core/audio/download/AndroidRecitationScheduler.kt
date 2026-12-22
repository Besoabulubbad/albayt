package app.qurancommunity.core.audio.download

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Runs the queue as Android advises for downloads a person starts (ADR 0034): a user-initiated transfer from Android
 * 14, WorkManager before it. Starting again replaces the run under way, which carries on from the bytes already here.
 * A transfer does not outlive a restart of the phone or an update of the app, so a small job looks in after it.
 */
internal class AndroidRecitationScheduler(
    private val context: Context,
    private val downloader: RecitationDownloader,
) : RecitationDownloadScheduler {

    override fun start(allowMobileData: Boolean) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startTransfer(allowMobileData)
            keepResuming(allowMobileData)
        } else {
            startWork(allowMobileData)
        }

    override fun stop() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            jobs().cancel(JOB_ID)
            cancelResume(context)
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun startTransfer(allowMobileData: Boolean) {
        val network = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!allowMobileData) network.addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val bytes = downloader.downloads.value.queue.sumOf(RecitationFiles::bytes)
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, RecitationTransferService::class.java))
            .setUserInitiated(true)
            .setRequiredNetwork(network.build())
            .setEstimatedNetworkBytes(bytes, 0)
            .build()
        jobs().schedule(job)
    }

    private fun jobs() = context.getSystemService(JobScheduler::class.java)

    private fun network(allowMobileData: Boolean) = Constraints.Builder()
        .setRequiredNetworkType(if (allowMobileData) NetworkType.CONNECTED else NetworkType.UNMETERED)
        .build()

    /** WorkManager keeps this over a restart; the worker ends it once nothing is asked for. */
    private fun keepResuming(allowMobileData: Boolean) {
        val request = PeriodicWorkRequestBuilder<RecitationDownloadWorker>(RESUME_MINUTES, TimeUnit.MINUTES)
            .setInitialDelay(RESUME_MINUTES, TimeUnit.MINUTES)
            .setConstraints(network(allowMobileData))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(RESUME_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    private fun startWork(allowMobileData: Boolean) {
        val request = OneTimeWorkRequestBuilder<RecitationDownloadWorker>()
            .setConstraints(network(allowMobileData))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val WORK_NAME = "recitation-downloads"
        private const val RESUME_NAME = "recitation-resume"

        /** The shortest period WorkManager has. */
        private const val RESUME_MINUTES = 15L

        fun cancelResume(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(RESUME_NAME)
        }

        /** Outside the range WorkManager may use for its own jobs (`WorkManagerSetup`). */
        const val JOB_ID = 1
        private const val BACKOFF_SECONDS = 30L
    }
}
