package app.albayt.core.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * The voice library as a test says it answers: what it was asked, in order, and what happens in its room. What leaves
 * the phone is its own ([leaving]), and need not be what it was asked for: that is the point of counting it.
 */
internal class FakeEngine(private val asked: MutableList<String>, private val name: String = "engine") : VoiceEngine {
    private val said = Channel<EngineEvent>(Channel.UNLIMITED)
    override val events: Flow<EngineEvent> = said.receiveAsFlow()

    /** How loud each voice of the room is, as the test says it; its count of collectors says who looks. */
    override val levels = MutableStateFlow<Map<String, Float>>(emptyMap())

    /** What a joining comes to. Left unanswered, the joining waits, as a slow server makes it wait. */
    val joining = CompletableDeferred<JoinResult>()

    /** What opening the microphone comes to; a test that wants it to wait gives its own. */
    var opening = CompletableDeferred(MicrophoneSending.Sent)
    var joinedWith: Pair<VoiceAddress, String>? = null
    var closed = false
    var microphoneOpen = false

    /** What the microphone gives is sent, and not silence in its place. */
    var isThrough = false
        private set

    /** What a test looks at in the moment in which the person's voice begins to leave the phone. */
    var whenLetThrough: () -> Unit = {}

    /** The ways on which sound leaves the phone now, whatever was asked. */
    val leaving = mutableSetOf<String>()

    /** It was given a microphone in this room: until then it has none to send. */
    var hadAMicrophone = false
        private set

    /** A library that goes on sending what it was asked to close. */
    var doesNotStop = false

    /** Whether what leaves can be counted now. */
    var canBeCounted = true
    private val counts = mutableMapOf<String, Long>()
    private var opened = 0

    /** Why this connection was let go of, where it was for a count and not for a cut. */
    var doubt: Doubt? = null
        private set

    /** How often what leaves was counted. */
    var counted = 0
        private set

    override suspend fun join(address: VoiceAddress, word: String): JoinResult {
        asked += "$name join"
        joinedWith = address to word
        return joining.await()
    }

    override suspend fun openMicrophone(): MicrophoneSending {
        asked += "$name open"
        hadAMicrophone = true
        return opening.await().also {
            microphoneOpen = it != MicrophoneSending.NotTaken
            if (it == MicrophoneSending.Sent) leaving += "microphone ${++opened}"
        }
    }

    override fun letThrough() {
        asked += "$name lets through"
        isThrough = microphoneOpen
        whenLetThrough()
    }

    override suspend fun closeMicrophone() {
        asked += "$name close"
        shut()
        if (!doesNotStop) leaving.clear()
    }

    private fun shut() {
        microphoneOpen = false
        isThrough = false
    }

    override suspend fun sent(): Map<String, Long>? {
        counted++
        leaving.forEach { way -> counts[way] = (counts[way] ?: 0L) + 1 }
        return counts.toMap().takeIf { canBeCounted }
    }

    override fun doubted(why: Doubt) {
        doubt = why
    }

    override fun close() {
        if (closed) return
        asked += "$name leave"
        closed = true
        shut()
        leaving.clear()
        joining.complete(JoinResult.Not(NotJoined.Closed))
    }

    fun says(event: EngineEvent) {
        said.trySend(event)
    }

    fun lets(self: String = "me-in-this-room", hasLeave: Boolean = false, word: String? = null) {
        joining.complete(JoinResult.In(Joined(self, hasLeave, word, speaking = emptySet())))
    }
}

/** The hold as a test reads it: every asking in order, and whether the phone allows each kind. */
internal class FakeHold(private val asked: MutableList<String>) : VoiceHold {
    var allowsListening = true
    var allowsSpeaking = true

    /** The person swipes the app away. */
    override val swipedAway = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** As whose the sound is held now; null when nothing is. */
    var whose: Held? = null
        private set

    /** null when nothing is held; otherwise whether it is held as that of a person whose microphone is open. */
    val speaks: Boolean? get() = whose?.let { it == Held.Speaker }

    override fun hold(whose: Held): Boolean {
        asked += when (whose) {
            Held.Listener -> "hold listener"
            Held.Speaker -> "hold speaker"
            Held.SpeakerAway -> "hold speaker away"
        }
        val allowed = if (whose == Held.Listener) allowsListening else allowsSpeaking
        if (allowed) this.whose = whose
        return allowed
    }

    override fun release() {
        if (whose != null) asked += "release"
        whose = null
    }
}
