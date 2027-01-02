package app.albayt.core.common

import kotlinx.datetime.TimeZone
import kotlin.concurrent.Volatile
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlin.time.TimeSource

/**
 * A clock that does not jump and does not stand still while the phone sleeps: time since some moment that is the
 * phone's own business, counted evenly whatever the person sets the phone's clock to. A [CorrectedClock] holds what
 * it learned against it.
 *
 * It is not Kotlin's `TimeSource.Monotonic`: on Android that one stops while the phone is in deep sleep, so a time
 * held against it would be hours behind the next morning. On Android this is the time since the phone started,
 * sleep included (`SystemClock.elapsedRealtimeNanos`); on the iPhone, the clock that goes on while the phone
 * sleeps (`CLOCK_MONOTONIC_RAW`).
 */
expect val SteadyTime: TimeSource.WithComparableMarks

/**
 * "Now" as a server said it (ADR 0052, "Whose clock"): the phone's clock, corrected. Whenever a server answers, the
 * answer's own time is handed to [learn], and from then on [now] is that time plus what has passed since on a
 * clock that does not jump ([steady]). So a phone whose clock is wrong, or is changed while the app runs, still
 * says the same moment as its neighbours. Until an answer has come, [now] is the phone's own clock as it is.
 *
 * What was learned lasts as long as the app runs; nothing is kept on the phone. The time zone and "today" stay the
 * phone's.
 *
 * **Which answer is kept.** An answer's time is whole seconds, cut off, and it was on its way for a moment: so it is
 * a moment the true time had surely reached, never one it had not. A later answer is therefore taken when it says a
 * later time than this clock does by then (it is nearer the truth), and left alone when it says an earlier one (the
 * clock is not set back by the rounding of a second). What was learned more than [RENEW_AFTER] ago is replaced by
 * the next answer whatever it says, so the phone's own steady clock, which is not perfect, is never trusted for
 * long.
 *
 * **An absurd time is ignored:** one before [EARLIEST] or from [LATEST] on. No answer was ever given before this app
 * existed, and none will be read that late. It is not compared with the phone's own clock: a phone whose clock is
 * days wrong is the phone this is for.
 */
class CorrectedClock(
    private val phone: AppClock,
    private val steady: TimeSource.WithComparableMarks = SteadyTime,
) : AppClock {

    /** A server said [server] at the moment [at] of the steady clock. */
    private class Learned(val server: Instant, val at: ComparableTimeMark) {
        fun now(): Instant = server + at.elapsedNow()
    }

    @Volatile
    private var learned: Learned? = null

    override val timeZone: TimeZone get() = phone.timeZone

    override fun now(): Instant = learned?.now() ?: phone.now()

    /** Whether an answer has corrected this clock since the app started. */
    val corrected: Boolean get() = learned != null

    /** Whether the next answer would be taken whatever it says: none has come, or the last one is an hour old. */
    val stale: Boolean get() = learned?.let { it.at.elapsedNow() >= RENEW_AFTER } ?: true

    /** A server's answer came just now, and says the time is [server]. */
    fun learn(server: Instant) {
        if (server < EARLIEST || server >= LATEST) return
        val held = learned
        if (held == null || held.at.elapsedNow() >= RENEW_AFTER || server > held.now()) {
            learned = Learned(server, steady.markNow())
        }
    }

    companion object {
        /** 1 January 2026, 00:00 UTC: no answer was given before the app existed. */
        val EARLIEST: Instant = Instant.fromEpochMilliseconds(1_767_225_600_000L)

        /** 1 January 2100, 00:00 UTC. */
        val LATEST: Instant = Instant.fromEpochMilliseconds(4_102_444_800_000L)

        /** After this long, the next answer replaces what was learned, whatever it says. */
        val RENEW_AFTER: Duration = 1.hours
    }
}
