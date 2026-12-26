package app.albayt.tooling.voiceclient

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

/**
 * What keeps the sound when the app leaves the screen: a service the person sees as a notification. A listener's
 * is of the kind "media playback"; a person who speaks adds "microphone", which Android gives only to a service
 * started while the app is on screen.
 */
class VoiceService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val asked = Asked.from(intent)
        if (asked == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Voice trial", NotificationManager.IMPORTANCE_LOW),
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(if (asked.speakHz > 0) "The trial is speaking" else "The trial is listening")
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(this, NOTIFICATION, notification, kinds(asked.speakHz != 0))
        Trial.start(this, asked)
        return START_NOT_STICKY
    }

    private fun kinds(speaks: Boolean): Int = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R -> 0
        speaks -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    }

    override fun onDestroy() {
        Trial.stop()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "voice-trial"
        const val NOTIFICATION = 1
    }
}
