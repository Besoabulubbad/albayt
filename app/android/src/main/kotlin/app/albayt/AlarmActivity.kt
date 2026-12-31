package app.albayt

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import app.albayt.app.shared.showRingingAlarm
import app.albayt.core.platform.readNowIntent

/**
 * The window of an alarm that rings (ADR 0062). The ringing notification asks for it over the screen, so a phone
 * that sleeps or is locked lights and shows the alarm's page whole, as the clock's alarm does; on a phone in use
 * the notification itself has the same three answers.
 *
 * - It shows over the lock screen and turns the screen on, and holds nothing of the app but that page. It lives in
 *   the alarm's own process, and may be shown before the phone's first unlock after a restart (ADR 0064): nothing
 *   here may ask for the rest of the app, whose files cannot be read then.
 * - «اقرأ الآن» asks the phone to be unlocked, as anything behind a lock does, and then opens the app at the
 *   reading. An unlock that was refused leaves the phone locked and the alarm quiet.
 * - It closes by itself when nothing rings any more, except while the phone is being unlocked for «اقرأ الآن»: the
 *   alarm is quiet by then, and a window that closed under the lock's question would take the question's answer
 *   with it, so the app would never open (found on the emulator, 30 December 2026).
 */
class AlarmActivity : ComponentActivity() {
    /** «اقرأ الآن» was pressed and the phone's unlock is awaited. */
    private var unlocking = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        inAppLanguage(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            // Android 8.0 knows these two only as the window's own flags.
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        showRingingAlarm(onRead = ::read, onClose = { if (!unlocking) finish() })
    }

    private fun read() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard?.isKeyguardLocked != true) return open()
        unlocking = true
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = open()
                override fun onDismissCancelled() = finish()
                override fun onDismissError() = finish()
            },
        )
    }

    private fun open() {
        readNowIntent()?.let(::startActivity)
        finish()
    }
}
