package app.albayt.feature.dhikr

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.audio.radio.StationSurah
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.DeviceRadioChoices
import app.albayt.core.domain.Radio
import app.albayt.core.domain.RadioCounts
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * The radio as the app wires it, for the ViewModels' tests: the real use case over the real player, with a station,
 * a sound and a clock that the test holds. Nothing makes a noise and nothing is fetched.
 *
 * The station has three surahs of an hour, and is five seconds into the first when a test begins. Every surah's
 * file has ayahs of ten seconds; the surahs are named «الفاتحة», «البقرة» and «آل عمران».
 */
internal class OnAir(
    scope: TestScope,
    hours: Int = 1,
    /** How a surah is named: at once, unless a test holds the reading. */
    names: SurahNames = SurahNames { NAMES.getOrNull(it - 1) },
) {
    val sent = RecordingSink()
    val analytics = Analytics(sent, AnalyticsConsent.Unknown)
    val engine = SilentEngine(scope.testScheduler)
    val source = TenSecondAyahs()
    val kept = MemoryPreferences()

    /** The app's one sound: a test seats another sound on it to stand for a recitation. */
    val one = OneSound()

    /** While set, the station itself cannot be had, for this reason. */
    var stationError: AppError? = null

    private val clock = SchedulerClock(scope.testScheduler)
    private val station = RadioStation(
        FIRST_STATION,
        List(SURAHS) { StationSurah(lengthMs = hours * HOUR_MS) },
        loopBeganMs = clock.now().toEpochMilliseconds() - FIVE_SECONDS,
    )
    private val counts = RadioCounts(analytics)
    private val choices = DeviceRadioChoices(kept)
    private val player = RadioPlayer(
        stations = { id ->
            stationError?.let { AppResult.Failure(it) }
                ?: AppResult.Success(RadioStation(id, station.table, station.loopBeganMs))
        },
        source = source,
        engine = engine,
        scope = scope.backgroundScope,
        tickMs = LOOK_MS,
        clock = clock,
        sound = one,
        usage = counts,
        choices = choices,
        steady = scope.testScheduler.timeSource,
    )

    val radio = Radio(player, names, counts, choices)

    /** What was counted for the radio, in order. */
    val counted: List<String> get() = sent.events.filter { it.startsWith("radio_") }
}

/** Lets [ms] of the test's time pass, and everything that falls due in them. */
internal fun TestScope.pass(ms: Long) {
    advanceTimeBy(ms)
    runCurrent()
}

/**
 * Each surah's sound: 400 ayahs of ten seconds. While [failing] it cannot be had, for [error]. It answers at once,
 * or after [delayMs] of the test's time.
 */
internal class TenSecondAyahs : RecitationSource {
    var failing = false
    var error: AppError = AppError.Offline
    var delayMs = 0L

    /** The surahs asked for, in order. */
    val asked = mutableListOf<Int>()

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        asked += surah
        if (delayMs > 0) delay(delayMs)
        if (failing) return AppResult.Failure(error)
        val ayahs = (1..AYAHS).map { AyahTiming(AyahKey(surah, it), (it - 1) * TEN_SECONDS, it * TEN_SECONDS) }
        return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
    }
}

/** An engine with no sound, whose place runs with the test's time while it plays, as a real engine's does. */
internal class SilentEngine(private val scheduler: TestCoroutineScheduler) : AudioEngine {
    var loaded: String? = null
    var playing = false
    var stops = 0

    /** The engine gave up on its file: it says so until a file is loaded again. */
    var broken = false
    private var ms = 0L
    private var seen = 0L

    private fun run() {
        val now = scheduler.currentTime
        if (playing && !broken) ms += now - seen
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
    override suspend fun setSpeed(speed: Float) = Unit
    override suspend fun position(): EnginePosition {
        run()
        return EnginePosition(ms, playing, sounding = playing && !broken, ended = false, failed = broken)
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
    override fun now(): Instant = Instant.fromEpochMilliseconds(START_MS + scheduler.currentTime)
}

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

internal val NAMES = listOf("الفاتحة", "البقرة", "آل عمران")
internal const val SURAHS = 3
internal const val AYAHS = 400
internal const val LOOK_MS = 100L
internal const val SECOND_MS = 1_000L
internal const val FIVE_SECONDS = 5_000L
internal const val TEN_SECONDS = 10_000L
internal const val MINUTE_MS = 60_000L
internal const val HOUR_MS = 3_600_000L
private const val START_MS = 1_800_000_000_000L
