package app.albayt.core.platform

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationCompat
import app.albayt.core.common.NotificationLookOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Alarms by Android's alarm clock (ADR 0062). What is to come is kept in a small file of the app's own; the nearest
 * is set with `setAlarmClock`, which the phone shows as its next alarm and rings in deep sleep. Without the leave
 * for exact alarms it is set the way reminders are, and may be some minutes late.
 *
 * When one rings it is a notification of the alarm kind, on a channel whose sound is the phone's own alarm sound
 * played as an alarm, again and again until it is answered; its page is asked for over the screen
 * (`setFullScreenIntent`), which a locked phone shows whole. It has three answers, or two where the person turned
 * «بعد عشر دقائق» off. The sound is the kind's own in the phone's settings, where the person may choose another of
 * the phone's sounds ([chooseSound]); the phone plays it, at the alarm volume, from its first moment. Unanswered for
 * [Alarms.RINGS_FOR_MINUTES] it is quiet, and one silent line is left on the reminders' own kind.
 *
 * Android forgets alarms when the phone restarts, when its clock or time zone is changed, and when the app is
 * updated: [AlarmReceiver] is told of each, and sets the alarm again from the file.
 *
 * **Two processes (ADR 0064).** An alarm rings before the phone's first unlock after a restart too, when nothing
 * else of the app can run. So the receiver and the alarm's page live in a process of their own, which holds the
 * alarm and nothing else; it is the one that rings, and the one that knows what rings. The app's own process sets
 * the alarms and is [afar]: it has no ringing alarm of its own to show, and an answer given there («ليس الآن»,
 * «بعد عشر دقائق») is handed to the alarm's process, so the page that shows the alarm closes. Every change to the
 * file is made under the file's lock, which holds across both.
 */
internal class AndroidAlarms(
    private val context: Context,
    /** Made in the app's own process, which is not the one that rings. */
    private val afar: Boolean = false,
    private val now: () -> Instant = { Clock.System.now() },
) : Alarms {

    private val file = AlarmFile(context)
    private val alarms get() = context.getSystemService(AlarmManager::class.java)
    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    init {
        // A process that was ended while an alarm rang comes back to the same alarm, as its notification still says.
        // One that is older than an alarm rings (a phone restored from a backup) is nobody's any more.
        if (!afar && rings.value == null) {
            rings.value = file.ringing?.takeIf { now() - it.at <= Alarms.RINGS_FOR_MINUTES.minutes }
        }
    }

    override val supported: Boolean = true

    override val ringing: StateFlow<AlarmCall?> get() = if (afar) none else rings

    /** The size of text the alarm's page is drawn at, as the app last said it. */
    val textScale: Float get() = file.textScale

    override fun pageTextScale(scale: Float) {
        if (file.textScale != scale) file.textScale = scale
    }

    override fun exact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms?.canScheduleExactAlarms() == true

    override fun replace(words: AlarmWords, calls: List<AlarmCall>) = file.locked {
        val moment = now()
        file.words = words
        // The kind is made as soon as its words are known, so the phone's settings list it, with its sound to
        // choose, before its first ring.
        notifications?.createNotificationChannel(channel(words))
        file.keep(calls.filter { it.at > moment })
        arm()
    }

    override fun chooseSound() {
        file.words?.let { notifications?.createNotificationChannel(channel(it)) }
        val page = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // A phone with no such page keeps its default alarm sound.
        runCatching { context.startActivity(page) }
    }

    /** Every alarm still to come, nearest first: what the phone's alarm is set by. */
    fun pending(): List<AlarmCall> = file.items()

    /**
     * The alarm went off, or the phone forgot it: rings what is due and sets the alarm for what comes next. Of
     * several that are due together only the last rings; one that is long past (the phone was off) does not.
     */
    fun ring() = file.locked {
        val moment = now()
        val (due, later) = file.items().partition { it.at <= moment }
        file.keep(later)
        due.maxByOrNull { it.at }?.takeIf { moment - it.at <= STALE }?.let(::sound)
        // An alarm left ringing when the phone went off is not ringing any more.
        if (rings.value == null) quietIfLeft(moment)
        arm()
    }

    override fun later() {
        if (afar) return handOver(LATER)
        file.locked {
            val call = silence() ?: return@locked
            val again =
                call.copy(id = call.id.substringBefore(AGAIN) + AGAIN, at = now() + Alarms.SNOOZE_MINUTES.minutes)
            file.keep(file.items().filterNot { it.id == again.id } + again)
            arm()
        }
    }

    override fun stop() {
        if (afar) return handOver(STOP)
        file.locked { silence() }
    }

    /**
     * An answer given in the app's own process is the alarm's process's to carry out: it holds what rings, and its
     * page closes when nothing does. The sound stops here at once, since the notification is the whole app's.
     */
    private fun handOver(answer: String) {
        notifications?.cancel(RINGING_ID)
        context.sendBroadcast(intent(answer))
    }

    /** The five minutes are over: the alarm is quiet, and leaves one silent line that opens the app. */
    fun quiet() = file.locked {
        val call = silence() ?: return@locked
        val words = file.words ?: return@locked
        val manager = notifications?.takeIf { it.areNotificationsEnabled() } ?: return@locked
        // The kind is made as the reminders make it, since whoever makes it first decides how it sounds; this line
        // itself is silent on it: the alarm has just rung for five minutes.
        val importance = AndroidReminders.importance(words.quiet.heard)
        val channel = NotificationChannel(words.quiet.id, words.quiet.name, importance)
        channel.description = words.quiet.about
        manager.createNotificationChannel(channel)
        val line = builder(words.quiet.id, call)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(open(words.quiet.id, LEFT_REQUEST))
            .build()
        manager.notify(LEFT_ID, line)
    }

    /** Stops the sound and takes the ringing notification away. Returns the alarm that rang, if one did. */
    private fun silence(): AlarmCall? {
        val call = rings.value ?: file.ringing
        notifications?.cancel(RINGING_ID)
        alarms?.cancel(broadcast(QUIET))
        file.ringing = null
        rings.value = null
        return call
    }

    /** A phone that went off while an alarm rang comes back with nothing ringing and nothing to be quiet about. */
    private fun quietIfLeft(moment: Instant) {
        val left = file.ringing ?: return
        if (moment - left.at > STALE) file.ringing = null
    }

    private fun sound(call: AlarmCall) {
        val words = file.words ?: return
        val manager = notifications ?: return
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(channel(words))
        val page = Intent(SHOW).setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val show = PendingIntent.getActivity(context, SHOW_REQUEST, page, UPDATE)
        val notification = builder(CHANNEL, call)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(show, true)
            .setContentIntent(show)
            .addAction(0, words.read, open(Alarms.READ_NOW, READ_REQUEST))
            .apply {
                if (!call.canWait) return@apply
                addAction(0, words.later, PendingIntent.getBroadcast(context, LATER_REQUEST, intent(LATER), UPDATE))
            }
            .addAction(0, words.notNow, PendingIntent.getBroadcast(context, STOP_REQUEST, intent(STOP), UPDATE))
            .build()
        // The sound goes on until the alarm is answered, as a clock's does.
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        file.ringing = call
        rings.value = call
        manager.notify(RINGING_ID, notification)
        val until = (now() + Alarms.RINGS_FOR_MINUTES.minutes).toEpochMilliseconds()
        // At its minute where the phone lets the app: the looser kind may come minutes late, and the alarm would go on
        // ringing all that time (on the emulator, 30 December 2026, it was given a window of nearly four minutes).
        if (exact()) {
            alarms?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, broadcast(QUIET))
        } else {
            alarms?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, broadcast(QUIET))
        }
    }

    private fun builder(channel: String, call: AlarmCall): NotificationCompat.Builder {
        val look = (context.applicationContext as? NotificationLookOwner)?.notificationLook
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.ic_lock_idle_alarm)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(call.title)
            .setContentText(call.text)
            .setWhen(call.at.toEpochMilliseconds())
            .setStyle(NotificationCompat.BigTextStyle().bigText(call.text))
    }

    /** The alarm's own kind: heard as an alarm, on the phone's alarm sound, through a phone that is set to silent. */
    private fun channel(words: AlarmWords): NotificationChannel {
        val made = NotificationChannel(CHANNEL, words.name, NotificationManager.IMPORTANCE_HIGH)
        made.description = words.about
        val asAlarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        made.setSound(Settings.System.DEFAULT_ALARM_ALERT_URI, asAlarm)
        made.enableVibration(true)
        made.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        made.setBypassDnd(true)
        return made
    }

    /** A press that opens the app, and says what it came from ([ReminderOpened]). */
    private fun open(from: String, request: Int): PendingIntent? {
        val launch = context.appOpening() ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(AndroidReminders.EXTRA_CHANNEL, from)
        return PendingIntent.getActivity(context, request, launch, UPDATE)
    }

    private fun intent(action: String) = Intent(context, AlarmReceiver::class.java).setAction(action)

    private fun broadcast(action: String): PendingIntent {
        val request = if (action == QUIET) QUIET_REQUEST else RING_REQUEST
        return PendingIntent.getBroadcast(context, request, intent(action), UPDATE)
    }

    private fun arm() {
        val ring = broadcast(RING)
        val next = pending().firstOrNull()
        val manager = alarms ?: return
        when {
            next == null -> manager.cancel(ring)
            exact() -> {
                val show = open(next.id, NEXT_REQUEST)
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(next.at.toEpochMilliseconds(), show), ring)
            }
            else -> manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at.toEpochMilliseconds(), ring)
        }
    }

    internal companion object {
        /** The alarm's page is whatever activity of the app answers this. */
        const val SHOW = "app.albayt.alarm.SHOW"
        const val RING = "app.albayt.alarm.RING"
        const val LATER = "app.albayt.alarm.LATER"
        const val STOP = "app.albayt.alarm.STOP"
        const val QUIET = "app.albayt.alarm.QUIET"
        const val CHANNEL = "alarm"
        const val RINGING_ID = 0x0A1A
        const val LEFT_ID = 0x0A1B

        /** One for the process: the page and the receiver are made apart, and see the same alarm. */
        private val rings = MutableStateFlow<AlarmCall?>(null)

        /** What the app's own process has of a ringing alarm: it is the other process that rings. */
        private val none = MutableStateFlow<AlarmCall?>(null)

        private const val UPDATE = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        private const val AGAIN = "+"
        private const val RING_REQUEST = 10
        private const val QUIET_REQUEST = 11
        private const val SHOW_REQUEST = 12
        private const val READ_REQUEST = 13
        private const val LATER_REQUEST = 14
        private const val STOP_REQUEST = 15
        private const val NEXT_REQUEST = 16
        private const val LEFT_REQUEST = 17

        /** Later than this after its minute, an alarm does not ring: the phone was off, and the time has gone. */
        val STALE = 15.minutes
    }
}

/**
 * Hears the alarm and its answers, and hears Android say that it has forgotten it: after a restart, a change of the
 * clock or the time zone, an update of the app, or a change of the leave for exact alarms.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val alarms = AndroidAlarms(context.applicationContext)
        when (intent?.action) {
            AndroidAlarms.LATER -> alarms.later()
            AndroidAlarms.STOP -> alarms.stop()
            AndroidAlarms.QUIET -> alarms.quiet()
            else -> alarms.ring()
        }
    }
}

/**
 * The app's own opening, said to come from an alarm's «اقرأ الآن» ([Alarms.READ_NOW]): what the alarm's page starts
 * once the phone is unlocked. Null where the app has no page to open.
 */
fun Context.readNowIntent(): Intent? = appOpening()
    ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    ?.putExtra(AndroidReminders.EXTRA_CHANNEL, Alarms.READ_NOW)

/**
 * The app's own opening. Before the phone's first unlock after a restart Android does not name it when asked in the
 * usual way, since the app's pages cannot run yet; it is then asked for among what runs after the unlock too. A
 * press made for it on a locked phone waits for the unlock, as every such press does.
 */
/** The name of the process that holds the alarm and nothing else of the app, after the app's own id. */
internal const val ALARM_PROCESS = ":alarm"

/**
 * Whether this is the alarm's own process (ADR 0064), where nothing else of the app is started. The manifests name
 * it for the alarm's receiver and for its window.
 */
fun Context.inAlarmProcess(): Boolean = processName().endsWith(ALARM_PROCESS)

private fun Context.processName(): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) return Application.getProcessName()
    // Android 8 says it only through the list of the app's own running processes.
    val mine = Process.myPid()
    val running = getSystemService(ActivityManager::class.java)?.runningAppProcesses.orEmpty()
    return running.firstOrNull { it.pid == mine }?.processName.orEmpty()
}

internal fun Context.appOpening(): Intent? {
    packageManager.getLaunchIntentForPackage(packageName)?.let { return it }
    val ask = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
    val either = PackageManager.MATCH_DIRECT_BOOT_AWARE or PackageManager.MATCH_DIRECT_BOOT_UNAWARE
    val page = packageManager.queryIntentActivities(ask, either).firstOrNull()?.activityInfo ?: return null
    return ask.setClassName(page.packageName, page.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/**
 * What the window of an alarm that rings needs, made without the rest of the app (ADR 0064): the window may be
 * shown before the phone's first unlock, in the alarm's own process, where nothing else of the app is started.
 */
class RingingAlarm(context: Context) {
    private val own = AndroidAlarms(context.applicationContext ?: context)

    /** The alarm that rings, and its answers. */
    val alarms: Alarms get() = own

    /** The person's size of text, as the app last said it. */
    val textScale: Float get() = own.textScale

    /** Whether the phone is set to show no motion. */
    val reduceMotion: Boolean = AndroidMotionSettings(context.applicationContext ?: context).reduceMotion
}
