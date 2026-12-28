package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.PlaceHeard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.jvm.JvmInline

/**
 * A person as a room of the voice server names them (ADR 0058): a name made for that room from the room and the
 * account, never the account's own id, and not the same in two rooms. Who that is to the app is the service's to
 * say, with the live's own state; the voice knows the name and nothing else.
 */
@JvmInline
value class VoiceName(val value: String)

/** Why this phone is out of a room that it did not leave by itself. Each is the voice server's own word. */
enum class SentOut {
    /**
     * The service removed this person from the room. It does so to a person it no longer lets in, and also to every
     * person who held the microphone when the recitation goes on (ADR 0058): such a person asks for a new pass and
     * comes back in as a listener.
     */
    Removed,

    /** The room is closed: its live, or its hearing, is over. */
    Closed,

    /** The same person entered the room from another place, which took this one's (one person, one connection). */
    Elsewhere,
}

/** What is so, for this phone, in the room it is in. */
data class InVoice(
    /** This phone's own name in the room. */
    val self: VoiceName,
    /** Who the voice server says is speaking now, by their names in the room; this phone's own among them. */
    val speaking: Set<VoiceName>,
    /** Whether the voice server lets this phone send its microphone now. It is given and taken by the service. */
    val hasLeave: Boolean,
    /**
     * Whether this phone's microphone is open and sent: true exactly while what it gives leaves the phone. That is
     * counted where it leaves, and never taken from the word of a library; where it cannot be counted, the microphone
     * closes. Never true without [hasLeave].
     */
    val microphoneOpen: Boolean,
    /**
     * The number of the live's state as the service last wrote it into the room (the voice server's research,
     * "How the live's state should travel"): a phone that holds a lower number asks the service for its cut. It
     * only ever rises while the phone is in the room; null while the room carries none.
     */
    val number: Long?,
    /**
     * Where the Mac last said that it hears the reciter, if it hears him ([PlaceHeard]; docs/specs/realtime.md, "The
     * wheel that follows him"). He carries it in the room, and it stays here when he goes. What of it is shown is the
     * live's rule, and [SeenLive] has it: a page does not read it here.
     */
    val heard: PlaceHeard? = null,
)

/** How this phone is in the sound of a room. */
sealed interface VoiceState {
    /** In no room: before the first joining, and after leaving. */
    data object Left : VoiceState

    data class Joining(val room: VoiceRoom) : VoiceState

    /** In the room, hearing whoever the voice server lets through. */
    data class In(val room: VoiceRoom, val now: InVoice) : VoiceState

    /**
     * The connection dropped, and the phone is on its way back; [last] is the room as it last was. The way back is a
     * joining like the first, with a fresh pass, by whoever joined ([Voice.join]): the state stays this until one of
     * them is done, or the room is left. The phone's microphone closed with the connection, and coming back opens none.
     */
    data class Reconnecting(val room: VoiceRoom, val last: InVoice) : VoiceState

    /** The voice server let this phone go. Nothing failed: [why] says what the server did. */
    data class Out(val room: VoiceRoom, val why: SentOut) : VoiceState

    /** The room could not be entered, or was lost and the phone stopped trying. Joining again is the way back. */
    data class Failed(val room: VoiceRoom, val cause: Cause) : VoiceState
}

/** Why a joining ended with the phone in no room and nothing failed. */
enum class JoinRefusal {
    /** The voice server did not take the pass: its time passed, or it was taken back. Another is asked for. */
    PassNotTaken,

    /** This phone left, or began joining again, before the joining was done. */
    Left,

    /**
     * The voice server is on the phone's own network (the house's Wi-Fi, ADR 0059), and the person has not let the
     * app reach devices there: Android 17 and later ask. Nothing was sent. A screen asks, saying why in one line,
     * and joins again.
     */
    LocalNetworkNotAllowed,
}

/** Why the microphone did not open and nothing failed. */
enum class MicrophoneRefusal {
    /** The voice server does not let this phone speak now. The server refuses, not the app (ADR 0058). */
    NoLeave,
}

/**
 * The sound of a room of the voice server, from one phone: joining it with a pass from [VoiceDoor], hearing it,
 * and, for a person the server lets speak, sending this phone's microphone. A phone is in one room at a time.
 *
 * It names no library. What plays the sound is bound behind it from the module that holds the voice library
 * (ADR 0058; docs/specs/realtime.md, "The voice"); a build with none is bound to [NoVoice]. The voice server's
 * address is that build's own and is not here, so no screen ever holds it.
 *
 * It decides nothing about who may speak or enter: it asks, and the voice server answers.
 */
interface Voice {
    val state: StateFlow<VoiceState>

    /**
     * Whether the voice server is on the phone's own network (the house's Wi-Fi, ADR 0059), so that the person's
     * leave to reach its devices is needed. A page that will join later asks for it before, where nobody waits.
     */
    val onThisNetwork: Boolean get() = false

    /**
     * How loud each voice in the room is now, by its name there, from 0 (nothing to hear) to 1 (as loud as a voice
     * comes), about every [LEVELS_EVERY]. A voice that is not in the map is not heard at all.
     *
     * - **The others** are measured on the sound this phone plays of them. **This phone's own** ([InVoice.self]) is
     *   measured on its microphone, and is there only while that is sent: nothing of it while the microphone is
     *   closed, muted, without leave or not taken by the server.
     * - **It is measured only while it is collected,** so a room nobody looks at costs nothing. It is no part of
     *   [state], says nothing of who may speak, and is kept nowhere.
     * - **Out of a room, and while the connection is dropped,** it is empty. It never fails.
     *
     * What draws it smooths it for the eye: the design system's own pieces, each by itself.
     */
    val levels: Flow<Map<VoiceName, Float>>

    /**
     * How loud this phone's microphone is **before any room**, from 0 to 1 and as often as [levels]: what a check
     * draws for a person who is about to speak, so that they see that it hears them.
     *
     * - **Nothing is sent and nothing is kept.** The sound is measured on the phone and dropped as it is measured.
     * - **The microphone is open only while this is collected,** and the phone shows its person that it is. It opens
     *   in no room and while none is being joined; a joining that begins closes it, and a room's own microphone
     *   opens only once it is let go.
     * - **Null where there is nothing to draw:** the person does not let the app use the microphone, something else
     *   has it, or this build has no voice. It never fails.
     */
    val microphoneBeforeARoom: Flow<Float?> get() = flowOf(null)

    /**
     * Joins the room [pass] is for, leaving any other first. Done once the phone is in the room; the sound follows
     * by itself. The pass is shown to the voice server and to nothing else, and is never written anywhere. The room the
     * phone is in, or lost a moment ago, is joined on a connection made anew, and what holds the sound with the screen
     * off is not let go of in between.
     */
    suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal>

    /**
     * Opens this phone's microphone and sends it. Refused when the voice server does not let this phone speak;
     * failed with the cause "permission" when the person, or the phone, does not let the app use the microphone.
     */
    suspend fun openMicrophone(): Answer<Unit, MicrophoneRefusal>

    /**
     * Closes this phone's microphone, also one that is still opening: nothing is sent from the moment it is asked, and
     * the phone's microphone is let go.
     */
    suspend fun closeMicrophone()

    /** Leaves the room, if the phone is in one or joining one. */
    suspend fun leave()
}

/**
 * A build with no voice behind it: one that holds no voice library, or was given no address of a voice server.
 * It is in no room and never will be. Nothing in such a build offers a control that joins, so a request that
 * arrives all the same is a fault of the app, and is answered as one, like every request to [NoService].
 */
object NoVoice : Voice {
    override val state: StateFlow<VoiceState> = MutableStateFlow(VoiceState.Left)
    override val levels: Flow<Map<VoiceName, Float>> = flowOf(emptyMap())
    override suspend fun join(pass: VoicePass) = Answer.Failed(Cause.Unexpected)
    override suspend fun openMicrophone() = Answer.Failed(Cause.Unexpected)
    override suspend fun closeMicrophone() = Unit
    override suspend fun leave() = Unit
}

/**
 * Whether a live can be heard on this phone: there is a voice behind the seam, and not [NoVoice]. It is what a page
 * asks before it says that listening comes later.
 */
val Voice.canBeHeard: Boolean get() = this !== NoVoice

/**
 * Whether this build holds a voice library behind [Voice] (ADR 0058). It is what «مصادر النص والصوت» reads: the
 * page names the library and its terms in a build that holds it, and says nothing of it in one that does not
 * ("the app says only what is true of its build"). It is true of the file, whether or not this phone can run the
 * library; a build bound to nothing says [None] ([realtimeModule]).
 */
sealed interface VoiceLibrary {
    val held: Boolean

    /** This build holds no voice library. */
    data object None : VoiceLibrary {
        override val held = false
    }

    /** This build holds one. */
    data object Held : VoiceLibrary {
        override val held = true
    }
}
