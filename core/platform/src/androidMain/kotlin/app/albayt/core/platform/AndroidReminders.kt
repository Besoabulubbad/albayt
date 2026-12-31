package app.albayt.core.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.albayt.core.common.NotificationLookOwner
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Reminders by Android's alarm clock. What is to come is kept in a small file of the app's own; one alarm is set
 * for the nearest moment, and when it rings the reminders that are due are shown and the next alarm is set. The
 * alarm is the kind Android may move by some minutes to save the battery, which asks for no special leave.
 *
 * Android forgets alarms when the phone restarts, when its clock or time zone is changed, and when the app is
 * updated: [ReminderReceiver] is told of each, and sets the alarm again from the file.
 */
internal class AndroidReminders(
    private val context: Context,
    private val now: () -> Instant = { Clock.System.now() },
) : Reminders {

    private val kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val alarms get() = context.getSystemService(AlarmManager::class.java)
    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    override val supported: Boolean = true

    @Synchronized
    override fun replace(channel: ReminderChannel, reminders: List<Reminder>) {
        val moment = now()
        val items = JSONArray()
        reminders.filter { it.at > moment }.sortedBy { it.at }.forEach { reminder ->
            items.put(
                JSONObject()
                    .put(ID, reminder.id)
                    .put(AT, reminder.at.toEpochMilliseconds())
                    .put(TITLE, reminder.title)
                    .put(TEXT, reminder.text)
                    .apply { reminder.until?.let { put(UNTIL, it.toEpochMilliseconds()) } },
            )
        }
        val whole = JSONObject().put(NAME, channel.name).put(ABOUT, channel.about).put(HEARD, channel.heard)
            .put(ACTION, channel.action.orEmpty()).put(ONE, channel.oneAtATime)
            .put(ITEMS, items)
        kept.edit().putString(channel.id, whole.toString()).apply()
        arm()
    }

    override fun dismiss(channel: String) {
        notifications?.cancel(channel.hashCode())
    }

    /**
     * The alarm rang, or the phone forgot it: shows what is due and sets the alarm for what comes next. A reminder
     * that is long past (the phone was off) is dropped unsaid, since "tonight" would no longer be true.
     */
    @Synchronized
    fun ring() {
        val moment = now()
        kept.all.keys.toList().forEach { channel ->
            val whole = read(channel) ?: return@forEach
            val later = JSONArray()
            whole.items().forEach { item ->
                val at = Instant.fromEpochMilliseconds(item.getLong(AT))
                when {
                    at > moment -> later.put(item)
                    moment - at <= STALE -> show(channel, whole, item, moment)
                }
            }
            kept.edit().putString(channel, whole.put(ITEMS, later).toString()).apply()
        }
        arm()
    }

    /** Every reminder still to come, nearest first: what the alarm is set by. */
    @Synchronized
    fun pending(): List<Reminder> = kept.all.keys.flatMap { channel ->
        read(channel)?.items().orEmpty().map { item ->
            Reminder(
                item.getString(ID),
                Instant.fromEpochMilliseconds(item.getLong(AT)),
                item.getString(TITLE),
                item.getString(TEXT),
                item.until(),
            )
        }
    }.sortedBy { it.at }

    /**
     * What is kept of [channel]. The alarm that reads it rings with the app closed, so what does not read never ends
     * the process: it is taken away, and the app sets the reminders anew when it is next opened.
     */
    private fun read(channel: String): JSONObject? {
        val text = kept.all[channel] as? String
        val whole = try {
            text?.let(::JSONObject)?.takeIf { it.has(NAME) && it.has(ABOUT) && it.optJSONArray(ITEMS) != null }
        } catch (_: JSONException) {
            null
        }
        if (whole == null) kept.edit().remove(channel).apply()
        return whole
    }

    /** The reminders kept in one kind's own text, without any that lacks what a reminder needs. */
    private fun JSONObject.items(): List<JSONObject> {
        val items = getJSONArray(ITEMS)
        return (0 until items.length()).mapNotNull(items::optJSONObject)
            .filter { it.optLong(AT) > 0 && it.has(ID) && it.has(TITLE) && it.has(TEXT) }
    }

    private fun arm() {
        val ring = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(RING),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = pending().firstOrNull()
        if (next == null) {
            alarms?.cancel(ring)
        } else {
            alarms?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at.toEpochMilliseconds(), ring)
        }
    }

    /**
     * On the channel's own name, so that the person can turn that kind off in the phone's settings. Quietly, unless
     * the kind is one that is heard ([ReminderChannel.heard]): then with the phone's own notification sound.
     */
    private fun JSONObject.until(): Instant? =
        optLong(UNTIL, 0).takeIf { it > 0 }?.let(Instant::fromEpochMilliseconds)

    private fun show(channel: String, whole: JSONObject, item: JSONObject, moment: Instant) {
        val manager = notifications ?: return
        if (!manager.areNotificationsEnabled()) return
        // What is true only until a later moment is not said after it, and leaves by itself at it.
        val left = item.until()?.let { it - moment }
        if (left != null && !left.isPositive()) return
        val made = NotificationChannel(channel, whole.getString(NAME), importance(whole.optBoolean(HEARD)))
        made.description = whole.getString(ABOUT)
        manager.createNotificationChannel(made)
        val look = (context.applicationContext as? NotificationLookOwner)?.notificationLook
        val text = item.getString(TEXT)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.ic_popup_reminder)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(item.getString(TITLE))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(open(channel))
            .apply { whole.optString(ACTION).takeIf { it.isNotEmpty() }?.let { addAction(0, it, open(channel)) } }
            .apply { left?.let { setTimeoutAfter(it.inWholeMilliseconds) } }
            .build()
        // A kind that shows one at a time has one place on the phone, which the next reminder takes.
        val place = if (whole.optBoolean(ONE)) channel.hashCode() else item.getString(ID).hashCode()
        manager.notify(place, notification)
    }

    /** A press opens the app, and says which kind of reminder it came from ([ReminderOpened]). */
    private fun open(channel: String): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(EXTRA_CHANNEL, channel)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, channel.hashCode(), launch, flags)
    }

    internal companion object {
        const val EXTRA_CHANNEL = "app.albayt.reminder.channel"
        const val RING = "app.albayt.reminder.RING"
        private const val FILE = "reminders"
        private const val NAME = "name"
        private const val ABOUT = "about"
        private const val HEARD = "heard"
        private const val ACTION = "action"
        private const val ONE = "one"

        /** A kind that is heard sounds as the phone's notifications do; any other is a silent line. */
        fun importance(heard: Boolean): Int =
            if (heard) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_LOW
        private const val ITEMS = "items"
        private const val ID = "id"
        private const val AT = "at"
        private const val TITLE = "title"
        private const val TEXT = "text"
        private const val UNTIL = "until"

        /** Later than this after its moment, a reminder is no longer said. */
        val STALE = 2.hours
    }
}

/**
 * Hears the alarm, and hears Android say that it has forgotten it: after a restart, a change of the clock or the
 * time zone, or an update of the app.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        AndroidReminders(context.applicationContext).ring()
    }
}
