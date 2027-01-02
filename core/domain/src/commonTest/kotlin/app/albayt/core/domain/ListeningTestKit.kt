package app.albayt.core.domain

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Reciter
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahRecitation
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** Preferences in memory. */
internal class MemoryPreferences : PreferencesRepository {
    val kept = MutableStateFlow(emptyMap<String, String>())
    override fun observe(key: String): Flow<String?> = kept.map { it[key] }
    override suspend fun put(key: String, value: String) {
        kept.value += key to value
    }
    override suspend fun remove(key: String) {
        kept.value -= key
    }
}

/**
 * A Mushaf of four surahs of three ayahs, in two hizbs that each cross a surah's end. The quarters begin at 1:1, 1:2,
 * 2:1 and 2:3, then at 3:1, 3:3, 4:1 and 4:2.
 */
internal class SmallMushaf(private val readable: Boolean = true) : QuranReader, ContentReader {
    override suspend fun surahs(): AppResult<List<Surah>> = if (readable) {
        AppResult.Success((1..4).map { Surah(it, "سورة", 3, RevelationPlace.Meccan, it, it) })
    } else {
        AppResult.Failure(AppError.NotFound("quran.db"))
    }

    override suspend fun hizbs(): AppResult<List<Hizb>> = AppResult.Success(
        listOf(
            Hizb(1, 1, key(1, 1), key(2, 3), listOf(key(1, 1), key(1, 2), key(2, 1), key(2, 3))),
            Hizb(2, 1, key(3, 1), key(4, 3), listOf(key(3, 1), key(3, 3), key(4, 1), key(4, 2))),
        ),
    )

    override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
    override suspend fun ayah(key: AyahKey): AppResult<Ayah> = error("unused")
    override suspend fun position(key: AyahKey): AppResult<AyahPosition> = error("unused")
    override suspend fun doors(): AppResult<List<Door>> = error("unused")
    override suspend fun slides(): AppResult<List<Slide>> = error("unused")
    override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
}

internal fun key(surah: Int, ayah: Int) = AyahKey(surah, ayah)

/** Each surah's sound: three ayahs of ten seconds. None when [failing]. */
internal class TenSecondAyahs(private val failing: Boolean = false) : RecitationSource {
    override suspend fun surah(surah: Int): AppResult<SurahRecitation> = if (failing) {
        AppResult.Failure(AppError.Offline)
    } else {
        val ayahs = (1..3).map { AyahTiming(key(surah, it), (it - 1) * TEN_SECONDS, it * TEN_SECONDS) }
        AppResult.Success(SurahRecitation(surah, "https://audio/$surah.mp3", ayahs))
    }
}

/** An engine that is where the test puts it. */
internal class PlacedEngine : AudioEngine {
    var ms = 0L
    var playing = false
    override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
    override suspend fun play() {
        playing = true
    }
    override suspend fun pause() {
        playing = false
    }
    override suspend fun seekTo(ms: Long) {
        this.ms = ms
    }
    override suspend fun setSpeed(speed: Float) = Unit
    override suspend fun position() = EnginePosition(ms, playing, sounding = playing, ended = ms >= 3 * TEN_SECONDS)
    override suspend fun stop() {
        playing = false
    }
}

/** An engine whose sound runs with the test's time, as a real engine's does: the radio is joined against it. */
internal class RunningEngine(private val scheduler: TestCoroutineScheduler) : AudioEngine {
    var loaded: String? = null
    var playing = false
    var speed = 1f
    var stops = 0
    private var ms = 0L
    private var seen = 0L

    private fun run() {
        val now = scheduler.currentTime
        if (playing) ms += now - seen
        seen = now
    }

    override suspend fun load(url: String, title: String, reciter: Reciter) {
        loaded = url
        ms = 0
    }
    override suspend fun play() {
        run()
        playing = true
    }
    override suspend fun pause() {
        run()
        playing = false
    }
    override suspend fun seekTo(ms: Long) {
        run()
        this.ms = ms
    }
    override suspend fun setSpeed(speed: Float) {
        this.speed = speed
    }
    override suspend fun position(): EnginePosition {
        run()
        return EnginePosition(ms, playing, sounding = playing, ended = false)
    }
    override suspend fun stop() {
        run()
        playing = false
        stops++
    }
}

/** The test's own time as the clock. */
internal class SchedulerClock(private val scheduler: TestCoroutineScheduler) : AppClock {
    override val timeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000 + scheduler.currentTime)
}

internal const val TEN_SECONDS = 10_000L
internal const val LOOK_MS = 100L
