package app.albayt.core.update

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.seconds

/**
 * What the things Android creates by itself need of the app's updater: the service behind «حدّث». It is set when the
 * app starts ([UpdateSchedule.start]), which is before Android creates any of them.
 */
internal class UpdateParts(
    val updates: AppUpdates,
    val notifications: UpdateNotifications,
    val dispatchers: DispatcherProvider,
) {
    /** Whether this process has begun to see to the update that started it ([AfterTheUpdate]): once is enough. */
    val seesToUpdate = AtomicBoolean(false)

    companion object {
        @Volatile
        var current: UpdateParts? = null
    }
}

/**
 * «حدّث» and «أعد المحاولة» on the update's notification (design v10 U6): the file is fetched without opening the app.
 *
 * It is a foreground service of the kind Android has for moving data, started by the press itself. A press on a
 * notification is one of the moments Android lets such a service start while the app is not on screen, on every
 * version the app runs on; a transfer job of the kind the recitation uses (ADR 0034) may only be asked for while the
 * app is on screen. The process stays alive while the file comes, and the same notification shows how far it is,
 * then how it ended: ready, with «ثبّت», or why it stopped, with «أعد المحاولة».
 *
 * This only starts the download and keeps it running. The cycle itself fetches and checks the file as always
 * (`SelfUpdates`): nothing is ready that did not pass `AppFile.check`.
 */
class UpdateDownloadService : Service() {

    private var work: Job? = null

    /** Whether the service ended by itself, having said how the download ended or taken its notification away. */
    private var ended = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val parts = UpdateParts.current
        // Android wants the notification at once, whatever comes next.
        foreground((parts?.notifications ?: UpdateNotifications(this)).starting())
        work?.cancel()
        ended = false
        if (parts == null) {
            // A build that asks nowhere for updates has nothing to fetch.
            leave()
        } else {
            work = CoroutineScope(parts.dispatchers.main).launch {
                // How it ended is acted on only after everything that followed the download has wound up.
                val end = fetch(parts.updates, parts.notifications)
                if (end == null) leave() else say(end, parts.notifications)
            }
        }
        // Not started again by Android if it ends the process: what is here of the file is kept, and «حدّث» goes on.
        return START_NOT_STICKY
    }

    /**
     * Starts the download and follows it. Returns how it ended, for the notification to say; or null when there is
     * nothing to say: the person is in the app, where its line carries the update on, or nothing is on offer.
     */
    private suspend fun fetch(updates: AppUpdates, notifications: UpdateNotifications): UpdateState.Found? =
        coroutineScope {
            // A process that has just started knows nothing yet: asking brings back what was found, and anything
            // newer.
            if (updates.state.value !is UpdateState.Found) updates.check()
            updates.download()
            val progress = launch { progress(updates, notifications) }
            val (state, front) = combine(updates.state, notifications.inFront, ::Pair)
                .first { (now, onScreen) -> onScreen || now !is UpdateState.Downloading }
            progress.cancel()
            (state as? UpdateState.Found)?.takeUnless { front }
        }

    /** How it ended takes the place of the progress, and stays after this service is gone. */
    private fun say(end: UpdateState.Found, notifications: UpdateNotifications) {
        ended = true
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        notifications.show(end)
        stopSelf()
    }

    /** Shows how far the download is as it moves, at most once a second: Android drops changes that come faster. */
    private suspend fun progress(updates: AppUpdates, notifications: UpdateNotifications) {
        updates.state.filterIsInstance<UpdateState.Downloading>()
            .distinctUntilChanged { old, new -> old.release == new.release && old.percent == new.percent }
            .conflate()
            .collect { downloading ->
                notifications.show(downloading)
                delay(1.seconds)
            }
    }

    private fun foreground(notification: Notification) {
        val moving = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, UpdateNotifications.ID, notification, moving)
        } catch (_: IllegalStateException) {
            // Android would not put it in the foreground: from Android 12 it may refuse a start from the background,
            // and from Android 15 it refuses once the day's time for such work is used up. The download starts all
            // the same, without Android's promise to keep it running.
        }
    }

    /** The service goes and takes its notification with it. */
    private fun leave() {
        ended = true
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        UpdateParts.current?.notifications?.clear()
        stopSelf()
    }

    /**
     * Android lets work of this kind run six hours a day while the app is not on screen, far more than this file
     * needs. When it says the time is up, the service has to go at once. What is here of the file is kept.
     */
    override fun onTimeout(startId: Int, fgsType: Int) = leave()

    override fun onDestroy() {
        // Ended from outside while the file was still coming: no notification is left saying that it comes. Not when
        // the service ended by itself: Android destroys it the moment it asks to stop, and what it said must stay.
        if (!ended && work?.isActive == true) UpdateParts.current?.notifications?.clear()
        work?.cancel()
        super.onDestroy()
    }
}
