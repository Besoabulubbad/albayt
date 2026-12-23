package app.albayt.core.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import app.albayt.core.common.NotificationLookOwner
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.platform.UpdateState

/**
 * Tells the person of an update that the background check found (ADR 0041): one quiet notification per version, on
 * its own channel so it can be turned off. A tap opens the app, where the main page's line carries the update.
 */
internal class UpdateNotifications(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val format = AppFormatter(AppLanguage.Arabic)

    fun found(found: UpdateState.Found) {
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.update_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
        val look = (context.applicationContext as? NotificationLookOwner)?.notificationLook
        val title = if (found.required) R.string.update_required_title else R.string.update_available_title
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.stat_sys_download_done)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(context.getString(title))
            .setContentText(context.getString(R.string.update_version, format.version(found.release.version.name)))
            .setAutoCancel(true)
            .setContentIntent(open())
            .build()
        manager.notify(ID, notification)
    }

    /** The notice is gone once the app has the person's eyes: the main page's line takes over. */
    fun clear() = manager.cancel(ID)

    private fun open(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, 0, launch, flags)
    }

    private companion object {
        const val CHANNEL = "update"
        const val ID = 4100
    }
}
