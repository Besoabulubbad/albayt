package app.albayt.core.voice

import app.albayt.core.common.Cause
import app.albayt.core.live.PlaceHeard
import app.albayt.core.live.placeHeardFrom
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The voice's rules, the same on every platform (docs/specs/realtime.md, "The voice"): one phone in one room at a
 * time, its state whole, and what each word of the voice library means for it. It names no library: [engines]
 * makes one use of the platform's library for each joining, [hold] keeps the sound with the screen off, and
 * [phone] answers what only the phone knows.
 *
 * It decides nothing about who may enter or speak. The voice server does; this says what the server said.
 *
 * **What a person is told of their microphone and what leaves their phone are one thing,** whatever the library does
 * (docs/specs/realtime.md, "A microphone is what it is said to be"):
 *
 * - Nothing of them is let through before [state] says that the microphone is open, and it is shut before [state] says
 *   that it is closed. A connection that drops closes it, and its return does not open it.
 * - The library's word is not enough: what leaves is counted ([VoiceEngine.sent]), twice a second from the first
 *   microphone on. Where the count does not bear [state] out twice in a row, or cannot be taken while the microphone is
 *   open, it is shut, that is said, and the connection is made anew.
 *
 * **A connection that is gone is not taken up again.** It is let go of the moment it is said to be gone, and [state]
 * says that the phone is on its way back; a [join] with a fresh pass, by whoever joined, is the way. The library's own
 * way back took between one and twelve seconds, or led nowhere, and a connection closed in the middle of it ended the
 * app (docs/specs/realtime.md, "The way back").
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomVoice(
    private val address: VoiceAddress,
    private val engines: () -> VoiceEngine,
    private val hold: VoiceHold,
    private val phone: VoicePhone,
    private val scope: CoroutineScope,
    private val rejoinWithin: Duration = REJOIN_WITHIN,
) : Voice {

    /**
     * One joining and what follows it, until the phone is out of that room again. [wayBack]: the connection to that
     * room had dropped, and this is a try to come back, which leaves [state] as it is until it is done. [letDown]: the
     * service had put this person out of that room a moment before, and a new pass may bring them back in.
     */
    private class Session(
        val room: VoiceRoom,
        val engine: VoiceEngine,
        val wayBack: VoiceState.Reconnecting?,
        val letDown: VoiceState.Out?,
    ) {
        var following: Job? = null

        /** The joining was answered, and the phone is in the room. */
        var isIn = false

        /** What the library said before the joining was answered: taken once the phone is in the room. */
        val early = mutableListOf<EngineEvent>()

        /** The microphone was asked for, the library has not answered yet, and nobody has closed it since. */
        var opening = false

        /** What leaves the phone being counted; null until a microphone of this phone opens in the room. */
        var counting: Job? = null

        /** The microphone opened or closed since the last count: the next one tells of neither. */
        var turned = false

        /** How many counts in a row have not borne out what is said. */
        var doubted = 0
    }

    private val lock = Mutex()
    private var session: Session? = null

    /** The last microphone found a dead connection, which was then made anew: once, and not again and again. */
    private var madeAnew = false

    /** The hold kept for a person who may come back in, or speak again, in a moment ([keepTheHold]). */
    private var waiting: Job? = null

    /** The sound is held as that of a speaker, whose microphone is shut ([Held.SpeakerAway]). */
    private var isAway = false

    private val said = MutableStateFlow<VoiceState>(VoiceState.Left)
    override val state: StateFlow<VoiceState> = said
    override val onThisNetwork: Boolean get() = address.local

    /** The phone's microphone is one thing's at a time: the check's before a room, or the room's own. */
    private val microphone = Mutex()

    override val microphoneBeforeARoom: Flow<Float?> = said
        .map { it is VoiceState.Left || it is VoiceState.Out || it is VoiceState.Failed }
        .distinctUntilChanged()
        .transformLatest { inNoRoom ->
            emit(null)
            if (inNoRoom && phone.microphoneAllowed()) {
                microphone.withLock { emitAll(phone.microphone()) }
                emit(null)
            }
        }

    /** The library's one use while the phone is in its room: the one whose sounds are measured. */
    private val sounding = MutableStateFlow<VoiceEngine?>(null)

    override val levels: Flow<Map<VoiceName, Float>> = sounding
        .flatMapLatest { engine ->
            // Something to draw before the first sound is measured.
            val measured = engine?.levels?.onStart { emit(emptyMap()) } ?: return@flatMapLatest flowOf(emptyMap())
            combine(measured, said, ::seen)
        }
        .distinctUntilChanged()

    init {
        // What says that a room is heard went with the app, and the phone would go on playing with nothing in sight to
        // stop it.
        scope.launch { hold.swipedAway.collect { leave() } }
    }

    /** What of the library's [levels] is so for this phone as it is in the room: its own only while it is sent. */
    private fun seen(levels: Map<String, Float>, state: VoiceState): Map<VoiceName, Float> {
        val now = (state as? VoiceState.In)?.now ?: return emptyMap()
        return levels.mapKeys { (name, _) -> VoiceName(name) }.filterKeys { it != now.self || now.microphoneOpen }
    }

    override suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal> {
        // A voice server on the house's own Wi-Fi, and a phone not yet let reach it: without that leave the phone
        // drops every packet with no word of why, so nothing is tried and the reason is said. Whether the phone has a
        // connection is not asked before: whoever holds a pass has just been answered by the service, and Android calls
        // a network good a second or two after it is.
        if (address.local && !phone.localNetworkAllowed()) return Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        val mine = lock.withLock { begin(pass.room) } ?: return Answer.Failed(Cause.Permission)
        val result = try {
            mine.engine.join(address, pass.word)
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                lock.withLock { if (session === mine) end(mine.wayBack ?: VoiceState.Left, mine.wayBack != null) }
            }
            throw cancelled
        }
        return lock.withLock { joined(mine, result) }
    }

    /**
     * Called with the lock held: leaves whatever room the phone is in, holds the sound and makes the library's one use
     * for this joining. Null when the phone does not let the sound be held, which has then been said as the failure it
     * is.
     */
    private fun begin(room: VoiceRoom): Session? {
        // A person the service removed comes back in while the sound is still held, and so does one whose connection
        // dropped, or who joins anew the room they are in: the hold is not let go, since with the screen off it could
        // not be taken again.
        val wayBack = (said.value as? VoiceState.Reconnecting)?.takeIf { it.room == room }
        val letDown = (said.value as? VoiceState.Out)?.takeIf { it.room == room && it.why == SentOut.Removed }
        session?.takeIf { it.room == room && isSending(it) }?.let { keepTheHold(isAway = true) }
        val isThere = wayBack != null || session?.room == room
        end(wayBack ?: VoiceState.Joining(room), keepHold = waiting != null || isThere)
        // On the way back it is held as it was when the connection dropped.
        if (wayBack == null && !hold.hold(if (isAway) Held.SpeakerAway else Held.Listener)) {
            end(VoiceState.Failed(room, Cause.Permission))
            return null
        }
        return Session(room, engines(), wayBack, letDown).also { made ->
            session = made
            made.following = scope.launch { made.engine.events.collect { on(made, it) } }
        }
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
                mine.isIn = true
                said.value = VoiceState.In(mine.room, result.joined.asNow())
                sounding.value = mine.engine
                val early = mine.early.toList()
                mine.early.clear()
                early.forEach { take(mine, it) }
                Answer.Done(Unit)
            }
            is JoinResult.Not -> when (result.why) {
                NotJoined.PassRefused -> {
                    notTaken(mine)
                    Answer.Refused(JoinRefusal.PassNotTaken)
                }
                NotJoined.Closed -> {
                    end(VoiceState.Left)
                    Answer.Refused(JoinRefusal.Left)
                }
                NotJoined.NoSuchRoom -> failed(mine, Cause.Gone)
                NotJoined.Unreachable -> failed(mine, if (phone.connected()) Cause.Service else Cause.Offline)
                NotJoined.Unknown -> failed(mine, Cause.Unexpected)
            }
        }
    }

    /**
     * Called with the lock held: the voice server did not take the pass. The phone is where it was before it tried, and
     * the next pass may be a moment away, with the screen off. So what is held for whoever was on their way back is
     * held still; for a person the service put out, no longer than it would have been without this try.
     */
    private fun notTaken(mine: Session) = end(
        mine.wayBack ?: mine.letDown ?: VoiceState.Left,
        keepHold = mine.wayBack != null || (mine.letDown != null && waiting != null),
    )

    /** Called with the lock held. On the way back into a room it is on its way still, whatever this try came to. */
    private fun failed(mine: Session, cause: Cause): Answer<Nothing, Nothing> {
        end(mine.wayBack ?: VoiceState.Failed(mine.room, cause), keepHold = mine.wayBack != null)
        return Answer.Failed(cause)
    }

    override suspend fun openMicrophone(): Answer<Unit, MicrophoneRefusal> =
        when (val ready = lock.withLock { readyToOpen() }) {
            is Answer.Done -> ready.value?.let { open(it) } ?: Answer.Done(Unit)
            is Answer.Refused -> ready
            is Answer.Failed -> ready
        }

    /**
     * Called with the lock held: whether a microphone may open now. Done with the room it opens in, or with none
     * when it is open already; otherwise why not. A phone without leave is stopped here, before the library or the
     * phone's microphone is touched at all.
     */
    private fun readyToOpen(): Answer<Session?, MicrophoneRefusal> {
        val now = (said.value as? VoiceState.In)?.now
        return when {
            now == null -> Answer.Failed(notIn())
            !now.hasLeave -> Answer.Refused(MicrophoneRefusal.NoLeave)
            now.microphoneOpen -> Answer.Done(null)
            !phone.microphoneAllowed() -> Answer.Failed(Cause.Permission)
            // The hold names the microphone before the microphone opens, while the app is still on screen:
            // Android gives that kind to nothing started later, and cuts a microphone that has none (ADR 0058).
            !hold.hold(Held.Speaker) -> {
                isAway = false
                hold.hold(Held.Listener)
                Answer.Failed(Cause.Permission)
            }
            else -> {
                isAway = false
                Answer.Done(checkNotNull(session).also { it.opening = true })
            }
        }
    }

    private suspend fun open(mine: Session): Answer<Unit, MicrophoneRefusal> {
        val came = try {
            microphone.withLock {
                if (mine.opening) mine.engine.openMicrophone() else MicrophoneSending.NotTaken
            }
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) { lock.withLock { closeNow(mine) } }
            throw cancelled
        }
        return lock.withLock {
            val now = (said.value as? VoiceState.In)?.takeIf { session === mine }
            when {
                // The person, the server or a cut closed it while it was opening, or the room was left: it is said.
                !mine.opening || now == null -> {
                    shut(mine)
                    val hasLeave = now?.now?.hasLeave ?: true
                    if (hasLeave) Answer.Failed(notIn()) else Answer.Refused(MicrophoneRefusal.NoLeave)
                }
                came == MicrophoneSending.Sent -> {
                    mine.opening = false
                    madeAnew = false
                    // Said first, and then let through: until this moment nothing but silence has left.
                    said.value = now.copy(now = now.now.copy(microphoneOpen = true))
                    mine.engine.letThrough()
                    count(mine)
                    Answer.Done(Unit)
                }
                came == MicrophoneSending.NothingLeaves -> dead(mine)
                else -> {
                    closeNow(mine)
                    Answer.Failed(Cause.Service)
                }
            }
        }
    }

    /**
     * Called with the lock held: the phone is in the room by the server's word and nothing leaves it, nor, it may be,
     * comes to it.
     */
    private suspend fun dead(mine: Session): Answer<Unit, MicrophoneRefusal> {
        madeAnew = !madeAnew
        if (madeAnew) cut(mine) else closeNow(mine)
        return Answer.Failed(Cause.Lost)
    }

    /**
     * Called with the lock held: the connection is gone, or is not what the library says it is. It is let go of at
     * once, while nothing is being agreed on it, and the phone is on its way back into the room.
     */
    private suspend fun cut(mine: Session) {
        val last = now() ?: return
        val wasSending = isSending(mine)
        shut(mine)
        // Whoever spoke may go on with the screen off. As whom a listener is held does not change.
        if (wasSending) {
            keepTheHold(isAway = true)
            hold.hold(Held.SpeakerAway)
        }
        val asItWas = last.copy(speaking = emptySet(), microphoneOpen = false)
        end(VoiceState.Reconnecting(mine.room, asItWas), keepHold = true)
    }

    /**
     * Called with the lock held, whenever the microphone opened or closed: what leaves the phone is counted from the
     * first one on, for as long as it is in this room. Whoever only listens has nothing to count.
     */
    private fun count(mine: Session) {
        mine.turned = true
        if (mine.counting != null) return
        mine.counting = scope.launch {
            var before = mine.engine.sent()
            while (true) {
                delay(COUNTED_EVERY)
                val now = mine.engine.sent()
                lock.withLock { counted(mine, ways(before, now)) }
                before = now
            }
        }
    }

    /** On how many ways sound left the phone between two counts, or null where one of them was not to be had. */
    private fun ways(before: Map<String, Long>?, now: Map<String, Long>?): Int? =
        if (before == null || now == null) null else now.count { (way, sent) -> sent > (before[way] ?: 0L) }

    /**
     * Called with the lock held, after each count: what leaves, on [ways] of them, held against what is said: one while
     * the microphone is open, and otherwise none.
     */
    private suspend fun counted(mine: Session, ways: Int?) {
        val now = (said.value as? VoiceState.In)?.now?.takeIf { session === mine } ?: return
        // Of a time in which it was both, or was opening, a count tells nothing.
        val tells = !mine.turned && !mine.opening
        mine.turned = false
        val doubt = if (tells) doubt(now.microphoneOpen, ways) else null
        mine.doubted = if (doubt != null) mine.doubted + 1 else 0
        if (doubt != null && mine.doubted >= COUNTS) {
            mine.engine.doubted(doubt)
            cut(mine)
        }
    }

    /** What sound that leaves on so many [ways] says against a microphone that is said to be open, or closed. */
    private fun doubt(isOpen: Boolean, ways: Int?): Doubt? = when {
        // One that is closed was shut on the phone itself: where it cannot be counted, it is looked at again.
        ways == null -> if (isOpen) Doubt.NotCounted else null
        !isOpen -> if (ways > 0) Doubt.LeavesWhileClosed else null
        ways == 0 -> Doubt.NothingLeaves
        else -> if (ways > 1) Doubt.MoreThanOne else null
    }

    /** Why a microphone cannot open outside a room: a connection that dropped, or a request nobody should send. */
    private fun notIn(): Cause = if (said.value is VoiceState.Reconnecting) Cause.Lost else Cause.Unexpected

    override suspend fun closeMicrophone() {
        lock.withLock { session?.let { closeNow(it) } }
    }

    /**
     * Called with the lock held: from here on nothing of the person leaves, and what is opening is not let through.
     * What is said of it is said after this.
     */
    private suspend fun shut(mine: Session) {
        mine.opening = false
        mine.engine.closeMicrophone()
    }

    /** Called with the lock held: the microphone is closed, and that is said with [besides]. */
    private suspend fun closeNow(mine: Session, besides: (InVoice) -> InVoice = { it }) {
        val wasSending = isSending(mine)
        shut(mine)
        if (session !== mine) return
        change { besides(it).copy(microphoneOpen = false) }
        val now = now()
        if (now == null || !wasSending) return
        // It may open again in a moment, as after a cut; not one whose leave was taken.
        if (now.hasLeave) keepTheHold(isAway = true) else isAway = false
        hold.hold(if (isAway) Held.SpeakerAway else Held.Listener)
        count(mine)
    }

    /**
     * Called with the lock held: whoever may come back in, or speak again, in a moment, perhaps with the screen off,
     * finds the sound held still: what is let go could not be taken again. With [isAway] it is held as a speaker's,
     * whose microphone is shut. After [rejoinWithin] it is a listener's, or nobody's if the phone is neither in a room
     * nor on its way back into one.
     */
    private fun keepTheHold(isAway: Boolean) {
        this.isAway = isAway
        waiting?.cancel()
        waiting = scope.launch {
            delay(rejoinWithin)
            lock.withLock {
                waiting = null
                val wasAway = this@RoomVoice.isAway
                this@RoomVoice.isAway = false
                val isOut = session == null && said.value !is VoiceState.Reconnecting
                if (isOut) hold.release() else if (wasAway) hold.hold(Held.Listener)
            }
        }
    }

    override suspend fun leave() {
        lock.withLock { end(VoiceState.Left) }
    }

    /** What the voice library said, for the room this phone is in. A word of a room already left is nothing. */
    private suspend fun on(mine: Session, event: EngineEvent) = lock.withLock {
        when {
            session !== mine -> Unit
            // Before the joining is answered only an end is acted on; the rest waits for the room it is about.
            !mine.isIn && event !is EngineEvent.Ended -> mine.early += event
            else -> take(mine, event)
        }
    }

    /** Called with the lock held, for the room this phone is in. */
    @Suppress("CyclomaticComplexMethod") // one line for each of the library's words: the list is the point
    private suspend fun take(mine: Session, event: EngineEvent) {
        when (event) {
            is EngineEvent.Speaking -> change { it.copy(speaking = event.who.mapTo(mutableSetOf(), ::VoiceName)) }
            is EngineEvent.Word -> change { it.copy(number = higher(it.number, event.word)) }
            is EngineEvent.Heard -> change { it.copy(heard = later(it.heard, event.word)) }
            // Leave taken from an open microphone: the server has stopped taking it; the phone lets it go.
            is EngineEvent.Leave -> if (!event.has && isSending(mine)) {
                closeNow(mine) { it.copy(hasLeave = false) }
            } else {
                change { it.copy(hasLeave = event.has) }
            }
            EngineEvent.MicrophoneClosed -> if (isSending(mine)) closeNow(mine)
            // Sent though nobody asked for it, or after it was closed: a microphone never opens by itself.
            EngineEvent.MicrophoneSent -> if (!isSending(mine)) {
                mine.engine.closeMicrophone()
                count(mine)
            }
            EngineEvent.Cut -> cut(mine)
            is EngineEvent.Ended -> ended(mine, event.how)
        }
    }

    /** This phone's microphone is open, or opening. */
    private fun isSending(mine: Session): Boolean = mine.opening || now()?.microphoneOpen == true

    private suspend fun ended(mine: Session, how: RoomEnd) {
        when (how) {
            RoomEnd.ByUs -> Unit
            RoomEnd.Removed -> {
                // The service took the microphone back: what is held for them is a listener's place.
                isAway = false
                sentOut(mine)
            }
            RoomEnd.RoomClosed -> end(VoiceState.Out(mine.room, SentOut.Closed))
            RoomEnd.Elsewhere -> end(VoiceState.Out(mine.room, SentOut.Elsewhere))
            RoomEnd.ServerStopped -> if (mine.isIn) cut(mine) else failed(mine, Cause.Service)
            RoomEnd.Lost ->
                if (mine.isIn) cut(mine) else failed(mine, if (phone.connected()) Cause.Lost else Cause.Offline)
        }
    }

    /**
     * The service removed this person. That is how it takes the microphone back for good (ADR 0058): the person
     * asks for a fresh pass and comes back in as a listener, perhaps with the screen off, where a hold let go
     * cannot be taken again. So the hold is kept, as a listener's, for [rejoinWithin]; a person who is not let
     * back in is held no longer than that.
     */
    private fun sentOut(mine: Session) {
        val isHeld = hold.hold(if (isAway) Held.SpeakerAway else Held.Listener)
        end(VoiceState.Out(mine.room, SentOut.Removed), keepHold = isHeld)
        if (isHeld) keepTheHold(isAway)
    }

    /**
     * Called with the lock held: ends whatever room the phone is in or joining, and says [then]. The hold is let
     * go unless [keepHold], and a hold kept for a removed person is let go with it.
     */
    private fun end(then: VoiceState, keepHold: Boolean = false) {
        sounding.value = null
        session?.let { was ->
            was.following?.cancel()
            was.counting?.cancel()
            was.engine.close()
        }
        session = null
        if (!keepHold) {
            waiting?.cancel()
            waiting = null
            isAway = false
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

        /** Often enough that little is said to nobody; and one count alone may have fallen between two states. */
        private val COUNTED_EVERY = 500.milliseconds
        private const val COUNTS = 2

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

        /**
         * What was heard is taken by the number it was said with, for the same reason: the voice server hands the
         * reciter's phone what he carries, and an old word can come back into the room with him.
         */
        internal fun later(held: PlaceHeard?, word: String): PlaceHeard? {
            val arrived = placeHeardFrom(word) ?: return held
            return if (held == null || arrived.said > held.said) arrived else held
        }
    }
}
