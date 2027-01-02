package app.albayt.core.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.MadeClip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSTemporaryDirectory

internal actual val clipPlatformModule: Module = module {
    single<ClipStorage> { IosClipStorage }
    single<ClipMaker> { NoClipMaker }
    single<ClipOut> { NoClipOut }
    factory<ClipVoice> { NoClipVoice }
}

private object IosClipStorage : ClipStorage {
    override val directory: String get() = NSTemporaryDirectory() + "clips"
    override fun freeBytes(): Long = 0
}

/** The iPhone makes no clip yet (docs/specs/screens/clip.md, "Not done"): none is offered, so none of this is asked. */
private object NoClipMaker : ClipMaker {
    override val can = false
    override suspend fun make(
        frames: ClipFrames,
        piece: ClipPiece,
        name: String,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip> = AppResult.Failure(AppError.PermissionDenied)

    override suspend fun forget() = Unit
}

private object NoClipOut : ClipOut {
    override val saves = false
    override suspend fun save(clip: MadeClip): AppResult<Unit> = AppResult.Failure(AppError.PermissionDenied)
    override fun share(clip: MadeClip) = Unit
}

private object NoClipVoice : ClipVoice {
    override val playing = MutableStateFlow(false)
    override fun positionMs(): Long = 0
    override fun play(piece: ClipPiece, fromMs: Long) = Unit
    override fun pause() = Unit
    override fun release() = Unit
}
