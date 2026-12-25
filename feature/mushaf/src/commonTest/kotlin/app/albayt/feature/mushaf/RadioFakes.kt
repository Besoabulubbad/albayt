package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.audio.radio.StationSurah
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.domain.DeviceRadioChoices
import app.albayt.core.domain.Listening
import app.albayt.core.domain.Radio
import app.albayt.core.domain.RadioCounts
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.SurahRecitation
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope

// What the radio on the Mushaf page stands on in the reader's tests: the app's own use cases and players, as it
// wires them, over a station, a sound and a clock the test moves.

/**
 * [readerQuran] with every ayah on a page of its own: البقرة's ayah n on page n, and آل عمران's on the pages after
 * it, from 287. So an ayah that moves on turns the page. الفاتحة, which that Mushaf has no page for, is put on
 * page 1: where the reader turns when the loop begins again.
 */
internal fun onePageAnAyah(): QuranReader = object : QuranReader by readerQuran() {
    override suspend fun position(key: AyahKey) =
        AppResult.Success(AyahPosition(key, pageOf(key), 2, 3, 1, false))
}

/** The page of [key] in [onePageAnAyah]. */
internal fun pageOf(key: AyahKey): Int = when (key.surah) {
    BAQARA -> key.ayah
    IMRAN -> BAQARA_AYAHS + key.ayah
    else -> 1
}

/**
 * The radio beside the recitation, as the app wires them: one engine, one [OneSound], the real use cases over the
 * real players. Nothing makes a noise and nothing is fetched.
 *
 * - **The station** has the Mushaf's first three surahs: a minute of الفاتحة, then البقرة and آل عمران whole, every
 *   ayah ten seconds long. When a test begins البقرة is on air, [intoMs] in: with nothing said, five seconds into
 *   its ayah 40, which is on page 40.
 * - **The clock** is the test's own time, and so is the sound's place while it plays.
 * - **[known]** says whether the radio's clock has been corrected (ADR 0052): while it has not, the radio plays
 *   and says no ayah.
 */
internal class OnAirKit(scope: TestScope, intoMs: Long = (FIRST_AYAH - 1) * AYAH_MS + AYAH_MS / 2) {
    val sent = RecordingSink()
    val engine = RunningEngine(scope.testScheduler)
    val source = TenSecondAyahs()
    val quran = onePageAnAyah()
    var known = true

    private val clock = SchedulerClock(scope.testScheduler)
    private val one = OneSound()
    private val station = RadioStation(
        FIRST_STATION,
        listOf(FATIHA_MS, BAQARA_AYAHS * AYAH_MS, IMRAN_AYAHS * AYAH_MS).map { StationSurah(lengthMs = it) },
        loopBeganMs = clock.now().toEpochMilliseconds() - FATIHA_MS - intoMs,
    )
    private val counts = RadioCounts(Analytics(sent, AnalyticsConsent.Unknown))
    private val choices = DeviceRadioChoices(Prefs())
    private val player = RadioPlayer(
        stations = { AppResult.Success(station) },
        source = source,
        engine = engine,
        scope = scope.backgroundScope,
        tickMs = LOOK_MS,
        clock = clock,
        sound = one,
        usage = counts,
        choices = choices,
        steady = scope.testScheduler.timeSource,
        timeKnown = { known },
    )

    val radio = Radio(player, SurahNames { NAMES[it] }, counts, choices)

    /** The recitation over the same engine and the same [OneSound]: starting it stops the radio. */
    val listening = Listening(
        RecitationPlayer(source, engine, scope.backgroundScope, tickMs = LOOK_MS, sound = one),
        quran,
    )

    /** What was counted for the radio, in order. */
    val counted: List<String> get() = sent.events.filter { it.startsWith("radio_") }

    companion object {
        const val LOOK_MS = 100L
        const val AYAH_MS = 10_000L
        const val FATIHA_MS = 60_000L
        const val IMRAN_AYAHS = 200

        /** The ayah of البقرة on air when a test begins, with nothing said. */
        const val FIRST_AYAH = 40

        /** Where in البقرة its last ayah but one begins. */
        const val LAST_BUT_ONE_MS = (BAQARA_AYAHS - 2) * AYAH_MS

        /** How far from البقرة's beginning آل عمران's last ayah begins: the last ayah of the station's loop. */
        const val LAST_OF_THE_LOOP_MS = (BAQARA_AYAHS + IMRAN_AYAHS - 1) * AYAH_MS

        val NAMES = mapOf(1 to "الفاتحة", BAQARA to "البقرة", 3 to "آل عمران")
    }
}

/** A radio that is off, for the tests that are about other things. */
internal fun TestScope.silentRadio(): Radio = OnAirKit(this).radio

/** Every surah as ayahs of ten seconds, as many as البقرة has. A surah that is [missing] cannot be had, for [error]. */
internal class TenSecondAyahs : RecitationSource {
    var missing: Set<Int> = emptySet()
    var error: AppError = AppError.Offline

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        if (surah in missing) return AppResult.Failure(error)
        val ayahs = (1..BAQARA_AYAHS).map {
            AyahTiming(AyahKey(surah, it), (it - 1) * OnAirKit.AYAH_MS, it * OnAirKit.AYAH_MS)
        }
        return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
    }
}

/**
 * An engine with no sound, whose place runs with the test's time while it plays, as a real engine's does.
 * - While it is [stalled] it has stopped to fetch more: it says it waits, and its place stands still.
 * - While it is [broken] it has given up on its file, and says so until a file is loaded; one is, unless it no
 *   longer [opens].
 */
internal class RunningEngine(private val scheduler: TestCoroutineScheduler) : AudioEngine {
    var playing = false
    var stalled = false
    var broken = false
    var opens = true
    private var ms = 0L
    private var seen = 0L

    private fun run() {
        val now = scheduler.currentTime
        if (playing && !stalled && !broken) ms += now - seen
        seen = now
    }

    override suspend fun load(url: String, title: String) {
        ms = 0
        broken = !opens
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
        val fetching = playing && stalled && !broken
        return EnginePosition(ms, playing, sounding = playing && !fetching && !broken, ended = false, fetching, broken)
    }
    override suspend fun stop() {
        run()
        playing = false
    }
}

private const val BAQARA = 2
private const val IMRAN = 3
private const val BAQARA_AYAHS = 286
