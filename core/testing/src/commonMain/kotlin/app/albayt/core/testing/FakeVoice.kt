package app.albayt.core.testing

import app.albayt.core.common.Cause
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.MicrophoneRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The sound of a room as a test says it is (docs/specs/realtime.md, "The voice"): no library and no server, for
 * the tests of whatever stands on [Voice]. It keeps the interface's own promises, so a test cannot make it say
 * what the real one never would: a microphone is never open without leave, and a phone is in one room at a time.
 *
 * A test answers for the voice server: what a joining comes to ([joins]), who speaks, leave given and taken, the
 * room's number, a dropped connection, and each way a room ends.
 */
class FakeVoice(private val self: VoiceName = VoiceName("this-phone-in-the-room")) : Voice {
    override val state = MutableStateFlow<VoiceState>(VoiceState.Left)
    override var onThisNetwork = false

    private val sounds = MutableStateFlow<Map<VoiceName, Float>>(emptyMap())

    /** What [sounds] was told. As the real one, it is empty out of a room and has nothing of a closed microphone. */
    override val levels: Flow<Map<VoiceName, Float>> = combine(sounds, state) { levels, now ->
        val here = (now as? VoiceState.In)?.now ?: return@combine emptyMap()
        levels.filterKeys { it != here.self || here.microphoneOpen }
    }.distinctUntilChanged()

    /** How loud the phone's microphone is before a room; null for one the phone does not give. */
    val microphone = MutableStateFlow<Float?>(null)

    /** Whether the phone's microphone is open for a check now. */
    val isChecked: Boolean get() = microphone.subscriptionCount.value > 0

    /** As the real one, it is let go the moment a room is being joined. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val microphoneBeforeARoom: Flow<Float?> = state
        .map { it is VoiceState.Left || it is VoiceState.Out || it is VoiceState.Failed }
        .distinctUntilChanged()
        .flatMapLatest { inNoRoom -> if (inNoRoom) microphone else flowOf(null) }

    /** Whether anybody looks at the levels now: nothing is measured while nobody does. */
    val isLookedAt: Boolean get() = sounds.subscriptionCount.value > 0

    /** Every pass a joining was asked with, in order. */
    val passes = mutableListOf<VoicePass>()

    /** What the next joining comes to. */
    var joins: Answer<Unit, JoinRefusal> = Answer.Done(Unit)

    /** Whether the room a phone joins lets it speak from the start, as a reciter's pass does. */
    var joinsWithLeave = false

    /** When set, a joining waits here, so that what a screen shows meanwhile can be read. */
    var joinWaits: CompletableDeferred<Unit>? = null

    /** Why the microphone does not open although the server lets it, or null: the phone's own leave, say. */
    var microphoneFails: Cause? = null

    override suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal> {
        passes += pass
        // On the way back into a room it is that until it is there, whatever a try comes to.
        val wayBack = (state.value as? VoiceState.Reconnecting)?.takeIf { it.room == pass.room }
        // Put out of it a moment before, it is that still when the pass is not taken: another may follow.
        val letDown = (state.value as? VoiceState.Out)?.takeIf { it.room == pass.room && it.why == SentOut.Removed }
        val onItsWay = wayBack ?: VoiceState.Joining(pass.room)
        state.value = onItsWay
        joinWaits?.await()
        // The phone left, or joined again, while this joining waited.
        if (state.value != onItsWay) return Answer.Refused(JoinRefusal.Left)
        val answer = joins
        state.value = when (answer) {
            is Answer.Done -> VoiceState.In(pass.room, InVoice(self, emptySet(), joinsWithLeave, false, null))
            is Answer.Refused -> wayBack ?: letDown ?: VoiceState.Left
            is Answer.Failed -> wayBack ?: VoiceState.Failed(pass.room, answer.cause)
        }
        return answer
    }

    override suspend fun openMicrophone(): Answer<Unit, MicrophoneRefusal> {
        val failing = microphoneFails
        return when (val now = state.value) {
            is VoiceState.In -> when {
                !now.now.hasLeave -> Answer.Refused(MicrophoneRefusal.NoLeave)
                failing != null -> Answer.Failed(failing)
                else -> Answer.Done(Unit).also { change { it.copy(microphoneOpen = true) } }
            }
            is VoiceState.Reconnecting -> Answer.Failed(Cause.Lost)
            else -> Answer.Failed(Cause.Unexpected)
        }
    }

    override suspend fun closeMicrophone() = change { it.copy(microphoneOpen = false) }

    override suspend fun leave() {
        state.value = VoiceState.Left
    }

    /** How loud each voice is from now on, by its name in the room; a voice not named makes no sound. */
    fun sounds(vararg levels: Pair<VoiceName, Float>) {
        sounds.value = mapOf(*levels)
    }

    /** The voice server says who is speaking now. */
    fun speaking(who: Set<VoiceName>) = change { it.copy(speaking = who) }

    /** The service gives or takes this phone's leave to speak. Taken, an open microphone closes. */
    fun leave(has: Boolean) = change { it.copy(hasLeave = has, microphoneOpen = it.microphoneOpen && has) }

    /** A moderator closes this phone's microphone; its person may open it again. */
    fun muted() = change { it.copy(microphoneOpen = false) }

    /** The service writes the state's number into the room. Like the real one, it only ever rises. */
    fun number(number: Long) = change { now -> now.copy(number = maxOf(now.number ?: number, number)) }

    /** The connection drops, and an open microphone closes with it. The way back is another [join]. */
    fun dropped() {
        (state.value as? VoiceState.In)?.let {
            state.value = VoiceState.Reconnecting(it.room, it.now.copy(microphoneOpen = false))
        }
    }

    /** The voice server lets this phone go. */
    fun sentOut(why: SentOut) {
        room()?.let { state.value = VoiceState.Out(it, why) }
    }

    /** The room is lost and the phone stops trying. */
    fun lost(cause: Cause = Cause.Lost) {
        room()?.let { state.value = VoiceState.Failed(it, cause) }
    }

    private fun room(): VoiceRoom? = when (val now = state.value) {
        is VoiceState.In -> now.room
        is VoiceState.Reconnecting -> now.room
        is VoiceState.Joining -> now.room
        else -> null
    }

    private fun change(how: (InVoice) -> InVoice) {
        when (val now = state.value) {
            is VoiceState.In -> state.value = now.copy(now = how(now.now))
            is VoiceState.Reconnecting -> state.value = now.copy(last = how(now.last))
            else -> Unit
        }
    }
}
