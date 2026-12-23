package app.albayt.core.update

import android.app.Application
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.UpdateState
import java.util.concurrent.TimeUnit

/**
 * The check in the background, about twice a day (ADR 0041): it asks for the small file, and when that brings a
 * version the app did not know, it tells the person with the update's notification. It fetches nothing else: the
 * app file comes when the person presses «حدّث», there or in the app.
 */
internal class UpdateCheckWorker(
    context: Context,
    parameters: WorkerParameters,
    private val updates: AppUpdates,
    private val notifications: UpdateNotifications,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = when (updates.check()) {
        CheckOutcome.Unreachable -> Result.retry()
        // Told once: a version the app already knew of, from here or from a check while it was open, is not new.
        CheckOutcome.Known -> Result.success()
        // The app is updated: what the notification said of the version before is over.
        CheckOutcome.UpToDate -> {
            notifications.clear()
            Result.success()
        }
        CheckOutcome.Found -> {
            (updates.state.value as? UpdateState.Found)?.let(notifications::show)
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
 * What the update does outside the app's screens, set going once when the app starts:
 * - the background check, about twice a day, on any connection;
 * - the notification's rule: it is for a person who is not in the app, so it goes away once the app is on screen,
 *   and is not shown while it is. The line on the main page carries the update there;
 * - what the notification's own buttons need: «حدّث» finds the app's updater ([UpdateDownloadService]), and «ثبّت»,
 *   which opens the app, is passed on to its screens ([AppScreens]).
 */
class UpdateSchedule internal constructor(
    private val context: Context,
    private val updates: SelfUpdates,
    private val notifications: UpdateNotifications,
    private val dispatchers: DispatcherProvider,
) {
    fun start() {
        UpdateParts.current = UpdateParts(updates, notifications, dispatchers)
        val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val check = PeriodicWorkRequestBuilder<UpdateCheckWorker>(EVERY_HOURS, TimeUnit.HOURS)
            .setConstraints(connected)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, check)
        (context.applicationContext as? Application)
            ?.registerActivityLifecycleCallbacks(AppScreens(notifications, updates::askInstall))
    }

    private companion object {
        const val NAME = "update-check"
        const val EVERY_HOURS = 12L
    }
}
