package app.albayt.core.voice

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The voice's rules, the same on every platform (docs/specs/realtime.md, "The voice"): one phone in one room at a
 * time, its state whole, and what each word of the voice library means for it. It names no library: [engines]
 * makes one use of the platform's library for each joining, [hold] keeps the sound with the screen off, and the
 * three questions are the phone's own ([connected]: has it a connection; [microphoneAllowed]: does the person let
 * the app use the microphone; [localNetworkAllowed]: does the person let it reach devices on the phone's own
 * network, which is asked only for a voice server that is there, ADR 0059).
 *
 * It decides nothing about who may enter or speak. The voice server does; this says what the server said.
 */
class RoomVoice(
    private val address: VoiceAddress,
    private val engines: () -> VoiceEngine,
    private val hold: VoiceHold,
    private val connected: suspend () -> Boolean,
    private val microphoneAllowed: () -> Boolean,
    private val localNetworkAllowed: () -> Boolean,
    private val scope: CoroutineScope,
    private val rejoinWithin: Duration = REJOIN_WITHIN,
) : Voice {

    /** One joining and what follows it, until the phone is out of that room again. */
    private class Session(val room: VoiceRoom, val engine: VoiceEngine) {
        var following: Job? = null

        /** What the library said before the joining was answered: taken once the phone is in the room. */
        val early = mutableListOf<EngineEvent>()
    }

    private val lock = Mutex()
    private var session: Session? = null

    /** The hold kept for a person the service removed, for as long as they may come back in (see [sentOut]). */
    private var waiting: Job? = null

    private val said = MutableStateFlow<VoiceState>(VoiceState.Left)
    override val state: StateFlow<VoiceState> = said

    override suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal> {
        val room = pass.room
        // A voice server on the house's own Wi-Fi, and a phone not yet let reach it: without that leave the phone
        // drops every packet with no word of why, so nothing is tried and the reason is said.
        if (address.local && !localNetworkAllowed()) return Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        if (!connected()) {
            lock.withLock {
                end(VoiceState.Failed(room, Cause.Offline))
            }
            return Answer.Failed(Cause.Offline)
        }
        val mine = lock.withLock {
            // A person the service removed comes back in while the sound is still held: the hold is not let go.
            val held = waiting != null
            end(VoiceState.Joining(room), keepHold = held)
            if (!hold.hold(speaks = false)) return failed(room, Cause.Permission)
            Session(room, engines()).also { made ->
                session = made
                made.following = scope.launch { made.engine.events.collect { on(made, it) } }
            }
        }
        val result = try {
            mine.engine.join(address, pass.word)
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) { lock.withLock { if (session === mine) end(VoiceState.Left) } }
            throw cancelled
        }
        return lock.withLock { joined(mine, result) }
    }

    /** Called with the lock held. */
    private suspend fun joined(mine: Session, result: JoinResult): Answer<Unit, JoinRefusal> {
        if (session !== mine) {
            // The room ended, or the phone left, while the answer was on its way: what ended it has been said.
            val lost = (said.value as? VoiceState.Failed)?.takeIf { it.room == mine.room }
            return if (lost != null) Answer.Failed(lost.cause) else Answer.Refused(JoinRefusal.Left)
        }
        return when (result) {
            is JoinResult.In -> {
                said.value = VoiceState.In(mine.room, result.joined.asNow())
                val early = mine.early.toList()
                mine.early.clear()
                early.forEach { take(mine, it) }
                Answer.Done(Unit)
            }
            is JoinResult.Not -> when (result.why) {
                NotJoined.PassRefused -> {
                    end(VoiceState.Left)
                    Answer.Refused(JoinRefusal.PassNotTaken)
                }
                NotJoined.Closed -> {
                    end(VoiceState.Left)
                    Answer.Refused(JoinRefusal.Left)
                }
                NotJoined.NoSuchRoom -> failed(mine.room, Cause.Gone)
                NotJoined.Unreachable -> failed(mine.room, if (connected()) Cause.Service else Cause.Offline)
                NotJoined.Unknown -> failed(mine.room, Cause.Unexpected)
            }
        }
    }

    private fun failed(room: VoiceRoom, cause: Cause): Answer<Nothing, Nothing> {
        end(VoiceState.Failed(room, cause))
        return Answer.Failed(cause)
    }

    override suspend fun openMicrophone(): Answer<Unit, MicrophoneRefusal> {
        val mine = lock.withLock {
            val now = (said.value as? VoiceState.In)?.now ?: return Answer.Failed(notIn())
            if (!now.hasLeave) return Answer.Refused(MicrophoneRefusal.NoLeave)
            if (now.microphoneOpen) return Answer.Done(Unit)
            if (!microphoneAllowed()) return Answer.Failed(Cause.Permission)
            // The hold names the microphone before the microphone opens, while the app is still on screen:
            // Android gives that kind to nothing started later, and cuts a microphone that has none (ADR 0058).
            if (!hold.hold(speaks = true)) {
                hold.hold(speaks = false)
                return Answer.Failed(Cause.Permission)
            }
            checkNotNull(session)
        }
        val opened = try {
            mine.engine.openMicrophone()
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) { lock.withLock { closeNow(mine) } }
            throw cancelled
        }
        return lock.withLock {
            val now = (said.value as? VoiceState.In)?.takeIf { session === mine }
            when {
                opened && now != null && now.now.hasLeave -> {
                    said.value = now.copy(now = now.now.copy(microphoneOpen = true))
                    Answer.Done(Unit)
                }
                // The leave was taken, or the room left, while the microphone was opening: it is closed again.
                else -> {
                    closeNow(mine)
                    val still = (said.value as? VoiceState.In)?.takeIf { session === mine }
                    when {
                        still == null -> Answer.Failed(notIn())
                        !still.now.hasLeave -> Answer.Refused(MicrophoneRefusal.NoLeave)
                        else -> Answer.Failed(Cause.Service)
                    }
                }
            }
        }
    }

    /** Why a microphone cannot open outside a room: a connection that dropped, or a request nobody should send. */
    private fun notIn(): Cause = if (said.value is VoiceState.Reconnecting) Cause.Lost else Cause.Unexpected

    override suspend fun closeMicrophone() {
        lock.withLock { session?.let { closeNow(it) } }
    }

    /** Called with the lock held: the microphone is closed, said so, and the hold is a listener's again. */
    private suspend fun closeNow(mine: Session) {
        mine.engine.closeMicrophone()
        if (session !== mine) return
        change { it.copy(microphoneOpen = false) }
        if (said.value is VoiceState.In || said.value is VoiceState.Reconnecting) hold.hold(speaks = false)
    }

    override suspend fun leave() {
        lock.withLock { end(VoiceState.Left) }
    }

    /** What the voice library said, for the room this phone is in. A word of a room already left is nothing. */
    private suspend fun on(mine: Session, event: EngineEvent) = lock.withLock {
        when {
            session !== mine -> Unit
            // Before the joining is answered only an end is acted on; the rest waits for the room it is about.
            said.value is VoiceState.Joining && event !is EngineEvent.Ended -> mine.early += event
            else -> take(mine, event)
        }
    }

    /** Called with the lock held, for the room this phone is in. */
    private suspend fun take(mine: Session, event: EngineEvent) {
        when (event) {
            is EngineEvent.Speaking -> change { it.copy(speaking = event.who.mapTo(mutableSetOf(), ::VoiceName)) }
            is EngineEvent.Word -> change { it.copy(number = higher(it.number, event.word)) }
            is EngineEvent.Leave -> {
                val open = now()?.microphoneOpen == true
                change { it.copy(hasLeave = event.has, microphoneOpen = it.microphoneOpen && event.has) }
                // Leave taken from an open microphone: the server has stopped taking it; the phone lets it go.
                if (!event.has && open) closeNow(mine)
            }
            EngineEvent.MicrophoneClosed -> if (now()?.microphoneOpen == true) closeNow(mine)
            EngineEvent.Reconnecting -> (said.value as? VoiceState.In)?.let {
                said.value = VoiceState.Reconnecting(it.room, it.now)
            }
            EngineEvent.Reconnected -> (said.value as? VoiceState.Reconnecting)?.let {
                said.value = VoiceState.In(it.room, it.last)
            }
            is EngineEvent.Ended -> ended(mine, event.how)
        }
    }

    private suspend fun ended(mine: Session, how: RoomEnd) {
        when (how) {
            RoomEnd.ByUs -> Unit
            RoomEnd.Removed -> sentOut(mine)
            RoomEnd.RoomClosed -> end(VoiceState.Out(mine.room, SentOut.Closed))
            RoomEnd.Elsewhere -> end(VoiceState.Out(mine.room, SentOut.Elsewhere))
            RoomEnd.ServerStopped -> end(VoiceState.Failed(mine.room, Cause.Service))
            RoomEnd.Lost -> end(VoiceState.Failed(mine.room, if (connected()) Cause.Lost else Cause.Offline))
        }
    }

    /**
     * The service removed this person. That is how it takes the microphone back for good (ADR 0058): the person
     * asks for a fresh pass and comes back in as a listener, perhaps with the screen off, where a hold let go
     * cannot be taken again. So the hold is kept, as a listener's, for [rejoinWithin]; a person who is not let
     * back in is held no longer than that.
     */
    private fun sentOut(mine: Session) {
        end(VoiceState.Out(mine.room, SentOut.Removed), keepHold = hold.hold(speaks = false))
        if (waiting != null) return
        waiting = scope.launch {
            delay(rejoinWithin)
            lock.withLock {
                waiting = null
                if (session == null) hold.release()
            }
        }
    }

    /**
     * Called with the lock held: ends whatever room the phone is in or joining, and says [then]. The hold is let
     * go unless [keepHold], and a hold kept for a removed person is let go with it.
     */
    private fun end(then: VoiceState, keepHold: Boolean = false) {
        session?.let { was ->
            was.following?.cancel()
            was.engine.close()
        }
        session = null
        if (!keepHold) {
            waiting?.cancel()
            waiting = null
            hold.release()
        }
        said.value = then
    }

    private fun now(): InVoice? = when (val state = said.value) {
        is VoiceState.In -> state.now
        is VoiceState.Reconnecting -> state.last
        else -> null
    }

    private inline fun change(how: (InVoice) -> InVoice) {
        when (val state = said.value) {
            is VoiceState.In -> said.value = state.copy(now = how(state.now))
            is VoiceState.Reconnecting -> said.value = state.copy(last = how(state.last))
            else -> Unit
        }
    }

    private fun Joined.asNow() = InVoice(
        self = VoiceName(self),
        speaking = speaking.mapTo(mutableSetOf(), ::VoiceName),
        hasLeave = hasLeave,
        microphoneOpen = false,
        number = stateNumber(word),
    )

    companion object {
        /** How long the sound stays held for a person the service removed, so that a fresh pass can bring them back. */
        val REJOIN_WITHIN: Duration = 15.seconds

        private const val LONGEST_NUMBER = 18

        /**
         * The number of the live's state in the room's [word], or null when the word is not one. The voice
         * server carries that number and nothing else of the live's state (docs/research/voice-server.md, "How
         * the live's state should travel"): whatever else a room's word may hold is not read.
         */
        fun stateNumber(word: String?): Long? =
            word?.takeIf { it.length in 1..LONGEST_NUMBER && it.all { digit -> digit in '0'..'9' } }?.toLong()

        /** A phone takes a number only when it is higher than the one it holds: order of arrival means nothing. */
        internal fun higher(held: Long?, word: String?): Long? {
            val arrived = stateNumber(word) ?: return held
            return if (held == null || arrived > held) arrived else held
        }
    }
}
