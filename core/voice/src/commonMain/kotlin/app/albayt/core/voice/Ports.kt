package app.albayt.core.voice

import kotlinx.coroutines.flow.Flow

/**
 * The three narrow things the voice stands on ([VoiceEngine], [VoiceHold], [VoicePhone]), each answered by a
 * platform (docs/specs/realtime.md, "The voice"). The rules in [RoomVoice] name these and no library, so they are
 * the same on Android and on the iPhone, and are tested with none.
 */

/** A room as the phone found it on joining. Names are the room's own (ADR 0058). */
data class Joined(
    val self: String,
    val hasLeave: Boolean,
    /** The room's word as the voice server holds it, or null. */
    val word: String?,
    val speaking: Set<String>,
)

/** Why the voice library did not get the phone into the room. A kind, never the library's own words. */
enum class NotJoined {
    /** The voice server refused the pass: past its time, taken back, or not its own. */
    PassRefused,

    /** The voice server knows no such room: the service makes a room, and unmakes it. */
    NoSuchRoom,

    /** No answer came from the voice server, or the connection could not be made. */
    Unreachable,

    /** The library was closed while it was joining. */
    Closed,

    /** Anything the library said that this code does not know. */
    Unknown,
}

/** What a joining came to. */
sealed interface JoinResult {
    data class In(val joined: Joined) : JoinResult
    data class Not(val why: NotJoined) : JoinResult
}

/** How a room ended for this phone, as the voice library said it. */
enum class RoomEnd {
    /** The phone left by itself. */
    ByUs,
    Removed,
    RoomClosed,
    Elsewhere,

    /** The voice server stopped. */
    ServerStopped,

    /** The connection was lost and the library stopped trying. */
    Lost,
}

/** What the voice library says while the phone is in a room. */
sealed interface EngineEvent {
    /** Who the voice server says is speaking now. */
    data class Speaking(val who: Set<String>) : EngineEvent

    /** The voice server gave or took this phone's leave to send its microphone. */
    data class Leave(val has: Boolean) : EngineEvent

    /** The room's word changed. */
    data class Word(val word: String?) : EngineEvent

    /** What a person in the room carries of the ayah that was heard: its [word], as it was written on them. */
    data class Heard(val word: String) : EngineEvent

    /**
     * This phone's microphone is no longer sent: it was closed from outside (a moderator's mute, or the server
     * taking the track), or by the phone itself.
     */
    data object MicrophoneClosed : EngineEvent

    /** This phone's microphone is sent now: opened as it was asked, or sent by the library itself. */
    data object MicrophoneSent : EngineEvent

    /**
     * The connection is gone: the library says so, or nothing has come back on it for a while. It is the last word of
     * this connection. What the library would do to take it up again is not waited for ([RoomVoice]).
     */
    data object Cut : EngineEvent
    data class Ended(val how: RoomEnd) : EngineEvent
}

/** What came of asking the library to send the microphone. */
enum class MicrophoneSending {
    /** It is on its way to the server: silence leaves the phone, until it is let through. */
    Sent,

    /** The library or the server did not take it. */
    NotTaken,

    /** Both took it, and nothing leaves the phone: the connection is dead, and says nothing of it. */
    NothingLeaves,
}

/** What the count of what leaves the phone says against what the person is told of their microphone. */
enum class Doubt {
    /** It is said to be open, and what leaves could not be counted. */
    NotCounted,

    /** It is said to be open, and nothing leaves. */
    NothingLeaves,

    /** It is said to be open, and more than one is sent. */
    MoreThanOne,

    /** It is said to be closed, and something leaves. */
    LeavesWhileClosed,
}

/**
 * One use of the voice library: one phone in one room. It is made for a joining and closed after it; it decides
 * nothing, keeps no state the rules need, and never writes the pass anywhere.
 */
interface VoiceEngine {
    /** What happens in the room, in order, from before the joining is asked. */
    val events: Flow<EngineEvent>

    /**
     * How loud each voice is now ([Voice.levels][app.albayt.core.realtime.Voice.levels]), by the names of the room:
     * every other one whose sound arrives, and this phone's own while its microphone is sent. Measured while it is
     * collected and at no other time. It does not throw.
     */
    val levels: Flow<Map<String, Float>>

    /** Joins the room [word] is the pass into, at the voice server [address]. It does not throw: it answers. */
    suspend fun join(address: VoiceAddress, word: String): JoinResult

    /**
     * Opens the phone's microphone and sends it, **with nothing of the person on it:** what leaves is silence until
     * [letThrough]. Answers once that leaves the phone, or why nothing does. One microphone at most is ever sent: one
     * that was sent before is closed first.
     */
    suspend fun openMicrophone(): MicrophoneSending

    /** From now on what the microphone gives is sent. Nothing where none is open. */
    fun letThrough()

    /**
     * Nothing of the person leaves the phone from the moment this is asked, whatever state the connection is in; then
     * the microphone is taken back from the server and the phone's own let go. Safe to ask twice.
     */
    suspend fun closeMicrophone()

    /**
     * How many packets of sound have left this phone so far, on each way it has sent any, by the connection's own
     * count and never by what the library says of itself. Null when it cannot be counted now.
     */
    suspend fun sent(): Map<String, Long>?

    /**
     * This connection is let go of for [why], and not because it dropped. It is written in the phone's own log by its
     * kind alone, so that the one can be told from the other afterwards.
     */
    fun doubted(why: Doubt)

    /** Leaves the room and lets go of everything the library holds. Safe to ask twice. */
    fun close()
}

/** As whose the sound is held while the app is off the screen. */
enum class Held {
    /** A person who listens. */
    Listener,

    /** A person who speaks: their microphone is open. */
    Speaker,

    /**
     * A person whose microphone closed a moment ago, by a cut or by their own hand, and may open again. Nothing of
     * them is sent, and they are told that nothing is; the phone's leave for the microphone is kept, since with the
     * screen off it could not be taken again.
     */
    SpeakerAway,
}

/**
 * What keeps the sound when the app leaves the screen. On Android it is a foreground service the person sees as
 * a notification, of the kind "media playback" for a person who listens, with "microphone" added while this
 * phone's microphone is open (ADR 0058): without the second, the phone cuts the microphone when the screen goes
 * off.
 */
interface VoiceHold {
    /**
     * Holds the sound as [whose]. Asked again when that changes. False when the phone does not allow it: nothing then
     * holds the sound, and the voice says so as its cause.
     */
    fun hold(whose: Held): Boolean

    /** Lets it go. Safe to ask twice. */
    fun release()

    /** Says it when the person swiped the app away while the sound was held here. */
    val swipedAway: Flow<Unit>
}

/** What only the phone knows, asked each time it matters. */
interface VoicePhone {
    /** Whether the phone has a connection now. */
    suspend fun connected(): Boolean

    /** Whether the person lets the app use the microphone. */
    fun microphoneAllowed(): Boolean

    /**
     * The phone's microphone listened to on the phone alone, with no library: how loud it is
     * ([app.albayt.core.realtime.loudnessOf]) each [app.albayt.core.realtime.LEVELS_EVERY]. It is open while this is
     * collected and let go before the collecting ends; nothing of the sound is kept. It ends by itself when the
     * microphone cannot be opened or is taken away, and does not throw.
     */
    fun microphone(): Flow<Float>

    /**
     * Whether the person lets the app reach devices on the phone's own network. It is asked only for a voice server
     * that is there (ADR 0059); a phone that never asks its person such a thing answers yes.
     */
    fun localNetworkAllowed(): Boolean
}
