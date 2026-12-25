package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.Engine
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.START_MS
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/**
 * A small station: three surahs of 30, 20 and 40 seconds unless said, whose loop began [agoMs] before the test's
 * own start. So with nothing said the air is five seconds into the first surah when a test begins, the second surah
 * begins 25 seconds in, the third 45 seconds in, and the loop starts over at 85 seconds.
 */
internal fun station(vararg seconds: Int = intArrayOf(30, 20, 40), agoMs: Long = FIVE_S, startMs: Long = 0) =
    RadioStation(ID, seconds.map { StationSurah(lengthMs = it * SECOND, startMs = startMs) }, START_MS - agoMs)

/** An engine whose sound runs with the test's time, over files far longer than any surah here. */
internal fun TestScope.runningEngine(fileMs: Long = HOUR) =
    Engine(fileMs).apply { time = { testScheduler.currentTime } }

internal fun TestScope.radio(
    engine: Engine,
    station: RadioStation = station(),
    source: RecitationSource = Source(),
    clock: AppClock = Clock(testScheduler),
) = RadioPlayer(Stations(station), source, engine, backgroundScope, tickMs = TICK, clock = clock)

/** Lets [ms] of the test's time pass, and everything that falls due in them, the last moment included. */
internal fun TestScope.pass(ms: Long) {
    advanceTimeBy(ms)
    runCurrent()
}

internal const val ID = "station"
internal const val SECOND = 1_000L
internal const val FIVE_S = 5_000L
internal const val HOUR = 3_600_000L
