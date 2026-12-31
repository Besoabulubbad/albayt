package app.albayt.core.voice

import android.content.Context
import android.util.Log
import app.albayt.core.common.Connections
import app.albayt.core.live.PlaceWord
import app.albayt.core.realtime.LEVELS_EVERY
import io.livekit.android.LiveKit
import io.livekit.android.events.DisconnectReason
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.RoomException
import io.livekit.android.room.participant.LocalParticipant
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.participant.ParticipantPermission
import io.livekit.android.room.track.AudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.TrackPublication
import io.livekit.android.util.flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import livekit.org.webrtc.RTCStatsCollectorCallback
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * One phone in one room, by LiveKit's Android library (ADR 0058): the only file of the app that drives it. It
 * turns the library's words into the few the voice's rules know ([VoiceEngine]) and decides nothing. The pass is
 * handed to the library and written nowhere; the library's own log is off, as it is by default.
 */
internal class LiveKitEngine(private val context: Context) : VoiceEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val said = Channel<EngineEvent>(Channel.UNLIMITED)
    override val events: Flow<EngineEvent> = said.receiveAsFlow()

    /** The library's room. Read by this module's own trial on a device, to measure the sound itself. */
    internal val room: Room = LiveKit.create(
        appContext = context.applicationContext,
        options = VoiceSettings.room(),
        overrides = VoiceSettings.overrides(),
    )

    @Volatile
    private var inRoom = false

    @Volatile
    private var closed = false

    /** This phone's microphone, while the server has it; null while it is closed. */
    @Volatile
    private var own: Track? = null

    override suspend fun join(address: VoiceAddress, word: String): JoinResult {
        // Listening begins before the room is asked for, so that nothing it says on the way in is missed.
        scope.launch(start = CoroutineStart.UNDISPATCHED) { room.events.collect { on(it) } }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { followTheLeave() }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { followThePlace() }
        return try {
            room.connect(url = address.url, token = word, options = VoiceSettings.entering(address))
            inRoom = true
            watchTheWays()
            JoinResult.In(
                Joined(
                    self = room.localParticipant.identity?.value.orEmpty(),
                    hasLeave = maySend(room.localParticipant.permissions),
                    word = room.metadata,
                    speaking = names(room.activeSpeakers),
                ),
            )
        } catch (cancelled: CancellationException) {
            // The caller's own cancelling is thrown on. Any other is the library's: it was closed, or gave up.
            currentCoroutineContext().ensureActive()
            notIn(NotJoined.Unreachable, cancelled, status = null)
        } catch (refused: RoomException.ConnectException) {
            notIn(notJoined(refused.statusCode), refused, refused.statusCode)
        } catch (@Suppress("TooGenericExceptionCaught") other: Exception) {
            // Whatever else the library throws while joining.
            notIn(NotJoined.Unknown, other, status = null)
        }
    }

    /**
     * The phone's leave to send, followed by its value and not by the library's event. The library drops that event
     * until the room is connected (`Room.emitWhenConnected`, 2.32.0), and answers a joining before it is: a leave given
     * in between, as to a person let speak the moment they are back in the room, would be lost for good.
     */
    private suspend fun followTheLeave() = room.localParticipant::permissions.flow.filterNotNull().collect {
        said.trySend(EngineEvent.Leave(maySend(it)))
    }

    /**
     * The ayah that was heard, which the reciter carries in the room, himself or as this phone sees him
     * (docs/specs/realtime.md, "The wheel that follows him"). Followed by its value, as the leave is and for the same
     * reason: a phone that comes in is told at once what stands, and the library drops the event of it. Nobody else
     * carries the word, and none who does could have written it: only the voice server's key can.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun followThePlace() = room::remoteParticipants.flow
        .map { others -> others.values + room.localParticipant }
        .flatMapLatest { people -> people.map { person -> person::attributes.flow }.merge() }
        .mapNotNull { carried -> carried[PlaceWord.HEARD] }
        .distinctUntilChanged()
        .collect { said.trySend(EngineEvent.Heard(it)) }

    /**
     * A joining that did not get in, said in the phone's own log by its kind: the error's class and the server's
     * status. Never the error's own words, which may hold the address, and never the pass.
     */
    private fun notIn(why: NotJoined, thrown: Exception, status: Int?): JoinResult {
        val kind = if (closed) NotJoined.Closed else why
        Log.i(TAG, "voice: not joined: $kind (${thrown.javaClass.simpleName}, status $status)")
        return JoinResult.Not(kind)
    }

    @Suppress("CyclomaticComplexMethod") // one line for each of the library's words: the list is the point
    private fun on(event: RoomEvent) {
        when (event) {
            is RoomEvent.ActiveSpeakersChanged -> said.trySend(EngineEvent.Speaking(names(event.speakers)))
            is RoomEvent.RoomMetadataChanged -> said.trySend(EngineEvent.Word(event.newMetadata))
            // This phone never mutes its own microphone, it stops sending it; so a mute is always from outside. And
            // one it has closed itself is not its own any more when the library says so.
            is RoomEvent.TrackMuted -> if (isOwnNow(event.participant, event.publication)) {
                said.trySend(EngineEvent.MicrophoneClosed)
            }
            is RoomEvent.TrackUnpublished -> if (isOwnNow(event.participant, event.publication)) {
                said.trySend(EngineEvent.MicrophoneClosed)
            }
            is RoomEvent.TrackPublished -> if (ownMicrophone(event.participant, event.publication)) {
                said.trySend(EngineEvent.MicrophoneSent)
            }
            // It has given the connection up and would make another by itself.
            is RoomEvent.Reconnecting -> {
                Log.i(TAG, "voice: the library gives the connection up")
                said.trySend(EngineEvent.Cut)
            }
            // A joining that failed is answered by the joining itself.
            is RoomEvent.Disconnected -> if (inRoom) {
                Log.i(TAG, "voice: the room ended: ${event.reason}")
                said.trySend(EngineEvent.Ended(roomEnd(event.reason)))
            }
            else -> Unit
        }
    }

    /**
     * The library checks the phone's leave before it asks the server, and the voice's rules check it before the
     * library is asked at all; what the server answers to an app that asks anyway is tried from outside
     * (tooling/voice-trial/voice.test.ts).
     *
     * It is open once something of it leaves the phone, and not when the library says so. Once in some hundred returns
     * to a room the library's connection was half made: an offer of its own was never answered, and what was published
     * after it waited behind that answer for ever, called published (27 December 2026, 2.32.0). A server that does not
     * answer in time to what is published is the same dead connection.
     *
     * What leaves until then is silence: WebRTC sends a track that is not enabled, and nothing of the microphone in it.
     */
    override suspend fun openMicrophone(): MicrophoneSending {
        // One at most is ever sent.
        closeMicrophone()
        val before = sent().orEmpty()
        val leaves = when (publish()) {
            false -> false
            null -> null
            true -> withTimeoutOrNull(LEAVES_WITHIN) {
                while (isOwn(microphone()) && sent().orEmpty().none { (way, sent) -> sent > (before[way] ?: 0L) }) {
                    delay(LEAVES_LOOK)
                }
                isOwn(microphone())
            }
        }
        return when (leaves) {
            true -> MicrophoneSending.Sent
            // Not taken by the server, or closed since.
            false -> MicrophoneSending.NotTaken
            null -> {
                Log.i(TAG, "voice: nothing leaves this phone: the connection is dead")
                MicrophoneSending.NothingLeaves
            }
        }
    }

    override fun letThrough() {
        own?.enabled = true
    }

    /**
     * Sends the microphone as a track of its own, and whether the server took it; null when it did not answer in time.
     *
     * **Never the library's own track** (`setMicrophoneEnabled`), which is one and the same each time and is sent under
     * one name. A server that has not seen the last one end keeps a new request by that name until it does. A cut
     * swallows that word: so each opening after it was answered only by the end of the one before, and the reciter was
     * heard for the twenty seconds the library waits, and silenced, however often he tried (28 December 2026, 2.32.0).
     */
    private suspend fun publish(): Boolean? {
        if (closed) return false
        val track = room.localParticipant.createAudioTrack()
        track.enabled = false
        var taken: Boolean? = false
        try {
            taken = withTimeoutOrNull(TAKEN_WITHIN) { room.localParticipant.publishAudioTrack(track) }
            if (taken == true) own = track
        } catch (cancelled: CancellationException) {
            // The caller's own cancelling is thrown on. Any other is the library's: it was closed, or gave up.
            currentCoroutineContext().ensureActive()
            Log.i(TAG, "voice: a microphone was not taken (${cancelled.javaClass.simpleName})")
        } catch (@Suppress("TooGenericExceptionCaught") other: Exception) {
            Log.i(TAG, "voice: a microphone was not taken (${other.javaClass.simpleName})")
        } finally {
            if (taken != true) letGo(track)
        }
        if (taken == null) Log.i(TAG, "voice: the server did not answer in time to a microphone")
        return taken
    }

    /**
     * While the phone is in the room, whether anything still comes from the server ([Ways]): a connection that is gone
     * is said long before the library gives it up, and one the library resumes by itself is said by nobody else.
     */
    private fun watchTheWays() {
        scope.launch {
            val ways = Ways()
            val began = TimeSource.Monotonic.markNow()
            while (true) {
                val hearing = received(room::getSubscriberRTCStats, ServerIsThere.ByWhatItHears)
                val speaking = if (own == null) {
                    null
                } else {
                    received(room::getPublisherRTCStats, ServerIsThere.ByWhatItAnswers)
                }
                if (ways.areLost(hearing, speaking, began.elapsedNow(), Connections.none(context))) break
                delay(if (ways.isQuiet) Reach.LOOKS_AGAIN_AFTER else Reach.LOOKS_EVERY)
            }
            Log.i(TAG, "voice: the server is not heard any more")
            said.trySend(EngineEvent.Cut)
        }
    }

    /**
     * How much has come from the server on one [way], [by] what says that it is there. Null when the library did not
     * say in time.
     */
    private suspend fun received(way: (RTCStatsCollectorCallback) -> Unit, by: ServerIsThere): Long? =
        counted(way, "candidate-pair", by.counts)?.values?.sum()

    override suspend fun sent(): Map<String, Long>? =
        if (closed) null else counted(room::getPublisherRTCStats, "outbound-rtp", listOf("packetsSent"))

    override fun doubted(why: Doubt) {
        Log.i(TAG, "voice: the count does not bear out what is said of the microphone: $why")
    }

    /**
     * WebRTC's own counts of a [type] of thing on one [way], by its id, each the sum of [what]; null when not said in
     * time.
     */
    private suspend fun counted(
        way: (RTCStatsCollectorCallback) -> Unit,
        type: String,
        what: List<String>,
    ): Map<String, Long>? =
        withTimeoutOrNull(Reach.LOOKS_EVERY) {
            suspendCancellableCoroutine { waiting ->
                way(
                    RTCStatsCollectorCallback { report ->
                        val of = report.statsMap.values.filter { it.type == type }
                        waiting.resume(
                            of.associate { one ->
                                one.id to what.sumOf { (one.members[it] as? Number)?.toLong() ?: 0L }
                            },
                        )
                    },
                )
            }
        }

    /**
     * Not a mute, which would leave the phone's microphone running: the track is taken back, stopped, and let go of, so
     * that the library has nothing it could send again by itself (`LocalParticipant.republishTracks`, 2.32.0). One it
     * sent all the same the voice's rules take back ([EngineEvent.MicrophoneSent]).
     */
    override suspend fun closeMicrophone() {
        val track = own
        // First of all, and by the phone alone: from here on nothing of the person leaves it.
        track?.enabled = false
        own = null
        if (closed) return
        microphone()?.track?.let { room.localParticipant.unpublishTrack(it) }
        track?.let(::letGo)
    }

    /** A track of ours that is not sent, or not any more: stopped, and never to be used again. */
    private fun letGo(track: Track) {
        track.stop()
        track.dispose()
    }

    private fun microphone(): TrackPublication? =
        room.localParticipant.getTrackPublication(Track.Source.MICROPHONE)

    /**
     * Read from the sounds themselves and not from the server's word of who speaks, which comes every four tenths of
     * a second: each voice's samples as this phone is about to play them, and its own microphone's as the phone
     * gives them. Whoever has a sound now is looked up at each step, so nobody who comes or goes is missed.
     */
    override val levels: Flow<Map<String, Float>> = flow {
        val meters = HashMap<AudioTrack, LoudnessMeter>()
        try {
            while (true) {
                val sounds = if (closed) emptyMap() else sounds()
                (meters.keys - sounds.values.toSet()).forEach { gone -> meters.remove(gone)?.let { gone.leave(it) } }
                sounds.values.forEach { track -> meters.getOrPut(track) { LoudnessMeter().also(track::addSink) } }
                emit(sounds.mapValues { (_, track) -> meters.getValue(track).take() })
                delay(LEVELS_EVERY)
            }
        } finally {
            meters.forEach { (track, meter) -> track.leave(meter) }
        }
    }.flowOn(Dispatchers.Default)

    /** Whose sound there is now: everyone's that arrives, and this phone's own while its microphone is sent. */
    private fun sounds(): Map<String, AudioTrack> = buildMap {
        (room.remoteParticipants.values + room.localParticipant).forEach { person ->
            val microphone = person.getTrackPublication(Track.Source.MICROPHONE)?.takeIf { !it.muted }
            val name = person.identity?.value
            (microphone?.track as? AudioTrack)?.let { track -> if (name != null) put(name, track) }
        }
    }

    /** A sound the library has let go of already has no meter to give back. */
    private fun AudioTrack.leave(meter: LoudnessMeter) {
        try {
            removeSink(meter)
        } catch (expected: IllegalStateException) {
            Log.d(TAG, "voice: a sound was gone before its meter (${expected.javaClass.simpleName})")
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        own?.enabled = false
        room.disconnect()
        room.release()
        scope.cancel()
        said.close()
    }

    private fun ownMicrophone(who: Participant, what: TrackPublication): Boolean =
        who is LocalParticipant && what.source == Track.Source.MICROPHONE

    private fun isOwnNow(who: Participant, what: TrackPublication): Boolean = ownMicrophone(who, what) && isOwn(what)

    /** What the library publishes, or did a moment ago, is the microphone this phone has open now. */
    private fun isOwn(what: TrackPublication?): Boolean = own.let { it != null && it === what?.track }

    private fun names(people: List<Participant>): Set<String> =
        people.mapNotNullTo(mutableSetOf()) { it.identity?.value }

    internal companion object {
        private const val TAG = "albayt"

        /** A connection that is whole sends its first packet some two tenths of a second after it is asked to. */
        private val LEAVES_WITHIN = 4.seconds
        private val LEAVES_LOOK = 50.milliseconds

        /** The server answers within two or three times the way there and back. The library waits twenty seconds. */
        private val TAKEN_WITHIN = 4.seconds
        private const val UNAUTHORIZED = 401
        private const val FORBIDDEN = 403
        private const val NOT_FOUND = 404
        private const val SERVER_ERRORS = 500

        /** Whether the voice server lets a phone with these permissions send its microphone (the library's rule). */
        fun maySend(permissions: ParticipantPermission?): Boolean = permissions != null &&
            permissions.canPublish &&
            (permissions.canPublishSources.isEmpty() || Track.Source.MICROPHONE in permissions.canPublishSources)

        /** The voice server's answer to a joining it refused, by its status; none is no answer at all. */
        fun notJoined(status: Int?): NotJoined = when {
            status == null -> NotJoined.Unreachable
            status == UNAUTHORIZED || status == FORBIDDEN -> NotJoined.PassRefused
            status == NOT_FOUND -> NotJoined.NoSuchRoom
            status >= SERVER_ERRORS -> NotJoined.Unreachable
            else -> NotJoined.Unknown
        }

        /** How a room ended, from the library's reason. It has no `else`: a new reason does not compile unread. */
        fun roomEnd(reason: DisconnectReason): RoomEnd = when (reason) {
            DisconnectReason.CLIENT_INITIATED -> RoomEnd.ByUs
            DisconnectReason.PARTICIPANT_REMOVED -> RoomEnd.Removed
            DisconnectReason.ROOM_DELETED, DisconnectReason.ROOM_CLOSED -> RoomEnd.RoomClosed
            DisconnectReason.DUPLICATE_IDENTITY -> RoomEnd.Elsewhere
            DisconnectReason.SERVER_SHUTDOWN -> RoomEnd.ServerStopped
            DisconnectReason.UNKNOWN_REASON,
            DisconnectReason.STATE_MISMATCH,
            DisconnectReason.JOIN_FAILURE,
            DisconnectReason.MIGRATION,
            DisconnectReason.SIGNAL_CLOSE,
            DisconnectReason.USER_UNAVAILABLE,
            DisconnectReason.USER_REJECTED,
            DisconnectReason.SIP_TRUNK_FAILURE,
            DisconnectReason.CONNECTION_TIMEOUT,
            DisconnectReason.MEDIA_FAILURE,
            -> RoomEnd.Lost
        }
    }
}
