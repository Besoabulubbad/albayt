package app.albayt.feature.live

import app.albayt.core.audio.SurahNames
import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.MicrophoneOpening
import app.albayt.core.domain.SoundLevels
import app.albayt.core.domain.SoundState
import app.albayt.core.live.LiveId
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.Session
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The sound of a live as a test says it is: what a page told it ([joined], [left], [asked] of the microphone), and
 * what it says of itself, which the test sets. It keeps the interface's own promises, so a test cannot make it say
 * what the real one never would: the microphone opens only while the sound is on and the phone may speak.
 */
class FakeLiveSound(first: SoundState = SoundState.Off) : LiveSound {
    override val state = MutableStateFlow(first)
    override var live: LiveId? = null
        private set
    override var onThisNetwork = false

    /** How loud the voices are, as the test says it. */
    override val levels = MutableStateFlow(SoundLevels())

    /** How loud his microphone is before the live, as the test says it. */
    override val microphoneBefore = MutableStateFlow<Float?>(null)

    /** Every live a page joined the sound of, in order. */
    val joined = mutableListOf<LiveId>()

    /** How many times the sound was left. */
    var left = 0
        private set

    /** What a joining comes to; null leaves [state] as the test set it. */
    var joins: SoundState? = null

    /** What opening the microphone comes to in place of its opening: the phone's own leave, or a failure. */
    var opening: MicrophoneOpening? = null

    /** How many times the microphone was asked to open. */
    var asked = 0
        private set

    /** When set, opening the microphone waits here: what a page shows meanwhile can be read. */
    var openingWaits: CompletableDeferred<Unit>? = null

    /** When set, the phone takes this long to let its microphone go. */
    var closingWaits: CompletableDeferred<Unit>? = null

    /** Whether what this phone's microphone gives is on its way to whoever listens now. */
    val isSent: Boolean get() = (state.value as? SoundState.On)?.isSent == true

    /** The service gives or takes this phone's leave to speak: taken, an open microphone closes. */
    fun leave(has: Boolean) {
        (state.value as? SoundState.On)?.let {
            state.value = it.copy(maySpeak = has, microphoneOpen = it.microphoneOpen && has)
        }
    }

    override suspend fun join(live: LiveId) {
        this.live = live
        joined += live
        joins?.let { state.value = it }
    }

    override fun leave(live: LiveId) {
        left++
        // Another live's sound is not touched. (A test that set the state itself joined none.)
        if (this.live != null && this.live != live) return
        this.live = null
        if (state.value != SoundState.NotBuilt) state.value = SoundState.Off
    }

    override suspend fun openMicrophone(): MicrophoneOpening {
        asked++
        openingWaits?.await()
        val on = state.value as? SoundState.On
        val instead = opening
        return when {
            on == null -> MicrophoneOpening.Failed(Cause.Unexpected)
            !on.maySpeak -> MicrophoneOpening.NoLeave
            instead != null -> instead
            else -> {
                state.value = on.copy(microphoneOpen = true)
                MicrophoneOpening.Open
            }
        }
    }

    override suspend fun closeMicrophone() {
        closingWaits?.await()
        (state.value as? SoundState.On)?.let { state.value = it.copy(microphoneOpen = false) }
    }
}

/** The live beside the app, over [lives] and [sound], as one phone has it. */
fun beside(lives: Lives, sound: LiveSound, session: Session, dispatchers: DispatcherProvider): LiveBeside =
    LiveBeside(lives, sound, SurahNames { "سورة $it" }, session, dispatchers)
