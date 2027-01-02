package app.albayt.core.clip

import app.albayt.core.common.AppResult
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.MadeClip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.module.Module

/** Makes a film of a clip's pictures and its sound, on the phone itself: nothing of it leaves the phone. */
interface ClipMaker {
    /** Whether this phone can. Where it cannot, a clip is not offered. */
    val can: Boolean

    /**
     * Makes the film of [frames] with the sound of [piece] under it from its first picture, and keeps it under [name].
     * It waits while [going] says no, and goes on from where it was. Cancelled, it leaves nothing behind.
     */
    suspend fun make(
        frames: ClipFrames,
        piece: ClipPiece,
        name: String,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip>

    /** The clips made go: the app keeps none once its page is left. */
    suspend fun forget()
}

/** Where a finished clip goes, at the person's word. */
interface ClipOut {
    /** Whether an app may put a film among the person's own on this phone without asking for all of them. */
    val saves: Boolean

    suspend fun save(clip: MadeClip): AppResult<Unit>

    /** Opens the phone's own sheet of apps. */
    fun share(clip: MadeClip)
}

/** The clip's sound as it is set up, before there is a film of it. Asked on the main thread. */
interface ClipVoice {
    /** Whether it is asked to play, and has not come to its end. */
    val playing: StateFlow<Boolean>

    /** How far into the clip the sound is. */
    fun positionMs(): Long

    /** Plays [piece] from [fromMs] of the clip to its end. */
    fun play(piece: ClipPiece, fromMs: Long)
    fun pause()

    /** Lets go of the sound and of the phone's player. */
    fun release()
}

/** What the phone itself gives: the folder, the maker, the way out and the voice. */
internal expect val clipPlatformModule: Module
