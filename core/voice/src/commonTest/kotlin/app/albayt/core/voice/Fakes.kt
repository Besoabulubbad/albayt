package app.albayt.core.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/** The voice library as a test says it answers: what it was asked, in order, and what happens in its room. */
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

    override suspend fun join(address: VoiceAddress, word: String): JoinResult {
        asked += "$name join"
        joinedWith = address to word
        return joining.await()
    }

    override suspend fun openMicrophone(): MicrophoneSending {
        asked += "$name open"
        return opening.await().also { microphoneOpen = it != MicrophoneSending.NotTaken }
    }

    override suspend fun closeMicrophone() {
        asked += "$name close"
        microphoneOpen = false
    }

    override fun close() {
        if (closed) return
        asked += "$name leave"
        closed = true
        microphoneOpen = false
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

    /** null when nothing is held; otherwise whether the hold names the microphone. */
    var speaks: Boolean? = null

    override fun hold(speaks: Boolean): Boolean {
        asked += if (speaks) "hold speaker" else "hold listener"
        val allowed = if (speaks) allowsSpeaking else allowsListening
        if (allowed) this.speaks = speaks
        return allowed
    }

    override fun release() {
        if (speaks != null) asked += "release"
        speaks = null
    }
}
