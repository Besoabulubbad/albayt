package app.albayt.core.domain

import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Refusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.canBeHeard
import app.albayt.core.realtime.causeOrNull
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The sound of a live, one for the app: by the voice server where the build and the phone have a voice, else none. */
fun liveSound(voice: Voice, door: VoiceDoor, turn: LiveTurn, dispatchers: DispatcherProvider): LiveSound =
    if (voice.canBeHeard) VoiceLiveSound(voice, door, turn, dispatchers) else NoLiveSound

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
 *   rules' answer to the new pass: a person a moderator removed is refused it. The pass is asked for at once, so that
 *   whoever spoke hears the recitation from its first words ([NEXT_PASS_AFTER] says when that is too soon).
 * - **A connection that drops is made anew by this,** and by nothing else (docs/specs/realtime.md, "The way back"):
 *   with a pass of its own each time, since one is good for ten minutes and is taken back from a reciter who was away,
 *   and tried for [comesBackWithin], the rules' own time for a phone that lost its live. Until then it says that the
 *   sound is returning; after it, why it is not back. The page's own word is not waited for.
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
    private val comesBackWithin: Duration = LiveNumbers().connectionGivesUpAfter,
) : LiveSound {

    private val said = MutableStateFlow<SoundState>(SoundState.Off)
    override val state: StateFlow<SoundState> = said.asStateFlow()

    override var live: LiveId? = null
        private set

    override val onThisNetwork: Boolean get() = voice.onThisNetwork

    override val levels: Flow<SoundLevels> = voice.levels.map { voices ->
        val self = (voice.state.value as? VoiceState.In)?.now?.self
        SoundLevels(own = voices[self] ?: 0f, voices = voices)
    }

    override val microphoneBefore: Flow<Float?> = voice.microphoneBeforeARoom.distinctUntilChanged()

    /** What nothing caught does not end the app: the sound says that it failed. */
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.main + net { failed(it) })
    private val offMain = dispatchers.default

    /** The joining and following under way, or the leaving. One at a time: the next begins when this one is over. */
    private var doing: Job? = null

    override suspend fun join(live: LiveId) {
        this.live = live
        said.value = SoundState.Joining
        // Until the phone is in the sound or it is said why not; a leaving meanwhile ends it too.
        val answered = Job()
        instead { hear(VoiceRoom.OfLive(live), answered) }.invokeOnCompletion { answered.complete() }
        answered.join()
    }

    override fun leave(live: LiveId) {
        if (this.live != live) return
        this.live = null
        out(SoundState.Off)
        turn.leave()
    }

    override suspend fun openMicrophone(): MicrophoneOpening {
        val answer = withContext(offMain) { voice.openMicrophone() }
        untilItIsSaid()
        return when (answer) {
            is Answer.Done -> MicrophoneOpening.Open
            is Answer.Refused -> MicrophoneOpening.NoLeave
            is Answer.Failed -> if (answer.cause == Cause.Permission) {
                MicrophoneOpening.NotAllowedByPhone
            } else {
                MicrophoneOpening.Failed(answer.cause)
            }
        }
    }

    override suspend fun closeMicrophone() {
        withContext(offMain) { voice.closeMicrophone() }
        untilItIsSaid()
    }

    /**
     * [state] says what was just done to the microphone before whoever asked is answered. The voice's word of it
     * ([follow]) is in the main thread's queue by now, and an answer that is quick enough would be there first:
     * whoever asked would find the microphone they just opened closed, take it for one that something else closed,
     * and close it. So the answer goes to the end of that queue. The word is still the voice's alone, in its order.
     */
    private suspend fun untilItIsSaid() = yield()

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
        // Whatever room the phone was in or was refused: this is a new joining, and nothing of the old one is left. The
        // room it is in now is joined anew by the joining itself, which keeps the phone's hold on the sound.
        val now = voice.state.value
        val isThere = (now as? VoiceState.In)?.room == room || (now as? VoiceState.Reconnecting)?.room == room
        if (!isThere) leaveRoom()
        turn.take(givesWay = { out(SoundState.Stopped(SoundStop.OtherSound)) })
        var whyNot = enter(room)
        while (whyNot == null) {
            val end = follow(room) { answered.complete() }
            whyNot = when (end) {
                VoiceState.Out(room, SentOut.Removed) -> {
                    said.value = SoundState.Joining
                    enter(room, back = true, letDown = true)
                }
                is VoiceState.Reconnecting -> comeBack(room, end.last)
                else -> over(end)
            }
        }
        // Of a room it was on its way back into nothing is held any more.
        val last = voice.state.value
        if (last is VoiceState.Reconnecting || last == VoiceState.Out(room, SentOut.Removed)) leaveRoom()
        said.value = whyNot
    }

    /**
     * Asks for the pass and joins with it. Null once the phone is in the room; else what there is to say of it.
     *
     * On the way [back] a room that was left meanwhile stays left. It was not left by this: the app was swiped away,
     * and nobody is there to hear it. For whoever was just [letDown] from speaking a pass that is not taken may have
     * been made too soon, so the next is asked for a moment later.
     */
    private suspend fun enter(room: VoiceRoom, back: Boolean = false, letDown: Boolean = false): SoundState? {
        var left = if (letDown) PASSES_ONCE_LET_DOWN else PASSES
        while (true) {
            val given = door.ask(room)
            val pass = given.valueOrNull() ?: return notGiven(given)
            if (back && voice.state.value == VoiceState.Left) return SoundState.Off
            val answer = withContext(offMain) { voice.join(pass) }
            left--
            if (answer.refusalOrNull() != JoinRefusal.PassNotTaken || left == 0) return notJoined(answer)
            if (letDown) delay(NEXT_PASS_AFTER)
        }
    }

    /**
     * The connection dropped, with the room as it [last] was. A failure is tried again, sooner where the service was
     * not reached (which costs nobody anything) than where it answered; whatever else is said is said at once. Null
     * once the phone is back in the room; else what there is to say of it.
     */
    private suspend fun comeBack(room: VoiceRoom, last: InVoice): SoundState? {
        said.value = on(last, returning = true)
        var whyNot: SoundState? = SoundState.Failed(Cause.Lost)
        withTimeoutOrNull(comesBackWithin) {
            while (whyNot is SoundState.Failed) {
                withTimeoutOrNull(TRIED_FOR) { whyNot = enter(room, back = true) }
                val cause = (whyNot as? SoundState.Failed)?.cause?.takeUnless { isIn(room) } ?: break
                delay(if (cause == Cause.Offline || cause == Cause.Lost) AGAIN_SOON else AGAIN)
            }
        }
        // A time can be over in the very moment in which the phone is in again, before that is answered. Then it is in.
        return whyNot.takeUnless { isIn(room) }
    }

    private fun isIn(room: VoiceRoom): Boolean = (voice.state.value as? VoiceState.In)?.room == room

    /**
     * Why there is no pass: what failed, or why the rules gave none. Three of their reasons are the live's own state,
     * which its page shows. Any other is one no page should meet, since a page asks only for a live its phone is in.
     */
    private fun notGiven(answer: Answer<VoicePass, PassRefusal>): SoundState =
        when ((answer.refusalOrNull() as? PassRefusal.OfLive)?.why) {
            Refusal.LiveEnded, Refusal.NotBegun, Refusal.Removed -> SoundState.Off
            else -> SoundState.Failed(answer.causeOrNull() ?: Cause.Unexpected)
        }

    /** Why the phone is not in the room; null when it is, and the room's own state, which is followed, says more. */
    private fun notJoined(answer: Answer<Unit, JoinRefusal>): SoundState? = when (answer) {
        is Answer.Done -> null
        is Answer.Failed -> SoundState.Failed(answer.cause)
        is Answer.Refused -> when (answer.why) {
            JoinRefusal.PassNotTaken -> SoundState.Failed(Cause.Service)
            JoinRefusal.LocalNetworkNotAllowed -> SoundState.NeedsLocalNetwork
            JoinRefusal.Left -> SoundState.Off
        }
    }

    /** Says the room's sound as it changes, until the phone is in it no more. Answers how that came. */
    private suspend fun follow(room: VoiceRoom, isIn: () -> Unit): VoiceState = voice.state
        .onEach { now ->
            if (now is VoiceState.In && now.room == room) said.value = on(now.now, returning = false)
            isIn()
        }
        .first { now -> now !is VoiceState.In }

    private fun on(now: InVoice, returning: Boolean) = SoundState.On(now.hasLeave, now.microphoneOpen, returning)

    /** What there is to say of a room the phone is out of and does not come back into by itself. */
    private fun over(end: VoiceState): SoundState = when (end) {
        is VoiceState.Failed -> SoundState.Failed(end.cause)
        is VoiceState.Out -> when (end.why) {
            SentOut.Closed -> SoundState.Stopped(SoundStop.RoomClosed)
            SentOut.Elsewhere -> SoundState.Stopped(SoundStop.OtherPhone)
            SentOut.Removed -> SoundState.Off
        }
        // The room was left by something that is not this.
        VoiceState.Left, is VoiceState.Joining, is VoiceState.In, is VoiceState.Reconnecting -> SoundState.Off
    }

    /** What nothing caught, once: a room that cannot be left either is not left again and again. */
    private fun failed(cause: Cause) {
        if (said.value !is SoundState.Failed) out(SoundState.Failed(cause))
    }

    private companion object {
        /** A pass that is not taken is asked for once more, and no more. */
        const val PASSES = 2

        /**
         * Whoever was let down from speaking asks at once for the pass that brings them back. The taking of their leave
         * refuses every pass dated before the second after it (server/src/voice-server.ts), and a listener's pass is
         * dated past that second (firebase/functions/src/accounts/token.ts). Where one is refused all the same, since
         * two clocks are apart or the service is an older one, the next is asked for this much later, and one more
         * after it. All of it is well within the time the sound stays held for them (docs/specs/realtime.md, "A person
         * the service removed").
         */
        val NEXT_PASS_AFTER = 1.seconds
        const val PASSES_ONCE_LET_DOWN = 3

        /** How long one try to come back is waited for: as the live's own asking is. */
        val TRIED_FOR = 5.seconds

        /** After a try that did not reach the service, and after one that did. */
        val AGAIN_SOON = 500.milliseconds
        val AGAIN = 2.seconds
    }
}
