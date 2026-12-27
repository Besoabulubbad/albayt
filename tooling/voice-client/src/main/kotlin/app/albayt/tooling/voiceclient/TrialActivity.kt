package app.albayt.tooling.voiceclient

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.core.content.ContextCompat

/**
 * The trial app's one screen. It is driven from outside:
 *
 *   adb shell am start -n app.albayt.tooling.voiceclient/.TrialActivity \
 *       --es url ws://10.0.2.2:7880 --es pass <a pass> --ei speak 0 --ez service true
 *
 * It asks for the microphone, for leave to notify and for the local network, then starts the run: inside the service,
 * or with nothing to hold it but this screen, so that the two can be compared when the app leaves the screen.
 */
class TrialActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = getString(android.R.string.unknownName) })
        begin(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        begin(intent)
    }

    private fun begin(intent: Intent?) {
        val asked = Asked.from(intent)
        val missing = needed(asked).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        when {
            asked == null -> stopService(Intent(this, VoiceService::class.java)).also { Trial.stop() }
            missing.isNotEmpty() -> {
                setIntent(intent)
                requestPermissions(missing.toTypedArray(), 0)
            }
            asked.inService -> ContextCompat.startForegroundService(
                this,
                asked.into(Intent(this, VoiceService::class.java)),
            )
            else -> Trial.start(this, asked)
        }
    }

    private fun needed(asked: Asked?): List<String> = buildList {
        if (asked != null && asked.speakHz > 0) add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        // A server on the same Wi-Fi: Android 17 and later ask the person before an app reaches the local network.
        if (asked != null && Build.VERSION.SDK_INT >= LOCAL_NETWORK_SINCE) add(LOCAL_NETWORK)
    }

    private companion object {
        const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
        const val LOCAL_NETWORK_SINCE = 37
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) begin(intent)
    }
}
