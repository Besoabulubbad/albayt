package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.Engine
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.START_MS
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppClock
import app.albayt.core.model.SleepTimer
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.time.Duration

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
    usage: RadioUsage = RadioUsage.None,
    choices: RadioChoices = RadioChoices.Default,
    timeKnown: () -> Boolean = { true },
) = RadioPlayer(
    Stations(station),
    source,
    engine,
    backgroundScope,
    tickMs = TICK,
    clock = clock,
    usage = usage,
    choices = choices,
    // The timer and the time that sounded are counted on a steady clock: here, the test's own time.
    steady = testScheduler.timeSource,
    timeKnown = timeKnown,
)

/** What the radio's player told for the counts, in order: `stopped User 2m`. */
internal class RadioTold : RadioUsage {
    val told = mutableListOf<String>()
    var listened = Duration.ZERO
    override fun stopped(why: RadioStop, listened: Duration) {
        this.listened = listened
        told += "stopped $why ${listened.inWholeMinutes}m"
    }
}

/** The radio's own timer as the person chose it. */
internal class RadioTimer(var timer: SleepTimer = SleepTimer.Off) : RadioChoices {
    override suspend fun sleepTimer(): SleepTimer = timer
}

/** Lets [ms] of the test's time pass, and everything that falls due in them, the last moment included. */
internal fun TestScope.pass(ms: Long) {
    advanceTimeBy(ms)
    runCurrent()
}

internal const val ID = "station"
internal const val SECOND = 1_000L
internal const val FIVE_S = 5_000L
internal const val MINUTE = 60_000L
internal const val HOUR = 3_600_000L
