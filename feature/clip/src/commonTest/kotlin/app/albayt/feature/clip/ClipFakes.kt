package app.albayt.feature.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.domain.ClipContent
import app.albayt.core.domain.Clips
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipRun
import app.albayt.core.model.MadeClip
import app.albayt.core.model.PageFont
import app.albayt.core.model.SurahNameFont
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/** A clip's ground as a test says it: what is on the phone, what fails, and when a long step ends. */
internal class FakeClips : Clips {
    override var saves = true
    override val playing = MutableStateFlow(false)
    var contentFails: AppError? = null
    var joined: (ClipRun) -> ClipContent = { ClipSamples.content(it.from, it.to) }
    val onPhone = mutableSetOf<ClipRun>()
    var at = 0L
    val played = mutableListOf<Long>()

    /** What [fetch] and [make] come to, when the test says so. */
    var fetched = CompletableDeferred<AppResult<Unit>>()
    var made = CompletableDeferred<AppResult<MadeClip>>()
    var part: (Float) -> Unit = {}
    val fetches = mutableListOf<ClipRun>()
    var making = 0
    var givesWay: (() -> Unit)? = null
    val sent = mutableListOf<MadeClip>()
    var saving: AppResult<Unit> = AppResult.Success(Unit)
    var left = false

    override suspend fun content(run: ClipRun): AppResult<ClipContent> =
        contentFails?.let { AppResult.Failure(it) } ?: AppResult.Success(joined(run))

    override suspend fun here(run: ClipRun) = run in onPhone

    override suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<Unit> {
        fetches += run
        part = onPart
        return fetched.await().also { if (it is AppResult.Success) onPhone += run }
    }

    override fun positionMs() = at

    override suspend fun play(run: ClipRun, fromMs: Long): AppResult<Unit> {
        played += fromMs
        at = fromMs
        playing.value = true
        return AppResult.Success(Unit)
    }

    override fun pause() {
        playing.value = false
    }

    override suspend fun beginFilm(givesWay: () -> Unit) {
        this.givesWay = givesWay
    }

    override fun endFilm() {
        givesWay = null
    }

    override suspend fun make(
        run: ClipRun,
        frames: ClipFrames,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip> {
        making++
        part = onPart
        try {
            return made.await().also { going.first { it } }
        } finally {
            making--
        }
    }

    override suspend fun save(clip: MadeClip) = saving

    override fun share(clip: MadeClip) {
        sent += clip
    }

    override fun leave() {
        left = true
    }
}

/** The app's fonts, which a clip's page asks only for the person's choice of networks. */
internal class ChosenNetworks(private val chosen: MobileData = MobileData.NotAsked) : MushafFonts {
    override fun font(page: Int): Flow<PageFont> = flowOf(PageFont.Fallback)
    override val progress: Flow<FontsProgress> = flowOf(FontsProgress(0, running = false))
    override fun surahNames(): Flow<SurahNameFont?> = flowOf(null)
    override suspend fun mobileData() = chosen
    override val network: Flow<MobileData> = flowOf(chosen)
    override suspend fun begin() = Unit
    override suspend fun answer(allow: Boolean) = error("a clip's question changes no setting")
}

internal object NoFrames : ClipFrames {
    override val width = 1
    override val height = 1
    override val lengthMs = 1_000L
    override fun look(ms: Long): Any = Unit
    override fun draw(ms: Long, into: IntArray) = Unit
}
