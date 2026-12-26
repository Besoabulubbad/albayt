package app.albayt.tooling.voiceclient

import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** What one run of the trial app was asked to do. The pass travels in the intent and is never written anywhere. */
data class Asked(
    val url: String,
    val pass: String,
    /** The pitch to send when this phone speaks; 0 when it only listens; below 0 for the microphone with no pitch. */
    val speakHz: Int,
    /** Whether the sound is held by a service the person sees, or by nothing but the screen. */
    val inService: Boolean,
) {
    override fun toString(): String = "Asked(speakHz=$speakHz, inService=$inService)"

    fun into(intent: Intent): Intent = intent
        .putExtra(URL, url)
        .putExtra(PASS, pass)
        .putExtra(SPEAK, speakHz)
        .putExtra(SERVICE, inService)

    companion object {
        private const val URL = "url"
        private const val PASS = "pass"
        private const val SPEAK = "speak"
        private const val SERVICE = "service"

        fun from(intent: Intent?): Asked? {
            val url = intent?.getStringExtra(URL)
            val pass = intent?.getStringExtra(PASS)
            return if (url == null || pass == null) {
                null
            } else {
                Asked(url, pass, intent.getIntExtra(SPEAK, 0), intent.getBooleanExtra(SERVICE, true))
            }
        }
    }
}

/**
 * The one run the process holds. It writes a line a second to the log, with what is heard at that moment, so that
 * someone outside the phone can read whether sound went on when the app left the screen.
 */
object Trial {
    private const val TAG = "VoiceTrial"
    private const val EVERY_MS = 1000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var running: Job? = null
    private var client: VoiceClient? = null

    fun start(context: Context, asked: Asked) {
        stop()
        // Below zero is a person's own voice: -1 as the microphone gives it, -2 with echo and rumble out,
        // -3 cleaned whole.
        val voice = VoiceClient(
            context,
            speaker = asked.speakHz != 0,
            recitation = asked.speakHz < 0,
            cleaning = if (asked.speakHz < 0) -asked.speakHz - 1 else 0,
        )
        client = voice
        running = scope.launch {
            runCatching {
                val joined = voice.join(asked.url, asked.pass)
                Log.i(TAG, "joined in $joined ms")
                if (asked.speakHz != 0) {
                    val opened = if (voice.hasLeave()) voice.openMicrophone(asked.speakHz) ?: "open" else "no leave"
                    Log.i(TAG, "microphone: $opened")
                }
                var second = 0
                while (isActive) {
                    delay(EVERY_MS)
                    second += 1
                    val now = PITCHES.filter { voice.hearsNow(it, EVERY_MS) }
                    Log.i(TAG, "second $second hears $now state ${voice.room.state}")
                }
            }.onFailure { Log.w(TAG, "the run ended: ${it.javaClass.simpleName}: ${it.message}") }
        }
    }

    fun stop() {
        running?.cancel()
        running = null
        client?.leave()
        client = null
    }
}
