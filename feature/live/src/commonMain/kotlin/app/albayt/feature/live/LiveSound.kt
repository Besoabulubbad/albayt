package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The sound of a live on this phone, as the listener's page needs to know it. */
sealed interface SoundState {
    /** This build has no sound for a live: the page says so in one line, and is whole without it. */
    data object NotBuilt : SoundState

    /** There is a sound, and this phone is not in it. */
    data object Off : SoundState

    /** The sound is being joined. */
    data object Joining : SoundState

    /** The live is heard. */
    data object On : SoundState

    /** The sound could not be joined, or was lost, and why: said in the cause's own line. */
    data class Failed(val cause: Cause) : SoundState
}

/**
 * The sound of the live a listener's page is in: the one small thing the page asks of whatever plays a live
 * (docs/specs/screens/live.md, "The listener's page"). The page tells it when the phone is in a live and when it
 * has left, and shows what it says of itself; it never learns what is behind it.
 *
 * The design draws no control of the sound on the listener's page: «اكتم الصوت» and «غادر» are the notification's
 * (L7), and a speaker's microphone comes with the hand (L4c). So this has no pause of the listener's own.
 *
 * Bound to [NoLiveSound] until the voice is built: the page is then whole and honest without a sound.
 */
interface LiveSound {
    val state: StateFlow<SoundState>

    /** The phone is in [live]: its sound is joined, if this build has one. It does not throw: [state] says. */
    suspend fun join(live: LiveId)

    /** The page left the live: the sound is left with it. Safe to ask twice. */
    fun leave()
}

/** No sound: what the page is bound to until the voice is built. It says so, and does nothing. */
object NoLiveSound : LiveSound {
    override val state: StateFlow<SoundState> = MutableStateFlow(SoundState.NotBuilt)
    override suspend fun join(live: LiveId) = Unit
    override fun leave() = Unit
}
