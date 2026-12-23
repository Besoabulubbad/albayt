package app.albayt.core.update

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.UpdateState
import java.util.concurrent.TimeUnit

/**
 * The check in the background, about twice a day (ADR 0041): it asks for the small file, and when that brings a
 * version the app did not know, it tells the person with one notification. It fetches nothing else.
 */
internal class UpdateCheckWorker(
    context: Context,
    parameters: WorkerParameters,
    private val updates: AppUpdates,
    private val notifications: UpdateNotifications,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = when (updates.check()) {
        CheckOutcome.Unreachable -> Result.retry()
        CheckOutcome.UpToDate, CheckOutcome.Known -> Result.success()
        // Told once: a version the app already knew of, from here or from a check while it was open, is not new.
        CheckOutcome.Found -> {
            (updates.state.value as? UpdateState.Found)?.let(notifications::found)
            Result.success()
        }
    }
}

/** Builds [UpdateCheckWorker] with the app's own updater. */
class UpdateWorkerFactory internal constructor(
    private val updates: AppUpdates,
    private val notifications: UpdateNotifications,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == UpdateCheckWorker::class.java.name) {
            UpdateCheckWorker(appContext, workerParameters, updates, notifications)
        } else {
            null
        }
}

/**
 * Keeps the background check running, about twice a day, on any connection. Its notice is for a person who is not
 * in the app: it goes away once the app is on screen, and is not shown while it is. The line on the main page
 * carries the update there.
 */
class UpdateSchedule internal constructor(
    private val context: Context,
    private val notifications: UpdateNotifications,
) {
    fun start() {
        val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val check = PeriodicWorkRequestBuilder<UpdateCheckWorker>(EVERY_HOURS, TimeUnit.HOURS)
            .setConstraints(connected)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, check)
        (context.applicationContext as? Application)?.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                private var started = 0

                override fun onActivityStarted(activity: Activity) {
                    started++
                    notifications.appInFront()
                }

                override fun onActivityStopped(activity: Activity) {
                    started--
                    if (started <= 0) notifications.appLeft()
                }

                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    private companion object {
        const val NAME = "update-check"
        const val EVERY_HOURS = 12L
    }
}
