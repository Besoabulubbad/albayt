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

    /**
     * This phone's microphone is no longer sent: it was closed from outside (a moderator's mute, or the server
     * taking the track), or by the phone itself.
     */
    data object MicrophoneClosed : EngineEvent

    /**
     * This phone's microphone is sent now: opened as it was asked, or sent again by the library itself, which does so
     * with what was sent before it made a dropped connection anew.
     */
    data object MicrophoneSent : EngineEvent
    data object Reconnecting : EngineEvent
    data object Reconnected : EngineEvent
    data class Ended(val how: RoomEnd) : EngineEvent
}

/** What came of asking the library to send the microphone. */
enum class MicrophoneSending {
    /** Its sound leaves the phone. */
    Sent,

    /** The library or the server did not take it. */
    NotTaken,

    /** Both took it, and nothing leaves the phone: the connection is dead, and says nothing of it. */
    NothingLeaves,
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

    /** Opens the phone's microphone and sends it. Answers once its sound leaves the phone, or why none does. */
    suspend fun openMicrophone(): MicrophoneSending

    /** Stops sending the microphone and lets the phone's microphone go. Safe to ask twice. */
    suspend fun closeMicrophone()

    /** Leaves the room and lets go of everything the library holds. Safe to ask twice. */
    fun close()
}

/**
 * What keeps the sound when the app leaves the screen. On Android it is a foreground service the person sees as
 * a notification, of the kind "media playback" for a person who listens, with "microphone" added while this
 * phone's microphone is open (ADR 0058): without the second, the phone cuts the microphone when the screen goes
 * off.
 */
interface VoiceHold {
    /**
     * Holds the sound, as a listener's or, with [speaks], as a speaker's. Asked again when that changes. False
     * when the phone does not allow it: nothing then holds the sound, and the voice says so as its cause.
     */
    fun hold(speaks: Boolean): Boolean

    /** Lets it go. Safe to ask twice. */
    fun release()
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
