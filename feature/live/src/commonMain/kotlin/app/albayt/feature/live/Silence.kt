package app.albayt.feature.live

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Whether nothing has come from his microphone for [LASTS] although it is open and he recites
 * (docs/specs/screens/live.md, "His own microphone"): it is covered, or a headset's is broken, or he has stopped.
 * [noticed] goes with the first sound.
 *
 * It is counted only while the loudness is measured, which is while the page is in front.
 */
internal class Silence(private val launch: (suspend () -> Unit) -> Job, private val changed: () -> Unit) {
    var noticed = false
        private set

    private var reciting = false
    private var sounds: Boolean? = null
    private var lasting: Job? = null

    /** Whether he recites with an open microphone. Told as the page is made, which then reads [noticed]. */
    fun recites(now: Boolean) {
        reciting = now
        follow()
    }

    /** Whether a voice is in what he sends now; null while nobody measures it. */
    fun sounds(now: Boolean?) {
        sounds = now
        val was = noticed
        follow()
        if (noticed != was) changed()
    }

    private fun follow() {
        if (!reciting || sounds != false) {
            lasting?.cancel()
            lasting = null
            noticed = false
        } else if (lasting == null) {
            lasting = launch {
                delay(LASTS)
                noticed = true
                changed()
            }
        }
    }

    companion object {
        /** Longer than any pause between two ayahs, and short enough that little is lost. */
        val LASTS = 20.seconds
    }
}
