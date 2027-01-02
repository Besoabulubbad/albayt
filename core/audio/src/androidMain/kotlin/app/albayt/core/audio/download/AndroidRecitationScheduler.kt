package app.albayt.core.audio.download

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.annotation.RequiresApi
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.common.Connections
import java.util.concurrent.TimeUnit

/**
 * Runs the queue as Android advises for downloads a person starts (ADR 0034): a user-initiated transfer from Android
 * 14, WorkManager before it. Starting again replaces the run under way, which carries on from the bytes already here.
 * A transfer does not outlive a restart of the phone or an update of the app, so a small job looks in after it.
 */
internal class AndroidRecitationScheduler(
    private val context: Context,
    private val downloaders: RecitationDownloaders,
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
        val bytes = downloaders.each.sumOf { one ->
            one.downloads.value.queue.sumOf { RecitationFiles.bytes(it, one.reciter) }
        }
        jobs().schedule(transfer(context, allowMobileData, bytes))
    }

    private fun jobs() = context.getSystemService(JobScheduler::class.java)

    private fun network(allowMobileData: Boolean): Constraints {
        val constraints = Constraints.Builder()
        if (allowMobileData) {
            constraints.setRequiredNetworkType(NetworkType.CONNECTED)
        } else {
            constraints.setRequiredNetworkRequest(Connections.wifi(), NetworkType.UNMETERED)
        }
        return constraints.build()
    }

    private fun choice(allowMobileData: Boolean) = workDataOf(WIFI_ONLY to !allowMobileData)

    /** WorkManager keeps this over a restart; the worker ends it once nothing is asked for. */
    private fun keepResuming(allowMobileData: Boolean) {
        val request = PeriodicWorkRequestBuilder<RecitationDownloadWorker>(RESUME_MINUTES, TimeUnit.MINUTES)
            .setInitialDelay(RESUME_MINUTES, TimeUnit.MINUTES)
            .setConstraints(network(allowMobileData))
            .setInputData(choice(allowMobileData))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(RESUME_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    private fun startWork(allowMobileData: Boolean) {
        val request = OneTimeWorkRequestBuilder<RecitationDownloadWorker>()
            .setConstraints(network(allowMobileData))
            .setInputData(choice(allowMobileData))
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

        /** Carried with the job and the work: true when the reader chose «Wi-Fi فقط». */
        const val WIFI_ONLY = "wifiOnly"

        /**
         * The transfer of [bytes] as the system is asked to run it. «Wi-Fi فقط» is Wi-Fi also behind a VPN; any
         * network is any, a VPN included ([Connections]).
         */
        @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        internal fun transfer(context: Context, allowMobileData: Boolean, bytes: Long): JobInfo =
            JobInfo.Builder(JOB_ID, ComponentName(context, RecitationTransferService::class.java))
                .setUserInitiated(true)
                .setRequiredNetwork(if (allowMobileData) Connections.any() else Connections.wifi())
                .setEstimatedNetworkBytes(bytes, 0)
                .setExtras(PersistableBundle().apply { putBoolean(WIFI_ONLY, !allowMobileData) })
                .build()
        private const val BACKOFF_SECONDS = 30L
    }
}
