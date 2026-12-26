package app.albayt.core.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.albayt.core.common.NotificationLookOwner

/**
 * What keeps the sound of a room when the app leaves the screen (ADR 0058): a service the person sees as a
 * notification. It holds nothing and plays nothing itself; while it stands, Android lets the app's process go on
 * playing, and, when it names the microphone, go on sending it.
 *
 * It is started and stopped by [AndroidVoiceHold] and by nothing else. A start that names nothing is not ours,
 * and ends at once.
 */
class VoiceService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || !intent.hasExtra(SPEAKS)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val speaks = intent.getBooleanExtra(SPEAKS, false)
        // A phone that does not let the microphone be named (it gives that only to an app on screen) still holds
        // the sound as a listener's; that the microphone is not held is then the phone's own word, and it cuts it.
        val held = stands(speaks) || (speaks && stands(speaks = false))
        if (!held) stopSelf()
        return START_NOT_STICKY
    }

    /** Stands in the foreground as a listener's or a speaker's hold; false when the phone refuses that. */
    private fun stands(speaks: Boolean): Boolean = try {
        ServiceCompat.startForeground(this, NOTIFICATION, notification(speaks), kinds(speaks))
        true
    } catch (expected: SecurityException) {
        false
    } catch (expected: IllegalStateException) {
        false
    }

    private fun notification(speaks: Boolean): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        // Quiet: it says that something is playing, and asks for nothing.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.voice_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val look = (applicationContext as? NotificationLookOwner)?.notificationLook
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(look?.smallIcon ?: android.R.drawable.stat_sys_headset)
            .apply { look?.let { color = it.accent } }
            .setContentTitle(getString(if (speaks) R.string.voice_speaking else R.string.voice_listening))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    internal companion object {
        private const val CHANNEL = "playback"
        private const val NOTIFICATION = 5801
        private const val SPEAKS = "app.albayt.voice.speaks"

        /** The start that holds the sound as a listener's or, with [speaks], as a speaker's. */
        fun asking(context: Context, speaks: Boolean): Intent =
            Intent(context, VoiceService::class.java).putExtra(SPEAKS, speaks)

        /**
         * The kinds of foreground service asked of the phone: "media playback" for a person who listens, and
         * "microphone" with it for a person who speaks. Android names kinds since 10 and the microphone's since
         * 11; before that a service in the foreground is asked for nothing more.
         */
        fun kinds(speaks: Boolean, sdk: Int = Build.VERSION.SDK_INT): Int = when {
            sdk < Build.VERSION_CODES.Q -> 0
            speaks && sdk >= Build.VERSION_CODES.R ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        }
    }
}

/** The hold on Android: [VoiceService], started for a listener or a speaker, and stopped. */
internal class AndroidVoiceHold(context: Context) : VoiceHold {
    private val context = context.applicationContext

    override fun hold(speaks: Boolean): Boolean = try {
        ContextCompat.startForegroundService(context, VoiceService.asking(context, speaks))
        true
    } catch (expected: IllegalStateException) {
        // Android 12 and later: an app that is off the screen may not start one.
        false
    } catch (expected: SecurityException) {
        false
    }

    override fun release() {
        context.stopService(Intent(context, VoiceService::class.java))
    }
}
