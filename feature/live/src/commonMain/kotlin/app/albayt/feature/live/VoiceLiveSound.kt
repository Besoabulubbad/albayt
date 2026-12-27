package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.domain.LiveTurn
import app.albayt.core.live.LiveId
import app.albayt.core.live.Refusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoiceEase
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.eased
import app.albayt.core.realtime.refusalOrNull
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The sound of a live by the voice server (docs/specs/screens/live.md, "The sound of a live"): the pass asked of
 * the service ([VoiceDoor]), the room joined with it ([Voice]), and what the voice says of itself said as a live's
 * page needs it.
 *
 * - **A pass is asked for each joining** and handed to the voice and to nothing else. It is never written anywhere.
 *   One the voice server does not take (its time passed, or it was taken back) is asked for once more; a second
 *   that is not taken is a service that does not answer as it should, and is said so.
 * - **A pass the rules refuse** for a reason the live's own state says (it is over, it has not begun, the person was
 *   removed) leaves the sound off with no word of its own: the page says why, from the live.
 * - **Removed by the service, this comes back in by itself.** "At 'play' [the service] removes each person who held
 *   the microphone ... and they come back in with a fresh listener's pass" (ADR 0058). Whether they may is the
 *   rules' answer to the new pass: a person a moderator removed is refused it. The pass is asked for [comesBackAfter]
 *   the removal, because the voice server takes none that was made in the moment of the removal itself.
 * - **One sound** ([LiveTurn]): a recitation or the radio is stopped when a live's sound is asked for; when one of
 *   them is asked for, this leaves the live's sound at once and says so. Nothing comes back by itself.
 * - **The sound goes on without its page's screen:** with the screen off, or with another app in front, for as long
 *   as nobody leaves. What holds it there is the voice's own (docs/specs/realtime.md, "The Android side").
 *
 * It lives as long as the app and not as long as a page, so that leaving is done after the page is gone. It is asked
 * from the main thread and keeps its state there; the voice library is called off it.
 */
internal class VoiceLiveSound(
    private val voice: Voice,
    private val door: VoiceDoor,
    private val turn: LiveTurn,
    dispatchers: DispatcherProvider,
    private val comesBackAfter: Duration = COMES_BACK_AFTER,
) : LiveSound {

    private val said = MutableStateFlow<SoundState>(SoundState.Off)
    override val state: StateFlow<SoundState> = said.asStateFlow()

    override val onThisNetwork: Boolean get() = voice.onThisNetwork

    override val levels: Flow<SoundLevels> = voice.levels.eased().map { voices ->
        val self = (voice.state.value as? VoiceState.In)?.now?.self
        SoundLevels(own = voices[self] ?: 0f, voices = voices)
    }

    // A step of the easing for each measure, which come as often as the easing's steps do.
    override val microphoneBefore: Flow<Float?> = flow {
        var ease = VoiceEase()
        voice.microphoneBeforeARoom.collect { level ->
            if (level == null) ease = VoiceEase()
            emit(level?.let { ease.next(mapOf(HERE to it))[HERE] ?: 0f })
        }
    }.distinctUntilChanged()

    /** What nothing caught does not end the app: the sound says that it failed. */
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.main + net { failed(it) })
    private val offMain = dispatchers.default

    /** The joining and following under way, or the leaving. One at a time: the next begins when this one is over. */
    private var doing: Job? = null

    override suspend fun join(live: LiveId) {
        said.value = SoundState.Joining
        // Until the phone is in the sound or it is said why not; a leaving meanwhile ends it too.
        val answered = Job()
        instead { hear(VoiceRoom.OfLive(live), answered) }.invokeOnCompletion { answered.complete() }
        answered.join()
    }

    override fun leave() {
        if (doing == null) return
        out(SoundState.Off)
        turn.leave()
    }

    override suspend fun openMicrophone(): MicrophoneOpening =
        when (val answer = withContext(offMain) { voice.openMicrophone() }) {
            is Answer.Done -> MicrophoneOpening.Open
            is Answer.Refused -> MicrophoneOpening.NoLeave
            is Answer.Failed -> if (answer.cause == Cause.Permission) {
                MicrophoneOpening.NotAllowedByPhone
            } else {
                MicrophoneOpening.Failed(answer.cause)
            }
        }

    override suspend fun closeMicrophone() = withContext(offMain) { voice.closeMicrophone() }

    /** [work] takes the place of whatever is under way, which is ended first. */
    private fun instead(work: suspend () -> Unit): Job {
        val before = doing
        // Ended from this moment: nothing it was on its way to say is said after this.
        before?.cancel()
        return scope.launch {
            before?.join()
            work()
        }.also { doing = it }
    }

    /** The sound is over on this phone: said at once, and the room left as soon as it can be. */
    private fun out(then: SoundState) {
        door.handBack()
        said.value = then
        instead { leaveRoom() }
    }

    private suspend fun leaveRoom() {
        if (voice.state.value != VoiceState.Left) withContext(offMain) { voice.leave() }
    }

    private suspend fun hear(room: VoiceRoom, answered: CompletableJob) {
        // Whatever room the phone was in or was refused: this is a new joining, and nothing of the old one is left.
        leaveRoom()
        turn.take(givesWay = { out(SoundState.Stopped(SoundStop.OtherSound)) })
        while (enter(room)) {
            val end = follow(room) { answered.complete() }
            if (end != VoiceState.Out(room, SentOut.Removed)) return over(end)
            said.value = SoundState.Joining
            delay(comesBackAfter)
        }
    }

    /** Asks for the pass and joins with it. False when the phone is not in the room; [state] then says why. */
    private suspend fun enter(room: VoiceRoom): Boolean {
        var passes = 0
        while (true) {
            val pass = pass(room) ?: return false
            val answer = withContext(offMain) { voice.join(pass) }
            passes++
            if (answer.refusalOrNull() == JoinRefusal.PassNotTaken && passes < PASSES) continue
            return joined(answer)
        }
    }

    /** The pass into [room], or null when none was given; [state] then says why. */
    private suspend fun pass(room: VoiceRoom): VoicePass? = when (val answer = door.ask(room)) {
        is Answer.Done -> answer.value
        is Answer.Refused -> {
            said.value = notGiven(answer.why)
            null
        }
        is Answer.Failed -> {
            said.value = SoundState.Failed(answer.cause)
            null
        }
    }

    /**
     * Why the rules gave no pass. Three of the reasons are the live's own state, which its page shows. Any other is
     * one no page should meet, since a page asks only for a live its phone is in.
     */
    private fun notGiven(why: PassRefusal): SoundState = when ((why as? PassRefusal.OfLive)?.why) {
        Refusal.LiveEnded, Refusal.NotBegun, Refusal.Removed -> SoundState.Off
        else -> SoundState.Failed(Cause.Unexpected)
    }

    private fun joined(answer: Answer<Unit, JoinRefusal>): Boolean {
        said.value = when (answer) {
            // The room's own state says more, and is followed from here.
            is Answer.Done -> return true
            is Answer.Failed -> SoundState.Failed(answer.cause)
            is Answer.Refused -> when (answer.why) {
                JoinRefusal.PassNotTaken -> SoundState.Failed(Cause.Service)
                JoinRefusal.LocalNetworkNotAllowed -> SoundState.NeedsLocalNetwork
                JoinRefusal.Left -> SoundState.Off
            }
        }
        return false
    }

    /** Says the room's sound as it changes, until the phone is out of it. Answers how that came. */
    private suspend fun follow(room: VoiceRoom, isIn: () -> Unit): VoiceState = voice.state
        .onEach { now ->
            when {
                now is VoiceState.In && now.room == room -> said.value = on(now.now, returning = false)
                now is VoiceState.Reconnecting && now.room == room -> said.value = on(now.last, returning = true)
            }
            isIn()
        }
        .first { now -> now !is VoiceState.In && now !is VoiceState.Reconnecting }

    private fun on(now: InVoice, returning: Boolean) = SoundState.On(now.hasLeave, now.microphoneOpen, returning)

    /** The phone is out of the room, and does not come back in by itself. */
    private fun over(end: VoiceState) {
        said.value = when (end) {
            is VoiceState.Failed -> SoundState.Failed(end.cause)
            is VoiceState.Out -> when (end.why) {
                SentOut.Closed -> SoundState.Stopped(SoundStop.RoomClosed)
                SentOut.Elsewhere -> SoundState.Stopped(SoundStop.OtherPhone)
                SentOut.Removed -> SoundState.Off
            }
            // The room was left by something that is not this.
            VoiceState.Left, is VoiceState.Joining, is VoiceState.In, is VoiceState.Reconnecting -> SoundState.Off
        }
    }

    /** What nothing caught, once: a room that cannot be left either is not left again and again. */
    private fun failed(cause: Cause) {
        if (said.value !is SoundState.Failed) out(SoundState.Failed(cause))
    }

    private companion object {
        /** This phone, before any room has given it a name. */
        val HERE = VoiceName("")

        /** A pass that is not taken is asked for once more, and no more. */
        const val PASSES = 2

        /**
         * How long after its removal by the service a phone asks for the pass that brings it back. The removal takes
         * back every pass made until the second after it (`revoke_token_ts`, tooling/voice-trial/world.ts), and the
         * sound stays held for a removed person for fifteen (docs/specs/realtime.md, "A person the service removed").
         */
        val COMES_BACK_AFTER = 2.seconds
    }
}
