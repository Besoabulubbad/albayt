package app.albayt.core.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import app.albayt.core.common.NotificationLookOwner
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.inAppLanguage
import app.albayt.core.localization.spokenLanguage
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateNotices
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * The update's one notification, for a person who is not in the app (ADR 0041; design v10 U6). It tells of a version
 * the background check found, with «حدّث», and then changes in place: the download with its progress, the file ready
 * with «ثبّت», or why it stopped with «أعد المحاولة».
 *
 * It makes no sound and no vibration, on its own channel «تحديثات البيت» so it can be turned off. A tap opens the
 * app, where the main page's line carries the update: it goes once the app is on screen, and is not shown while it
 * is, or to a person who does not allow notifications.
 *
 * What the app says by itself (a version found in the background, an update that is done) is also the person's to
 * turn off in the app, with «تحديثات البيت» in الإعدادات ([notices]; the answers, round 4, point 6). What a download
 * they started says of itself is not: it is theirs, and Android wants a running download shown.
 *
 * One of its states has a channel of its own, «اكتمال تحديث البيت»: the update a person asked for is done, and the
 * app stayed closed. That one comes up over the screen, still without a sound, since it is their way back ([done]).
 */
internal class UpdateNotifications(
    private val context: Context,
    private val notices: UpdateNotices = UpdateNotices { flowOf(true) },
) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val format get() = AppFormatter(spokenLanguage())
    private val words get() = context.inAppLanguage()

    private val front = MutableStateFlow(false)

    /**
     * Whether the person wants to be told by the app itself, as last heard. It is written beside the app's settings
     * each time it changes, in a small file of its own that is read at once: the new version must know it in the
     * moment Android starts it to say that the update is done, before anything else of the app can be asked.
     */
    private val kept by lazy { context.getSharedPreferences(KEPT, Context.MODE_PRIVATE) }

    @Volatile
    private var known: Boolean? = null

    private val wanted: Boolean
        get() = known ?: kept.getBoolean(WANTED, true).also { known = it }

    private fun heard(now: Boolean) {
        if (now == wanted) return
        known = now
        kept.edit().putBoolean(WANTED, now).apply()
    }

    /** Reads the person's choice now, where there is a moment to: the background check, before it tells. */
    suspend fun heed() = heard(notices.wanted().first())

    /** Follows the person's choice for as long as [scope] lives, so that a switch turned in the app counts at once. */
    fun follow(scope: CoroutineScope) {
        scope.launch { notices.wanted().collect(::heard) }
    }

    /**
     * A version the background check found, which nobody asked about: told of unless the person turned
     * «تحديثات البيت» off, and then nothing is shown and nothing that was there is taken away.
     */
    fun offer(found: UpdateState.Found) {
        if (wanted) show(found)
    }

    /** Whether the app is on screen. */
    val inFront: StateFlow<Boolean> = front.asStateFlow()

    /** The channel, made the first time something is shown, by the name the phone's settings list it under. */
    private val channel: String by lazy {
        // Low importance: it shows in the shade and makes no sound.
        val made = NotificationChannel(
            CHANNEL,
            words.getString(R.string.update_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        made.description = words.getString(R.string.update_channel_about)
        manager.createNotificationChannel(made)
        CHANNEL
    }

    /** The channel of the notice that comes up over the screen, made the first time that notice is shown. */
    private val doneChannel: String by lazy {
        // High importance is what makes Android show it over the screen; without a sound or a vibration it is as
        // quiet as the other.
        val made = NotificationChannel(
            DONE_CHANNEL,
            words.getString(R.string.update_done_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
        made.description = words.getString(R.string.update_done_channel_about)
        made.setSound(null, null)
        made.enableVibration(false)
        manager.createNotificationChannel(made)
        DONE_CHANNEL
    }

    /**
     * What this process has said of an update that is done, while the app has not been on screen since and nothing
     * else has taken the notice's place.
     */
    private var saidDone: Done? = null

    /** The app is now [version]; [over] the screen is how it was said, or in the shade alone. */
    private class Done(val version: AppVersion, val over: Boolean)

    /** The app has the person's eyes: the line on the main page carries the update, and the notice goes. */
    @Synchronized
    fun appInFront() {
        front.value = true
        saidDone = null
        manager.cancel(ID)
    }

    @Synchronized
    fun appLeft() {
        front.value = false
    }

    /**
     * Shows where the update stands, in the place of what the notification said before. While the person is in the
     * app, where its line already says so, and when they do not allow the notification, nothing is shown and what
     * was there goes. One lock keeps "is it in front" and "show the notice" from crossing.
     */
    @Synchronized
    fun show(found: UpdateState.Found) {
        saidDone = null
        if (front.value || !allowed()) manager.cancel(ID) else manager.notify(ID, of(found))
    }

    /**
     * The app was updated to [version]: said in the same place, since on some phones the app stays closed after
     * Android replaces it. A tap opens it. Not said while the app is on screen, where the person sees it.
     *
     * [over] is for an update the person asked for a moment ago with «ثبّت»: it comes up over the screen, on its own
     * channel, because the app they were in has closed under their hand. An update that came any other way is said
     * in the shade alone, as everything else the update says.
     *
     * It stays until the person taps it, swipes it away or opens the app; only a newer version found takes its
     * place ([show]). A check that finds nothing newer leaves it ([clear]).
     */
    @Synchronized
    fun done(version: AppVersion, over: Boolean) {
        val done = Done(version, over)
        if (front.value || !allowed(done)) {
            manager.cancel(ID)
        } else {
            saidDone = done
            manager.notify(ID, doneNotice(done))
        }
    }

    /** Whether the notice of a finished update would come up now: the person lets it, by both of its channels. */
    fun tellsDone(): Boolean = wanted && allowed() && on(DONE_CHANNEL)

    /**
     * Looks at the notice again, a moment after [done] said it. As Android replaces an app it takes every
     * notification of that app away, and nothing orders that before the new version's notice: on a busy emulator
     * the two landed in the same thousandth of a second (26 December 2026). What Android took is put back. Not once
     * the person has opened the app, and not over anything the notification says now.
     */
    @Synchronized
    fun doneStill() {
        val done = saidDone ?: return
        if (front.value || !allowed(done)) return
        if (manager.activeNotifications.none { it.id == ID }) manager.notify(ID, doneNotice(done))
    }

    private fun doneNotice(done: Done): Notification {
        val text = words.getString(R.string.update_done_text, format.version(done.version.name))
        return resting(R.string.update_done_title, text, channel = if (done.over) doneChannel else channel)
            .addExtras(Bundle().apply { putBoolean(EXTRA_DONE, true) })
            // In the place of anything said before, it still comes up: Android would otherwise take it for a change.
            .setOnlyAlertOnce(!done.over)
            .build()
    }

    /**
     * Nothing is on offer any more: what the notification said of a version goes. The notice that an update is done
     * is not about a version on offer, and stays. The new version's first check always finds nothing newer, and it
     * may run in the same second the notice went up (found on the emulator, 26 December 2026: it took the notice
     * away before anyone could see it).
     */
    @Synchronized
    fun clear() {
        if (!saysDone()) manager.cancel(ID)
    }

    /**
     * Whether the notification now says that an update is done. This process may not be the one that said it, so
     * the notification itself is asked.
     */
    @Synchronized
    fun saysDone(): Boolean = saidDone != null ||
        manager.activeNotifications.any { it.id == ID && it.notification.extras.getBoolean(EXTRA_DONE) }

    /** Whether the person lets the app notify, and has not turned «تحديثات البيت» off: that answers for them all. */
    private fun allowed(): Boolean = manager.areNotificationsEnabled() && on(CHANNEL)

    private fun allowed(done: Done): Boolean = if (done.over) tellsDone() else wanted && allowed()

    /** Whether the person has not turned [channel] off; one that was never made is not off. */
    private fun on(channel: String): Boolean =
        manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE

    /** The notification for where the update stands. */
    fun of(found: UpdateState.Found): Notification = when (found) {
        is UpdateState.Available -> offered(found)
        is UpdateState.Downloading -> running()
            .setContentText(format.percent(found.percent))
            .setProgress(WHOLE, found.percent, false)
            .build()
        is UpdateState.Ready -> ready(found)
        is UpdateState.Failed -> stopped(found)
    }

    /** Before the download says how far it is: Android wants a running service's notification at once. */
    fun starting(): Notification = running().setProgress(WHOLE, 0, true).build()

    private fun brings(release: AppRelease): String = release.notes(english = format.language == AppLanguage.English)

    /** «تحديث متوفر للبيت», the version and its size, and «حدّث». A required update takes U4's title. */
    private fun offered(found: UpdateState.Available): Notification {
        val title = if (found.required) R.string.update_required_title else R.string.update_available_title
        val text = words.getString(
            R.string.update_version,
            format.version(found.release.version.name),
            format.megabytes(found.release.size),
        )
        return resting(title, text, brings(found.release)).addAction(action(R.string.update_now, download())).build()
    }

    /** «تحديث البيت جاهز», what installing does, and «ثبّت». */
    private fun ready(found: UpdateState.Ready): Notification {
        val text = words.getString(R.string.update_ready_text, format.version(found.release.version.name))
        val notification = resting(R.string.update_ready_title, text, brings(found.release))
        install()?.let { notification.addAction(action(R.string.update_install, it)) }
        return notification.build()
    }

    /**
     * «تعذّر تحديث البيت», why (one of U5's three, or one of the shared causes), and «أعد المحاولة». An install the
     * phone blocked has its file: its button is «ثبّت», which opens the app as it does on the ready update.
     */
    private fun stopped(found: UpdateState.Failed): Notification {
        val reason = when (found.failure) {
            UpdateFailure.NoConnection -> R.string.update_no_connection
            UpdateFailure.NoSpace -> R.string.update_no_space
            UpdateFailure.BadFile -> R.string.update_bad_file
            UpdateFailure.Service -> R.string.update_service
            UpdateFailure.Blocked -> R.string.update_blocked
            UpdateFailure.Unexpected -> R.string.update_unexpected
        }
        val notification = resting(R.string.update_failed_title, words.getString(reason))
        if (found.failure == UpdateFailure.Blocked) {
            install()?.let { notification.addAction(action(R.string.update_install, it)) }
        } else {
            notification.addAction(action(R.string.update_retry, download()))
        }
        return notification.build()
    }

    /** «يُنزَّل تحديث البيت»: Android is asked not to let it be swiped away while the file comes. */
    private fun running(): NotificationCompat.Builder = builder(R.string.update_downloading_title)
        .setOngoing(true)
        // At once: Android may otherwise hold a running service's notification back for some seconds.
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    /**
     * A state that waits for the person: one line of [text], whole when the notification is opened out, and then
     * with what the version brings under it ([notes], as the release wrote them), when it says.
     */
    private fun resting(
        title: Int,
        text: String,
        notes: String = "",
        channel: String = this.channel,
    ): NotificationCompat.Builder = builder(title, channel)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(if (notes.isBlank()) text else "$text\n${notes.trim()}"))
        .setAutoCancel(true)

    /** The app's mark and accent (design v10 N1); the system's icon where the app gives none. */
    private fun builder(title: Int, channel: String = this.channel): NotificationCompat.Builder {
        val look = (context.applicationContext as? NotificationLookOwner)?.notificationLook
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.stat_sys_download_done)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(words.getString(title))
            .setOnlyAlertOnce(true)
            .setContentIntent(open())
    }

    private fun action(label: Int, intent: PendingIntent) =
        NotificationCompat.Action(0, words.getString(label), intent)

    /** A tap on the notification itself opens the app. */
    private fun open(): PendingIntent? = launch()?.let { PendingIntent.getActivity(context, OPEN, it, UPDATE) }

    /** «ثبّت» opens the app too, and says what it came for ([AppScreens]). */
    private fun install(): PendingIntent? = launch()?.let {
        it.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(EXTRA_INSTALL, true)
        PendingIntent.getActivity(context, INSTALL, it, UPDATE)
    }

    /** «حدّث» and «أعد المحاولة» start the download where it goes on without the app on screen. */
    private fun download(): PendingIntent {
        val service = Intent(context, UpdateDownloadService::class.java)
        return PendingIntent.getForegroundService(context, DOWNLOAD, service, UPDATE)
    }

    private fun launch(): Intent? = context.packageManager.getLaunchIntentForPackage(context.packageName)

    companion object {
        /** The one notification: each state takes the place of the one before. */
        const val ID = 4100

        /** In the intent that opens the app, when it was «ثبّت» on the notification that opened it. */
        const val EXTRA_INSTALL = "app.albayt.update.install"

        /** In the notification itself, when it says that an update is done. */
        const val EXTRA_DONE = "app.albayt.update.done"

        private const val CHANNEL = "updates"

        /** The small file «تحديثات البيت» is written in, and its one word. */
        private const val KEPT = "update-notices"
        private const val WANTED = "wanted"
        private const val DONE_CHANNEL = "updates-done"

        // Numbers of their own. Android tells two pending intents apart by these, not by what the intents carry:
        // with one number, the plain tap, «ثبّت» and any other notification that opens the app would share extras.
        private const val OPEN = 4100
        private const val INSTALL = 4101
        private const val DOWNLOAD = 4102

        private const val UPDATE = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}

/** How much of the file is here, from 0 to 100: what the notification says and what its bar shows. */
internal val UpdateState.Downloading.percent: Int get() = (fraction * WHOLE).toInt().coerceIn(0, WHOLE)

private const val WHOLE = 100
