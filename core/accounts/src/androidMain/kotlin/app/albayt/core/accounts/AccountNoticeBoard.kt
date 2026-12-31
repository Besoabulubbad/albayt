package app.albayt.core.accounts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.albayt.core.common.NotificationLookOwner
import app.albayt.core.live.Role
import app.albayt.core.localization.inAppLanguage

/**
 * The account's notifications on Android (ADR 0054; docs/specs/screens/account.md, "What a phone is told"), on a
 * channel of their own, «أخبار حسابك», which the person can turn off in the phone's settings. A live the person
 * asked to be reminded of is told on it too (docs/specs/screens/dhikr.md, "«ذكّرني»"). One notification for
 * each page a notice is about: a newer one takes the place of the one before, and a tap opens that page.
 *
 * The words are the app's own, from its resources: the service sends the kind of what happened and nothing else.
 * None names another person or holds a word anyone wrote, but the announcement line: an owner wrote it for everyone,
 * and it comes on a second channel, «إعلانات البيت», which is turned off apart from the first.
 */
internal class AccountNoticeBoard(private val context: Context) : NoticeBoard {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val words get() = context.inAppLanguage()

    /**
     * The channel, made the first time it is asked about: for a person who is signed in, so that the phone's
     * settings list it from then on, before anything arrived. It makes the phone's ordinary sound once: what it
     * tells of is rare, and is the person's own.
     */
    private val channel: String by lazy { made(CHANNEL, R.string.account_channel, R.string.account_channel_about) }

    /** The announcements' channel, made with the first of them. */
    private val lines: String by lazy { made(LINES, R.string.line_channel, R.string.line_channel_about) }

    private fun made(id: String, name: Int, about: Int): String {
        val made = NotificationChannel(id, words.getString(name), NotificationManager.IMPORTANCE_DEFAULT)
        made.description = words.getString(about)
        manager.createNotificationChannel(made)
        return id
    }

    private fun channelOf(place: NoticePlace) = if (place == NoticePlace.Line) lines else channel

    override fun allowed(): Boolean = allowed(channel)

    private fun allowed(on: String): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(on)?.importance != NotificationManager.IMPORTANCE_NONE

    override fun show(notice: Notice) {
        if (allowed(channelOf(notice.place))) manager.notify(idOf(notice.place), of(notice))
    }

    override fun clear(place: NoticePlace) = manager.cancel(idOf(place))

    /** The notification for [notice]. */
    fun of(notice: Notice): Notification {
        val (title, text) = wordsOf(notice)
        val look = (context.applicationContext as? NotificationLookOwner)?.notificationLook
        return NotificationCompat.Builder(context, channelOf(notice.place))
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.stat_notify_chat)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(open(notice.place))
            .build()
    }

    private fun wordsOf(notice: Notice): Pair<String, String> = when (notice) {
        is Notice.RoleGiven -> words.getString(R.string.account_role_title, words.getString(nameOf(notice.role))) to
            words.getString(R.string.account_role_text)
        Notice.Accepted -> words(R.string.account_accepted_title, R.string.account_accepted_text)
        Notice.Declined -> words(R.string.account_declined_title, R.string.account_declined_text)
        Notice.Message -> words(R.string.account_message_title, R.string.account_message_text)
        Notice.NewRequest -> words(R.string.account_new_request_title, R.string.account_new_request_text)
        Notice.MessageToAnswer -> words(R.string.account_their_message_title, R.string.account_their_message_text)
        is Notice.Line -> words.getString(R.string.line_title) to notice.text
        is Notice.LiveSoon -> ofALive(notice.title, notice.reciter, R.string.live_soon_title, R.string.live_soon_text)
        is Notice.LiveBegan -> ofALive(
            notice.title,
            notice.reciter,
            R.string.live_began_title,
            R.string.live_began_text,
        )
    }

    /**
     * A live's notice: what was announced as its title, or the plain words when that is not known; under it who
     * recites, as «القارئ: » and the name they chose, then what is so. A reciter with no name is not named.
     */
    private fun ofALive(title: String?, reciter: String?, plain: Int, text: Int): Pair<String, String> {
        val said = words.getString(text)
        val named = reciter?.takeIf { it.isNotBlank() }?.let { words.getString(R.string.live_reciter, it) }
        return (title?.takeIf { it.isNotBlank() } ?: words.getString(plain)) to
            (named?.let { words.getString(R.string.live_parts, it, said) } ?: said)
    }

    private fun words(title: Int, text: Int) = words.getString(title) to words.getString(text)

    /** The role as «دور القارئ»: what the person was given, never what they became, which would follow their gender. */
    private fun nameOf(role: Role): Int = when (role) {
        Role.Reciter -> R.string.account_role_reciter
        Role.Moderator -> R.string.account_role_moderator
        Role.SeniorModerator -> R.string.account_role_senior
        // Nobody is told of the other three: an owner is made by the service's list, and the rest are no role.
        Role.Owner, Role.TopOwner, Role.Member, Role.Visitor -> R.string.account_role_owner
    }

    /** A tap opens the app and says which page the notice was about ([accountPageOf]). */
    private fun open(place: NoticePlace): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(EXTRA_PAGE, place.name)
            PendingIntent.getActivity(context, idOf(place), launch, FLAGS)
        }

    companion object {
        const val CHANNEL = "account"

        /** «إعلانات البيت». */
        const val LINES = "announcements"

        /** In the intent that opens the app from a tap: the page the notice was about, by its place's name. */
        const val EXTRA_PAGE = "app.albayt.account.page"

        // One number for each place, for the notification and for its tap: Android tells two pending intents
        // apart by these, not by what the intents carry.
        private const val FIRST_ID = 4200

        fun idOf(place: NoticePlace): Int = FIRST_ID + place.ordinal

        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
