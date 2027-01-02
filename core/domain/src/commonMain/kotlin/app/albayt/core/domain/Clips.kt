package app.albayt.core.domain

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.OneSound
import app.albayt.core.clip.ClipMaker
import app.albayt.core.clip.ClipOut
import app.albayt.core.clip.ClipPiece
import app.albayt.core.clip.ClipSounds
import app.albayt.core.clip.ClipVoice
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipScore
import app.albayt.core.model.MadeClip
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Sound
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * What a clip of [run] holds: its [surah], the [ayahs] themselves and the printed [pages] they are on, where each ayah
 * is in the Mushaf ([places]), when each word is said ([score]), and how many bytes of the recitation it needs.
 *
 * A run longer than a clip may be is not made: of it there is only its [lengthMs], and its first ayah to look at.
 */
data class ClipContent(
    val run: ClipRun,
    val lengthMs: Long,
    val surah: Surah,
    val ayahs: List<Ayah>,
    val pages: List<MushafPage>,
    val places: Map<AyahKey, AyahPosition>,
    val score: ClipScore,
    val bytes: Long,
)

/**
 * Verses as a short video (ADR 0074; docs/specs/screens/clip.md). One of these belongs to one page: it holds the sound
 * that page plays, and [leave] lets go of it and of every clip made.
 */
@Suppress("TooManyFunctions") // one page's whole need of a clip, in the order it meets it
interface Clips {
    /** Whether this phone can save a clip among its own videos without the app asking to see them all. */
    val saves: Boolean

    /** The sound of the clip being set up is playing. */
    val playing: StateFlow<Boolean>

    suspend fun content(run: ClipRun): AppResult<ClipContent>

    /** Whether the recitation of [run] is on the phone. */
    suspend fun here(run: ClipRun): Boolean

    /** Brings the recitation of [run] to the phone: its own part of the surah's file, and no more. */
    suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<Unit>

    /** How far into the clip its sound is. */
    fun positionMs(): Long

    /** Plays [run], which is on the phone, from [fromMs]. Whatever else the app played is stopped. */
    suspend fun play(run: ClipRun, fromMs: Long): AppResult<Unit>
    fun pause()

    /** A finished clip is to be played: whatever else plays stops, and [givesWay] is called if another sound begins. */
    suspend fun beginFilm(givesWay: () -> Unit)
    fun endFilm()

    /** Makes the film of [run] from [frames]; it waits while [going] says no. Cancelled, nothing of it is left. */
    suspend fun make(
        run: ClipRun,
        frames: ClipFrames,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip>

    suspend fun save(clip: MadeClip): AppResult<Unit>
    fun share(clip: MadeClip)

    /**
     * The page was left: its sound is let go, and the app keeps none of the clips made. One that was sent is kept until
     * the next clip is begun, since the app it was sent to may still be reading it.
     */
    fun leave()
}

/** Whether this phone makes clips: where it does not, «شارك» shares text at once and no menu names a clip. */
class ClipsOffered(val offered: Boolean)

@Suppress("LongParameterList") // what a clip stands on, each of it one thing
internal class DeviceClips(
    private val quran: QuranReader,
    private val sounds: ClipSounds,
    private val maker: ClipMaker,
    private val out: ClipOut,
    private val voice: ClipVoice,
    private val sound: OneSound,
    private val engine: AudioEngine,
    dispatchers: DispatcherProvider,
) : Clips {
    private val afterLeaving = CoroutineScope(SupervisorJob() + dispatchers.io + net())
    private var sent = false

    override val saves: Boolean get() = out.saves

    override val playing: StateFlow<Boolean> = voice.playing

    override suspend fun content(run: ClipRun): AppResult<ClipContent> = runCatchingApp {
        val surah = quran.surahs().orThrow().first { it.number == run.surah }
        if (run.to > surah.ayahCount) throw AppFailure(AppError.NotFound(run.last.toString()))
        val whole = sounds.score(run)
        val seen = if (whole.lengthMs > ClipRun.MOST_MS) run.copy(to = run.from) else run
        val ayahs = (seen.from..seen.to).map { quran.ayah(AyahKey(run.surah, it)).orThrow() }
        ClipContent(
            run = run,
            lengthMs = whole.lengthMs,
            surah = surah,
            ayahs = ayahs,
            // In this print no ayah crosses from one page to the next.
            pages = ayahs.map { it.page }.distinct().map { quran.page(it).orThrow() },
            places = ayahs.associate { it.key to quran.position(it.key).orThrow() },
            score = if (seen == run) whole else sounds.score(seen),
            bytes = sounds.bytes(run),
        )
    }

    override suspend fun here(run: ClipRun): Boolean = sounds.here(run) != null

    override suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<Unit> =
        when (val fetched = sounds.fetch(run, onPart)) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> fetched
        }

    override fun positionMs(): Long = voice.positionMs()

    override suspend fun play(run: ClipRun, fromMs: Long): AppResult<Unit> = runCatchingApp {
        val piece = piece(run)
        take { voice.pause() }
        voice.play(piece, fromMs)
    }

    override fun pause() {
        voice.pause()
        sound.leave(Sound.Clip)
    }

    override suspend fun beginFilm(givesWay: () -> Unit) {
        voice.pause()
        take(givesWay)
    }

    override fun endFilm() = sound.leave(Sound.Clip)

    private suspend fun take(givesWay: () -> Unit) {
        sound.seat(Sound.Clip, givesWay)
        if (sound.take(Sound.Clip)) engine.stop()
    }

    override suspend fun make(
        run: ClipRun,
        frames: ClipFrames,
        going: Flow<Boolean>,
        onPart: (Float) -> Unit,
    ): AppResult<MadeClip> = runCatchingApp {
        maker.forget()
        sent = false
        maker.make(frames, piece(run), "albayt-${run.surah}-${run.from}-${run.to}", going, onPart).orThrow()
    }

    private suspend fun piece(run: ClipRun): ClipPiece =
        sounds.here(run) ?: throw AppFailure(AppError.NotFound(run.first.toString()))

    override suspend fun save(clip: MadeClip): AppResult<Unit> = out.save(clip)

    override fun share(clip: MadeClip) {
        sent = true
        out.share(clip)
    }

    override fun leave() {
        sound.leave(Sound.Clip)
        voice.release()
        if (!sent) afterLeaving.launch { maker.forget() }
    }

    private fun <T> AppResult<T>.orThrow(): T = when (this) {
        is AppResult.Success -> value
        is AppResult.Failure -> throw AppFailure(error)
    }
}
