package app.albayt.core.audio

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.TimeZone
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Each surah has three ayahs of ten seconds: 0–10 s, 10–20 s, 20–30 s. Or [ayahs] of [ayahMs] each. While it is
 * [failing] it answers with [error], which is the lack of a connection unless said.
 */
internal class Source(
    var failing: Boolean = false,
    private val ayahMs: Long = TEN_S,
    private val ayahs: Int = 3,
) : RecitationSource {
    val asked = mutableListOf<Int>()
    var error: AppError = AppError.Offline

    /** The surahs are files kept on the phone, and not fetched as they play. */
    var onPhone = false

    /** The surahs whose kept file was said not to play; with [another], they are had from the network after that. */
    val damaged = mutableListOf<Int>()
    var another = true
    override suspend fun damaged(surah: Int) {
        damaged += surah
        if (another) onPhone = false
    }

    /** Who recites now, and the other place the surahs can be had from, if there is one, which is then the place. */
    var reciter = Reciter.AliJaber
    var place = "audio"
    var otherPlace: String? = null
    override suspend fun elsewhere(surah: Int): Boolean {
        place = otherPlace ?: return false
        return true
    }

    /** A slow connection: while it is set, an answer waits until it is let go. */
    var held: CompletableDeferred<Unit>? = null

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        asked += surah
        held?.await()
        if (failing) return AppResult.Failure(error)
        val timings = (1..ayahs).map { AyahTiming(AyahKey(surah, it), (it - 1) * ayahMs, it * ayahMs) }
        val address = if (onPhone) "file:///audio/$surah.mp3" else "https://$place/$surah.mp3"
        return AppResult.Success(SurahRecitation(surah, address, timings, reciter))
    }
}

/** What the person chose: where a recitation from an ayah ends ([last]; null is the surah's end), and the timer. */
internal class Choices(var last: (AyahKey) -> AyahKey? = { null }) : ListeningChoices {
    var timer = SleepTimer.Off
    var round = false
    val reached = mutableListOf<AyahKey>()
    override suspend fun lastAyah(from: AyahKey): AyahKey? = last(from)
    override suspend fun goesRound(): Boolean = round
    override suspend fun sleepTimer(): SleepTimer = timer
    override suspend fun reached(last: AyahKey) {
        reached += last
    }
}

/** What the player told for the counts, in order: `started ayah`, `stopped Finished 0m`. */
internal class Usage : RecitationUsage {
    val told = mutableListOf<String>()
    var listened = Duration.ZERO
    override fun started(selection: Boolean) {
        told += if (selection) "started selection" else "started ayah"
    }
    override fun stopped(why: RecitationStop, listened: Duration) {
        this.listened = listened
        told += "stopped $why ${listened.inWholeMinutes}m"
    }
}

/** The test's own time as the clock; [ahead] moves the clock alone, as when the app was held while time passed. */
internal class Clock(private val scheduler: TestCoroutineScheduler) : AppClock {
    var ahead: Duration = Duration.ZERO
    override val timeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(START_MS + scheduler.currentTime) + ahead
}

/** An engine whose position the test moves; it plays to the end of a file of [lengthMs], 30 s unless said. */
internal class Engine(private val lengthMs: Long = THIRTY_S) : AudioEngine {
    var loaded: String? = null
    var reciter: Reciter? = null
    var loads = 0

    /** A seek that lands only after [lag] position reads, as a real engine may report the old place first. */
    var lag = 0
    private var pendingSeek: Long? = null
    private var reads = 0
    var ms = 0L
    var playing = false

    /** With the test's time given, the sound runs by itself while it plays, as a real engine's does. */
    var time: (() -> Long)? = null
    private var seen = 0L

    private fun run() {
        val now = time?.invoke() ?: return
        if (playing && !held) ms += now - seen
        seen = now
    }

    /** Whether something keeps the sound from moving on while the wish is to play. */
    private val held get() = stalled || silenced || broken

    /** How long a file takes to open. */
    var openMs = 0L

    /** The sound has stopped to fetch more: the engine says it waits, and its place stands still. */
    var stalled = false

    /** Where each seek was asked to go, in order. */
    val seeks = mutableListOf<Long>()

    /** A seek lands this far before where it was asked to go. */
    var seekShortMs = 0L

    /** How many times the engine was emptied. */
    var stops = 0

    /** The wish is to play and no sound comes: the engine is still fetching. */
    var waiting = false

    /**
     * A call, or another app's sound for a time: the engine keeps the wish to play and says that nothing is heard,
     * its place standing still, as Media3 does while playback is suppressed.
     */
    var silenced = false

    /**
     * The engine gave up on its file, as Media3 does on an error: it goes idle, keeps the wish to play, and says it
     * failed until a file is loaded again.
     */
    var broken = false

    /** The platform's own word for why it gave up, said while it is [broken]; null where it says nothing of use. */
    var why: SoundFailure? = null

    /** Whether a file can be opened. One that cannot has been given up on by the time [load] returns. */
    var opens = true

    /** The addresses that cannot be opened while the others can. */
    var refuses: (String) -> Boolean = { false }

    /** How many times the engine was asked to play. */
    var plays = 0

    /**
     * Asked to play after it gave up, the engine opens its file again, from the file's start, as Media3 does behind
     * its session: it fetches, and says so, for [REOPEN_READS] looks, and then gives up again where the file still
     * cannot be opened.
     */
    private var reopening = false
    private var reopenReads = 0
    var speed = 1f
    override suspend fun load(url: String, title: String, reciter: Reciter) {
        if (openMs > 0) delay(openMs)
        loaded = url
        this.reciter = reciter
        loads++
        ms = 0
        broken = !opens || refuses(url)
    }
    override suspend fun play() {
        run()
        plays++
        if (broken) {
            broken = false
            reopening = true
            reopenReads = 0
            ms = 0
        }
        playing = true
    }

    /** While set, the engine cannot be reached to be paused: it throws this. */
    var unreachable: Exception? = null

    override suspend fun pause() {
        unreachable?.let { throw it }
        run()
        playing = false
    }
    override suspend fun seekTo(ms: Long) {
        run()
        seeks += ms
        val lands = ms - seekShortMs
        if (lag == 0) this.ms = lands else pendingSeek = lands.also { reads = 0 }
    }
    override suspend fun setSpeed(speed: Float) {
        this.speed = speed
    }
    override suspend fun position(): EnginePosition {
        run()
        pendingSeek?.let { target -> if (++reads > lag) ms = target.also { pendingSeek = null } }
        if (reopening && ++reopenReads > REOPEN_READS) {
            reopening = false
            broken = !opens
        }
        val ended = ms >= lengthMs
        val fetching = playing && (waiting || stalled || reopening) && !broken
        return EnginePosition(
            ms = ms,
            playing = playing,
            sounding = playing && !fetching && !silenced && !broken && !ended,
            ended = ended,
            waiting = fetching,
            failed = broken,
            why = why.takeIf { broken },
        )
    }
    override suspend fun stop() {
        run()
        playing = false
        stops++
    }

    private companion object {
        const val REOPEN_READS = 2
    }
}

internal fun TestScope.player(
    source: RecitationSource,
    engine: Engine,
    choices: ListeningChoices = ListeningChoices.Default,
    usage: RecitationUsage = RecitationUsage.None,
    clock: AppClock = Clock(testScheduler),
) = RecitationPlayer(source, engine, backgroundScope, tickMs = TICK, choices = choices, clock = clock, usage = usage)

/** Moves the engine to [ms] and lets the player look. */
internal fun TestScope.at(engine: Engine, ms: Long) {
    engine.ms = ms
    advanceTimeBy(TICK + 1)
    runCurrent()
}

internal const val TICK = 100L
internal const val START_MS = 1_800_000_000_000L
internal const val TEN_S = 10_000L
internal const val TWENTY_S = 20_000L
internal const val THIRTY_S = 30_000L
