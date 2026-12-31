package app.albayt.core.domain

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.realtime.VoiceName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

/** The sound of a live on this phone, as a live's pages need to know it. */
sealed interface SoundState {
    /** This build has no sound for a live: the page says so in one line, and is whole without it. */
    data object NotBuilt : SoundState

    /**
     * There is a sound, and this phone is not in it: nobody asked for it, it was left, or the rules gave no pass
     * for a reason the live's own state says (the live is over, the person was removed).
     */
    data object Off : SoundState

    /** The sound is being joined. */
    data object Joining : SoundState

    /**
     * The live is heard.
     *
     * - [maySpeak]: the voice server lets this phone send its microphone now. The service gives and takes it; the
     *   app only shows it. Taken, an open microphone closes by itself.
     * - [microphoneOpen]: this phone's microphone is open and sent: true exactly while what it gives leaves the phone.
     *   Never true without [maySpeak].
     * - [returning]: the connection to the voice server dropped and the phone tries again by itself. Nothing is
     *   heard or sent until it is back, and the microphone closed with it; [maySpeak] is as it last was.
     */
    data class On(
        val maySpeak: Boolean = false,
        val microphoneOpen: Boolean = false,
        val returning: Boolean = false,
    ) : SoundState {
        /** What this phone's microphone gives is on its way to whoever listens. */
        val isSent: Boolean get() = microphoneOpen && !returning
    }

    /**
     * The voice server is on the phone's own network, and the person has not let the app reach devices there
     * (Android 17 and later ask). Nothing was sent. The page asks, saying why, and joins again.
     */
    data object NeedsLocalNetwork : SoundState

    /** The sound was on and is not, and nothing failed: [why]. Joining again is the way back. */
    data class Stopped(val why: SoundStop) : SoundState

    /** The sound could not be joined, or was lost, and why: said in the cause's own line. */
    data class Failed(val cause: Cause) : SoundState
}

/** Why the sound of a live stopped on this phone with nothing failed and nobody leaving. */
enum class SoundStop {
    /** Another sound of the app began: a recitation, or the radio (ADR 0038, "One sound"). */
    OtherSound,

    /** The same person entered the live's sound on another phone, which took this one's place. */
    OtherPhone,

    /** The voice server closed the live's room. The live's own end is the service's to say, with the live's state. */
    RoomClosed,
}

/** What came of asking for this phone's microphone. */
sealed interface MicrophoneOpening {
    /** It is open and sent, or was already. */
    data object Open : MicrophoneOpening

    /** The voice server does not let this phone speak now. The service decides who may; the app shows it. */
    data object NoLeave : MicrophoneOpening

    /**
     * The phone does not let the app use its microphone: the person has not been asked, or refused. The page asks
     * (`core:platform`, `rememberMicrophonePermission`) and opens it again.
     */
    data object NotAllowedByPhone : MicrophoneOpening

    /** It could not be opened, and why. Outside a live's sound the cause is "unexpected": no page asks there. */
    data class Failed(val cause: Cause) : MicrophoneOpening
}

/**
 * The sound of the live a page is in: the one small thing a live's pages (the listener's, the reciter's) ask of
 * whatever plays a live (docs/specs/screens/live.md, "The sound of a live"). A page tells it when the phone is in a
 * live and when it has left, and shows what it says of itself; it never learns what is behind it.
 *
 * The design draws no control of the sound on the listener's page: «اكتم الصوت» and «غادر» are the notification's
 * (L7), and a speaker's microphone comes with the hand (L4c). So this has no pause of the listener's own.
 *
 * Bound to [NoLiveSound] in a build with no voice: the page is then whole and honest without a sound.
 *
 * It is asked from the main thread, as a page's ViewModel asks. Nothing of it throws: [state] and the answers say.
 */
interface LiveSound {
    val state: StateFlow<SoundState>

    /**
     * The live whose sound was asked for last, from [join] until it is left ([leave]): [state] is about this live.
     * Null when none was, or once it was left.
     */
    val live: LiveId?

    /** Whether the voice server is on the phone's own network, which Android 17 and later ask the person about. */
    val onThisNetwork: Boolean

    /**
     * How loud the voices of the live are now, as they were measured (docs/specs/realtime.md, "How loud each voice
     * is"): what moves the ring and the bars of whoever speaks, and what shows a person that their own voice goes out.
     * It changes at most twenty-five times a second; the pieces that draw it smooth it themselves. It is measured
     * only while it is collected: a page collects it while it is on screen, and draws it where it is read.
     */
    val levels: Flow<SoundLevels>

    /**
     * How loud this phone's microphone is **before the live,** from 0 to 1, as it was measured: what his check draws,
     * so that he sees that it hears him. Nothing is sent and nothing is kept. The microphone is open only while this
     * is collected and only while the phone is in no live's sound: the check collects it while it is in front. Null
     * where there is nothing to draw (the phone does not allow it, or something else has the microphone).
     */
    val microphoneBefore: Flow<Float?>

    /**
     * The phone is in [live]: its sound is joined, if this build has one. It returns once the phone is in the sound,
     * or once [state] says why it is not; the sound is then followed until [leave], also after whoever asked is
     * gone. Whatever else the app plays is stopped. Asked again it joins anew, which is how a failure, a stop and
     * a phone's leave just given are gone on from.
     */
    suspend fun join(live: LiveId)

    /**
     * [live] was left: its sound is left with it. The sound of another live is not touched, so a page that closes late
     * takes nothing from whatever came after it. Safe to ask twice, and when nothing was joined.
     */
    fun leave(live: LiveId)

    /**
     * Opens this phone's microphone and sends it, where the voice server lets this phone speak ([SoundState.On]'s
     * `maySpeak`). The phone's own leave is asked for by the page, not here. By the time it is answered, [state] says
     * what came of it.
     */
    suspend fun openMicrophone(): MicrophoneOpening

    /**
     * Closes this phone's microphone, also one that is still opening: nothing is sent, and the phone's microphone is
     * let go. Safe to ask twice. By the time this returns, [state] says that it is closed.
     */
    suspend fun closeMicrophone()
}

/**
 * How loud the voices of a live are, each from 0, which is silence, to 1. [own] is this phone's microphone as it is
 * sent: 0 while it is closed, muted, without leave or not taken by the voice server. [voices] is everyone's, this
 * phone's among them, by the names the room has for them; one that is not there is silent.
 */
data class SoundLevels(val own: Float = 0f, val voices: Map<VoiceName, Float> = emptyMap())

/** No sound: what a build with no voice behind it is bound to. It says so, and does nothing. */
object NoLiveSound : LiveSound {
    override val state: StateFlow<SoundState> = MutableStateFlow(SoundState.NotBuilt)
    override val live: LiveId? = null
    override val onThisNetwork: Boolean = false
    override val levels: Flow<SoundLevels> = flowOf(SoundLevels())
    override val microphoneBefore: Flow<Float?> = flowOf(null)
    override suspend fun join(live: LiveId) = Unit
    override fun leave(live: LiveId) = Unit

    /** Nothing in such a build offers a microphone, so a request that arrives all the same is a fault of the app. */
    override suspend fun openMicrophone(): MicrophoneOpening = MicrophoneOpening.Failed(Cause.Unexpected)
    override suspend fun closeMicrophone() = Unit
}
