package app.albayt.core.common

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * How the app tries again by itself (docs/specs/errors.md, "Solve it first, say it only when it cannot be solved").
 * The numbers are a start, to be set from what the first month shows.
 */
object TryAgain {
    /**
     * The tries in all for a cause that a little time can mend: no connection, a connection that was cut, a service
     * that refused or was unwell. The first and two more, as a surah's download has always tried.
     */
    const val TRIES = 3

    /** The wait before the second try. Each later wait is twice the one before: 2 seconds, then 4. */
    val FIRST_WAIT: Duration = 2.seconds

    /**
     * The tries in all for a cause that time does not mend but a second try may: a file that arrived damaged is
     * fetched once more, and what nothing foresaw is done once more. At once, with no wait.
     */
    const val TRIES_AT_ONCE = 2

    /**
     * The least wait after a service said "too many requests" (HTTP 429) without saying for how long. Our own
     * function counts its limit by the minute, so nothing sooner than a minute is known to be allowed.
     */
    val REFUSED_WAIT: Duration = 60.seconds

    /**
     * The longest single wait a caller accepts when it does not say: the longest of the growing waits. A service
     * that asks to be left alone for longer is not waited for unasked; the tries end there, and the caller says so.
     */
    val PATIENCE: Duration = FIRST_WAIT * (1 shl (TRIES - 2))

    /** HTTP's "too many requests". */
    const val TOO_MANY_REQUESTS = 429
}

/**
 * A try that failed, as [tryAgain] reads it: its [cause], and the soonest the same thing may be asked again
 * ([notBefore], from now), which only a service that refused says.
 */
data class FailedTry(val cause: Cause, val notBefore: Duration = Duration.ZERO)

/**
 * A typed failure as a failed try. A service's refusal says how long to leave it alone: what it asked for
 * ([AppError.Remote.retryAfter]), or [TryAgain.REFUSED_WAIT] after "too many requests" with no time given.
 */
fun AppError.asFailedTry(): FailedTry {
    val refusal = this as? AppError.Remote ?: return FailedTry(causeOf(this))
    val unsaid = if (refusal.code == TryAgain.TOO_MANY_REQUESTS) TryAgain.REFUSED_WAIT else Duration.ZERO
    return FailedTry(Cause.Service, refusal.retryAfter ?: unsaid)
}

/**
 * Does [work], and while it fails for a cause that trying again can mend, tries again a few times by itself,
 * quietly. It answers the first success, or the last failure once it has given up; what the person is told then is
 * the caller's to say. [failed] reads a result: null for one that is no failure.
 *
 * **Only for work that can safely be done twice**: a read, a fetch that starts over or goes on from where it
 * stopped. Never for a write that would be made twice.
 *
 * - No connection, a connection that was cut, a service that refused: [TryAgain.TRIES] tries, each wait twice the
 *   one before.
 * - A damaged file, or what nothing foresaw: once more, at once ([TryAgain.TRIES_AT_ONCE]).
 * - A refused leave, a full phone, a thing that is gone, kept data that cannot be opened: it gives up at once,
 *   since trying cannot mend them.
 * - **Never faster than a service's refusal allows** ([FailedTry.notBefore]). When that is longer than the caller's
 *   [patience], the tries end at once: it is never tried sooner instead.
 *
 * The waits are `delay`s, so a test's own clock runs them.
 */
suspend fun <T> tryAgain(
    patience: Duration = TryAgain.PATIENCE,
    failed: (T) -> FailedTry?,
    work: suspend () -> T,
): T {
    var tried = 0
    var wait = TryAgain.FIRST_WAIT
    while (true) {
        val result = work()
        tried++
        val failure = failed(result) ?: return result
        val next = waitBefore(failure, tried, wait)
        if (next == null || next > patience) return result
        delay(next)
        if (next > Duration.ZERO) wait *= 2
    }
}

/** [tryAgain] for work that answers an [AppResult]: a failure is read by its kind ([asFailedTry]). */
suspend fun <T> tryAgain(
    patience: Duration = TryAgain.PATIENCE,
    work: suspend () -> AppResult<T>,
): AppResult<T> = tryAgain(patience, failed = { it.errorOrNull()?.asFailedTry() }, work = work)

/**
 * How long to wait before trying again after [failure], the try numbered [tried]; null to give up. It has no
 * `else`: a new cause does not compile until it is said whether trying can mend it.
 */
internal fun waitBefore(failure: FailedTry, tried: Int, growing: Duration): Duration? = when (failure.cause) {
    Cause.Permission, Cause.Storage, Cause.Gone, Cause.Kept -> null
    Cause.File, Cause.Unexpected -> Duration.ZERO.takeIf { tried < TryAgain.TRIES_AT_ONCE }
    Cause.Offline, Cause.Lost -> growing.takeIf { tried < TryAgain.TRIES }
    Cause.Service -> maxOf(growing, failure.notBefore).takeIf { tried < TryAgain.TRIES }
}

/**
 * Does [work], and while it answers that the connection is not there ([Cause.Offline]) or was cut ([Cause.Lost]),
 * does it again each time the connection is back, with no press from the person. It answers the first result that
 * is neither; until then it waits, and the caller's coroutine is the way to stop waiting. [cause] reads a result:
 * null for one that is no failure.
 *
 * [connected] is the phone's word on its connection, now and at each change (`NetworkInfo.connected` in
 * `core:platform`). "Back" means that it was seen gone and then seen there again, or seen there for the first time
 * after having been seen gone: a phone that says it is connected throughout, while the work says otherwise, is not
 * asked again in a loop. The watching begins before the first try, so a connection that returns while the work is
 * still failing is not missed.
 *
 * [onWaiting] is called each time the wait begins: there the caller says that it is being solved
 * ([Problem.BeingSolved]).
 *
 * Like [tryAgain], only for work that can safely be done twice.
 */
suspend fun <T> whenConnectionIsBack(
    connected: Flow<Boolean>,
    cause: (T) -> Cause?,
    onWaiting: () -> Unit = {},
    work: suspend () -> T,
): T = coroutineScope {
    val returns = MutableStateFlow(0)
    // Undispatched: it is listening before the first try is made.
    val watching = launch(start = CoroutineStart.UNDISPATCHED) {
        var last: Boolean? = null
        connected.collect { now ->
            if (now && last == false) returns.update { it + 1 }
            last = now
        }
    }
    try {
        untilConnected(returns, cause, onWaiting, work)
    } finally {
        watching.cancel()
    }
}

/** [whenConnectionIsBack] for work that answers an [AppResult]: a failure is read by its kind ([causeOf]). */
suspend fun <T> whenConnectionIsBack(
    connected: Flow<Boolean>,
    onWaiting: () -> Unit = {},
    work: suspend () -> AppResult<T>,
): AppResult<T> = whenConnectionIsBack(
    connected = connected,
    cause = { result -> result.errorOrNull()?.let { error -> causeOf(error) } },
    onWaiting = onWaiting,
    work = work,
)

private suspend fun <T> untilConnected(
    returns: StateFlow<Int>,
    cause: (T) -> Cause?,
    onWaiting: () -> Unit,
    work: suspend () -> T,
): T {
    while (true) {
        val before = returns.value
        val result = work()
        val why = cause(result)
        if (why != Cause.Offline && why != Cause.Lost) return result
        onWaiting()
        returns.first { it > before }
    }
}
