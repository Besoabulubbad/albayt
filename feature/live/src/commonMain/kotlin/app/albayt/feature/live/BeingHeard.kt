package app.albayt.feature.live

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Whether the reciter is heard, followed over time (docs/specs/screens/live.md, "Never unheard without knowing it"):
 * what one moment of it cannot say.
 *
 * - **[unheard]:** he recites and nobody hears him, and either it waits for him or it has lasted [LASTS]. What mends
 *   by itself in less is said in the foot's quiet line and does not take his page.
 * - **[heardNow]:** he has just begun to be heard, each time he had not been while reciting: when the live begins,
 *   when he goes on after a break, when his connection is back. It stands for [SAID_FOR].
 *
 * Each beginning of the two is felt once ([ReciteEffect.Unheard], [ReciteEffect.HeardNow]). A microphone he closed
 * himself is neither: it is as he wants it.
 */
internal class BeingHeard(
    private val launch: (suspend () -> Unit) -> Job,
    private val changed: () -> Unit,
    private val felt: (ReciteEffect) -> Unit,
) {
    var unheard = false
        private set
    var heardNow = false
        private set

    private var lasted = false
    private var hadNotBeenHeard = false
    private var lasting: Job? = null
    private var saying: Job? = null

    /** How he is heard now, while he recites or not. */
    fun now(heard: Heard, reciting: Boolean) {
        val nobody = reciting && heard != Heard.Yes && heard != Heard.ClosedByHim
        if (nobody) {
            hadNotBeenHeard = true
            quiet()
            if (lasting == null) {
                lasting = launch {
                    delay(LASTS)
                    lasted = true
                    changed()
                }
            }
        } else {
            lasting?.cancel()
            lasting = null
            lasted = false
        }
        val was = unheard
        unheard = nobody && (heard.needsHim || lasted)
        if (unheard && !was) felt(ReciteEffect.Unheard)
        if (reciting && heard == Heard.Yes && hadNotBeenHeard) begins()
        if (!reciting) quiet()
    }

    private fun begins() {
        hadNotBeenHeard = false
        heardNow = true
        felt(ReciteEffect.HeardNow)
        saying = launch {
            delay(SAID_FOR)
            heardNow = false
            changed()
        }
    }

    private fun quiet() {
        saying?.cancel()
        heardNow = false
    }

    companion object {
        /** A joining takes about three seconds, and a dropped connection often less: longer than that is said aloud. */
        val LASTS = 5.seconds
        val SAID_FOR = 4.seconds
    }
}

/**
 * The part of a voice's loudness that is above a quiet room's own: a microphone hears the room too, and a silent one
 * is drawn empty.
 */
internal fun aboveTheRoom(level: Float): Float = ((level - ROOM) / (1f - ROOM)).coerceIn(0f, 1f)

/** A quiet room through a phone's microphone: 44 decibels under the loudest there is, on the scale of the levels. */
internal const val ROOM = 0.15f
