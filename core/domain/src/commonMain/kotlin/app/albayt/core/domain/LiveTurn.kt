package app.albayt.core.domain

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.OneSound
import app.albayt.core.model.Sound

/**
 * A live as the app's third sound beside the recitation and the radio (ADR 0038, "One sound": "the radio, the
 * recitation and a live never play together"). Those two are players over the app's one engine; a live's sound comes
 * from the voice server and not from that engine, so whatever plays it only takes its turn here.
 *
 * Asked on the main thread, where the two players live.
 */
class LiveTurn(private val sounds: OneSound, private val engine: AudioEngine) {

    /**
     * The sound of a live is asked for. A recitation or a radio that has the one place is stopped, not paused, and
     * the engine is emptied of it, so that this returns to silence. From then on, when a recitation or the radio is
     * asked for, [givesWay] is called: the live's sound is over, and the place is the other's.
     */
    suspend fun take(givesWay: () -> Unit) {
        sounds.seat(Sound.Live, givesWay)
        if (sounds.take(Sound.Live)) engine.stop()
    }

    /** The live's sound was left: no sound has the place. Nothing it stopped comes back by itself. */
    fun leave() = sounds.leave(Sound.Live)
}
