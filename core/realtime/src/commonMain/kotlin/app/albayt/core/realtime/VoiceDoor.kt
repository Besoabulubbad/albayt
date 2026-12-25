package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Refusal
import app.albayt.core.live.RequestRefusal
import kotlinx.coroutines.flow.StateFlow

/** A place with sound: a live, or the room a person who asked to recite is heard in (ADR 0054). */
sealed interface VoiceRoom {
    data class OfLive(val live: LiveId) : VoiceRoom
    data class OfRequest(val person: PersonId) : VoiceRoom
}

/**
 * The pass into a room's sound, as the service made it after checking the person (ADR 0054). [word] is what the
 * voice server is shown; it is never written in a log, so this type does not print it. Past [until] it lets nobody
 * in, and another is asked for.
 */
class VoicePass(val room: VoiceRoom, val word: String, val until: Moment) {
    override fun toString(): String = "VoicePass($room, until=$until)"
    override fun equals(other: Any?): Boolean =
        other is VoicePass && room == other.room && word == other.word && until == other.until

    override fun hashCode(): Int = 31 * (31 * room.hashCode() + word.hashCode()) + until.hashCode()
}

/** Why no pass was given: the rules' own reason, of the live or of the request. */
sealed interface PassRefusal {
    data class OfLive(val why: Refusal) : PassRefusal
    data class OfRequest(val why: RequestRefusal) : PassRefusal
}

sealed interface PassState {
    data object None : PassState
    data class Asking(val room: VoiceRoom) : PassState
    data class Given(val pass: VoicePass) : PassState
    data class Refused(val room: VoiceRoom, val why: PassRefusal) : PassState
    data class Failed(val room: VoiceRoom, val cause: Cause) : PassState
}

/**
 * The way into the voice, and only its shape: a pass is asked for, and given or refused. No sound is here; the
 * voice library is handed the pass by whoever plays.
 */
interface VoiceDoor {
    val state: StateFlow<PassState>

    /** Asks for the pass into [room]. A pass is for one room, one person and a short time. */
    suspend fun ask(room: VoiceRoom): Answer<VoicePass, PassRefusal>

    /** Forgets the pass: the sound was left. */
    fun handBack()
}
