package app.albayt.core.common

import kotlinx.coroutines.CancellationException
import kotlin.time.Duration

/**
 * Why an operation failed, in terms a screen can map to a `ScreenState`: [Offline] becomes the offline
 * state, everything else the error state. Messages are never carried here; the UI picks a resource by type.
 *
 * Each kind has exactly one of the nine causes a person can understand ([causeOf]), and a cause has one sentence
 * everywhere (`Problem.lines` in `core:ui`; docs/specs/errors.md).
 */
sealed interface AppError {
    /** No connectivity, or the request timed out. */
    data object Offline : AppError

    /**
     * The server answered with an error. [retryAfter] is how long it asked to be left alone, when it said so:
     * nothing asks it again sooner ([tryAgain]).
     */
    data class Remote(val code: Int, val detail: String? = null, val retryAfter: Duration? = null) : AppError

    /** The thing asked for does not exist (any more). */
    data class NotFound(val id: String) : AppError

    /** The user has not allowed what the operation needs (for example location); the UI offers the alternative. */
    data object PermissionDenied : AppError

    /** The phone has no room for what the operation writes: a file, or the person's own things. */
    data object NoRoom : AppError

    /** The input broke a rule before leaving the device. */
    data class Validation(val reason: String) : AppError

    /**
     * Anything unforeseen; the cause is logged, never shown. It is logged by being made through [unexpected], which
     * hands it to the one place ([Problems]); a failure that has no cause to hand on is made here directly.
     */
    data class Unexpected(val cause: Throwable? = null) : AppError
}

/** Success or an [AppError]. Preferred over exceptions across the domain boundary. */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>

    val isSuccess: Boolean get() = this is Success
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

inline fun <T, R> AppResult<T>.fold(onSuccess: (T) -> R, onFailure: (AppError) -> R): R = when (this) {
    is AppResult.Success -> onSuccess(value)
    is AppResult.Failure -> onFailure(error)
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.value

fun <T> AppResult<T>.errorOrNull(): AppError? = (this as? AppResult.Failure)?.error

/**
 * Runs [block] and wraps any exception as the failure it is ([failureOf]: [AppError.Unexpected], unless its thrower
 * said more), rethrowing [CancellationException] so structured concurrency keeps working. Callers that know better
 * map specific exceptions before reaching this.
 */
inline fun <T> runCatchingApp(block: () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    AppResult.Failure(failureOf(e))
}

/**
 * What a caught exception is as a failure: the kind its thrower gave it ([AppFailure]), else [AppError.Unexpected]
 * with its cause handed to the one place. A cancellation is no failure and is thrown on.
 */
fun failureOf(caught: Throwable): AppError = when (val kind = Caught.of(caught)) {
    is Caught.Cancelled -> throw caught
    is Caught.Known -> kind.error
    is Caught.Unforeseen -> unexpected(caught)
}

/**
 * [AppError.Unexpected] for [cause], which is handed to the one place that writes such causes down ([Problems]).
 * Every failure of that kind that has a cause is made here, so that its comment is true.
 */
fun unexpected(cause: Throwable): AppError.Unexpected {
    Problems.caught(cause)
    return AppError.Unexpected(cause)
}
