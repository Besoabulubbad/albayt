package app.albayt.core.testing

import app.albayt.core.live.Moment
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.PassState
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** The door a test answers for: it gives a pass of its own word each time, unless told what to answer. */
class FakeVoiceDoor : VoiceDoor {
    override val state = MutableStateFlow<PassState>(PassState.None)

    /** Every room a pass was asked for, and every pass that was given, in order. */
    val asked = mutableListOf<VoiceRoom>()
    val given = mutableListOf<VoicePass>()

    /** How many times what was given was handed back. */
    var handedBack = 0
        private set

    /** What asking comes to; null gives a pass. */
    var answers: Answer<VoicePass, PassRefusal>? = null

    /** When set, asking waits here. */
    var waits: CompletableDeferred<Unit>? = null

    /** Asking fails with what nothing catches. */
    var throws = false

    override suspend fun ask(room: VoiceRoom): Answer<VoicePass, PassRefusal> {
        asked += room
        waits?.await()
        check(!throws) { "a fault on purpose" }
        answers?.let { return it }
        val pass = VoicePass(room, "pass-${asked.size}-${given.size}", Moment(0))
        given += pass
        return Answer.Done(pass)
    }

    override fun handBack() {
        handedBack++
    }
}
