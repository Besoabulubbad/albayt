package app.albayt.core.update

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.UpdateState
import java.util.concurrent.TimeUnit

/**
 * The check in the background, about twice a day (ADR 0041): it asks for the small file, and when that brings a
 * version the app did not know, it tells the person with the update's notification. It fetches nothing else: the
 * app file comes when the person presses «حدّث», there or in the app.
 *
 * It also runs at once when the phone is told that a version was published (ADR 0049). The word may arrive a
 * minute or two before the published file's fixed address shows that version, so the version's own address is asked
 * then ([SelfUpdates]); and while the check still finds less than it was told of, it is asked again, a few times.
 */
internal class UpdateCheckWorker(
    context: Context,
    parameters: WorkerParameters,
    private val updates: AppUpdates,
    private val notifications: UpdateNotifications,
    private val check: suspend (Told?) -> CheckOutcome,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        // This process may have started for this check alone: the person's choice is read before anything is said.
        notifications.heed()
        val told = inputData.getInt(TOLD_OF, 0)
        val word = if (told > 0) Told(told, everyone = inputData.getBoolean(TOLD_EVERYONE, false)) else null
        val outcome = checked(word)
        val known = (updates.state.value as? UpdateState.Found)?.release?.version?.code ?: updates.running.code
        return if (outcome == Result.success() && known < told && runAttemptCount < TRIES) Result.retry() else outcome
    }

    private suspend fun checked(word: Told?): Result = when (check(word)) {
        CheckOutcome.Unreachable, CheckOutcome.Unwell -> Result.retry()
        // Told once: a version the app already knew of, from here or from a check while it was open, is not new.
        CheckOutcome.Known -> Result.success()
        // Nothing is on offer: what the notification said of a version is over. If it says that the update is
        // done, it stays; this check may be the new version's first, in the second it started.
        CheckOutcome.UpToDate -> {
            notifications.clear()
            Result.success()
        }
        CheckOutcome.Found -> {
            (updates.state.value as? UpdateState.Found)?.let(notifications::offer)
            Result.success()
        }
    }
}

/** The version the phone was told of, when the check runs because it was told. */
internal const val TOLD_OF = "told"

/** Whether that word went to everyone, or only to phones that chose early versions. */
internal const val TOLD_EVERYONE = "told-everyone"

/** How many times a check that was told of a version looks again for it. */
private const val TRIES = 6

/** Builds [UpdateCheckWorker] with the app's own updater; [check] asks it, with the word the phone was told. */
class UpdateWorkerFactory internal constructor(
    private val updates: AppUpdates,
    private val notifications: UpdateNotifications,
    private val check: suspend (Told?) -> CheckOutcome,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == UpdateCheckWorker::class.java.name) {
            UpdateCheckWorker(appContext, workerParameters, updates, notifications, check)
        } else {
            null
        }
}

/**
 * What the update does outside the app's screens, set going once when the app starts:
 * - the background check, about twice a day, on any connection;
 * - the notification's rule: it is for a person who is not in the app, so it goes away once the app is on screen,
 *   and is not shown while it is. The line on the main page carries the update there;
 * - the way back to the app after its own update, when Android does not say that there was one ([AfterTheUpdate]);
 * - what the notification's own buttons need: «حدّث» finds the app's updater ([UpdateDownloadService]), and «ثبّت»,
 *   which opens the app, is passed on to its screens ([AppScreens]);
 * - a download the person started in the app, when they leave it: the notification takes it up ([takeUp]).
 */
class UpdateSchedule internal constructor(
    private val context: Context,
    private val updates: SelfUpdates,
    private val notifications: UpdateNotifications,
    private val dispatchers: DispatcherProvider,
) {
    fun start() {
        val parts = UpdateParts(updates, notifications, dispatchers)
        UpdateParts.current = parts
        // This start may be the new version's first, and Android may never say so.
        AfterTheUpdate(parts, WayBack(context, notifications)).atStart()
        val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val check = PeriodicWorkRequestBuilder<UpdateCheckWorker>(EVERY_HOURS, TimeUnit.HOURS)
            .setConstraints(connected)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, check)
        (context.applicationContext as? Application)
            ?.registerActivityLifecycleCallbacks(
                AppScreens(notifications, updates::readAfterInstall, ::takeUp, updates::askInstall),
            )
    }

    /**
     * The app left the screen. A file that is still coming is the person's own, whoever it was pressed for: the
     * service behind the notification's «حدّث» is started, and follows the same download from where it is, with the
     * app off the screen: its percent, then that it is ready, or why it stopped (the answers to round 4, point 8).
     * Android keeps the app alive while that service runs. Nothing else is taken up: a version that is only on
     * offer, or a file that is ready, is told of as before.
     *
     * Android lets a foreground service start as the app "transitions from a user-visible state, such as an
     * activity" (its documentation, "Restrictions on starting a foreground service from the background"). Where it
     * refuses all the same, the download goes on as it did before this: for as long as Android keeps the app.
     */
    private fun takeUp() {
        if (updates.state.value !is UpdateState.Downloading) return
        try {
            ContextCompat.startForegroundService(context, Intent(context, UpdateDownloadService::class.java))
        } catch (_: IllegalStateException) {
            // Refused: nothing is shown, and nothing is lost.
        }
    }

    /**
     * A message reached the phone (ADR 0049). When it is the word that a version is published, with the version's
     * number, that version is asked for now, not at the next check. Any other message is left alone, and so is the
     * word of a version the app already is or already knows. [everyone] says that the word went to every phone, and
     * not only to those that chose early versions.
     */
    fun told(message: Map<String, String>, everyone: Boolean) {
        val told = message[CODE]?.toIntOrNull()?.takeIf { message[KIND] == UPDATE } ?: return
        val known = (updates.state.value as? UpdateState.Found)?.release?.version?.code ?: updates.running.code
        if (told <= known) return
        val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val check = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
            .setConstraints(connected)
            .setInputData(workDataOf(TOLD_OF to told, TOLD_EVERYONE to everyone))
            .setBackoffCriteria(BackoffPolicy.LINEAR, WAIT_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, check)
    }

    private companion object {
        const val NAME = "update-check"
        const val NOW = "update-check-told"
        const val EVERY_HOURS = 12L
        const val WAIT_SECONDS = 30L
        const val KIND = "kind"
        const val UPDATE = "update"
        const val CODE = "code"
    }
}
