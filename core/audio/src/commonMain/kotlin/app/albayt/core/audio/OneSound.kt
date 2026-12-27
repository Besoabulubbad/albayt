package app.albayt.core.audio

import app.albayt.core.model.Sound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one place that knows which sound is playing (ADR 0038, "One sound": "the radio, the recitation and a live
 * never play together"; design answers: "starting one stops the others"). The recitation and the radio are two
 * players over one engine; a live's sound comes from the voice library and has nothing to do with that engine. All
 * three are given the same [OneSound]: a sound takes it when it is asked for, and whatever had it until then is
 * stopped first. Stopped, not paused: its state is cleared, as when the person stops it.
 *
 * **Who has it.** A sound has it from the moment it is asked for until the person stops it or another sound begins:
 * while it loads, plays, stands paused, or has ended by itself and still shows. A live has it for as long as a
 * person is in it. So [playing] is the one sound a dock may show.
 *
 * **Nothing returns.** When the sound that took over ends, the one it stopped does not come back by itself (the
 * stage's map, open point 19, is not decided).
 *
 * A player that is given none has one of its own, and plays alone as before.
 */
class OneSound {
    private val holder = MutableStateFlow<Sound?>(null)

    /** The sound that has the one place, or null when none has. */
    val playing: StateFlow<Sound?> = holder.asStateFlow()

    private val stops = mutableMapOf<Sound, () -> Unit>()

    /**
     * A player says how it is stopped when another sound begins: [stop] clears its state and ends what it has under
     * way. It does not touch the engine, which is the other sound's by then. (A live ends its own sound, which is
     * not the engine's.)
     */
    fun seat(sound: Sound, stop: () -> Unit) {
        stops[sound] = stop
    }

    /**
     * [sound] is asked for. Whatever else had the engine is stopped first, and its state says so before this one
     * says it is loading. Answers whether another sound gave way: the engine then still holds that sound's file, and
     * the player that begins empties it before it fetches anything, so the old sound is not heard a moment longer.
     */
    fun take(sound: Sound): Boolean {
        val before = holder.value
        if (before == sound) return false
        if (before != null) stops[before]?.invoke()
        holder.value = sound
        return before != null
    }

    /** [sound] was stopped by the person, or from outside the app: no sound has the engine. */
    fun leave(sound: Sound) {
        holder.compareAndSet(sound, null)
    }

    /** Whether the engine is [sound]'s to command: no other sound has the one place. */
    fun free(sound: Sound): Boolean = holder.value.let { it == null || it == sound }
}
