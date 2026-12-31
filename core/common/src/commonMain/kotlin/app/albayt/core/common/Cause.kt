package app.albayt.core.common

import kotlinx.coroutines.CancellationException

/**
 * The nine causes a person can understand (docs/specs/errors.md, part 2). One cause is said in one sentence
 * everywhere, and a cause is never guessed: code that cannot tell two of them apart says [Unexpected].
 *
 * [code] is the cause's name where it is written down for the owner (the specification's part 3): one of a closed
 * list, never free text.
 */
enum class Cause(val code: String) {
    /** The phone has no connection when one is needed. */
    Offline("offline"),

    /** The connection was lost while something was under way. */
    Lost("lost"),

    /** Our function, or a host the app fetches from, refused or answered with an error. */
    Service("service"),

    /** Not enough room on the phone: a file, or the person's own things, cannot be written. */
    Storage("storage"),

    /** A file that arrived damaged, or one kept on the phone that no longer reads. */
    File("file"),

    /** The person, or the phone's rules, did not allow what the task needs. */
    Permission("permission"),

    /** Any failure the code did not foresee. */
    Unexpected("unexpected"),

    /** What was asked for is no longer there. */
    Gone("gone"),

    /** What the phone keeps cannot be opened: made by a newer version, or damaged. */
    Kept("kept"),
}

/**
 * The cause of a failure the code typed. It has no `else`: a new kind of [AppError] does not compile until it is
 * given its cause.
 *
 * [AppError.Validation] is a file that did not pass its check: the one place that makes it today is the store of
 * the Mushaf's page fonts, for a font that arrived damaged.
 */
fun causeOf(error: AppError): Cause = when (error) {
    AppError.Offline -> Cause.Offline
    is AppError.Remote -> Cause.Service
    is AppError.NotFound -> Cause.Gone
    AppError.PermissionDenied -> Cause.Permission
    AppError.NoRoom -> Cause.Storage
    is AppError.Validation -> Cause.File
    is AppError.Unexpected -> Cause.Unexpected
}

/**
 * A failure thrown where a result cannot be returned (inside a flow, a transaction, a callback) by code that knows
 * why it failed. It carries the kind and no words, so nothing typed or read can travel in it.
 */
class AppFailure(val error: AppError) : Exception()

/** What a `catch` of everything holds. It is one of three kinds, and each has its answer in [causeOf]. */
sealed interface Caught {
    /** The work was cancelled. That is no failure: it is thrown on, never said and never written down. */
    data class Cancelled(val cancellation: CancellationException) : Caught

    /** Code that knew why it failed threw it ([AppFailure]), or the phone itself said why: it is full. */
    data class Known(val error: AppError) : Caught

    /** Nothing foresaw it. */
    data class Unforeseen(val thrown: Throwable) : Caught

    companion object {
        fun of(thrown: Throwable): Caught = when (thrown) {
            is CancellationException -> Cancelled(thrown)
            is AppFailure -> Known(thrown.error)
            else -> if (saysNoRoom(thrown)) Known(AppError.NoRoom) else Unforeseen(thrown)
        }
    }
}

/** The cause of what was caught, with no `else`; null for a cancellation, which has none. */
fun causeOf(caught: Caught): Cause? = when (caught) {
    is Caught.Cancelled -> null
    is Caught.Known -> causeOf(caught.error)
    is Caught.Unforeseen -> Cause.Unexpected
}

/**
 * A failure as a screen shows it (docs/specs/errors.md, "Solve it first, say it only when it cannot be solved").
 * The app solves a problem by itself where it can, and says a cause's line with its button only when it cannot, so
 * a failure on screen is in one of three forms, and each has its own words (`core:ui`, `Problem.lines`).
 */
sealed interface Problem {
    val cause: Cause

    /**
     * The app is solving it by itself and goes on when it can: the design's own line for that and no button, since
     * there is nothing for the person to do. A screen reader is told once, not at each new try. A cause that is
     * solved quickly and quietly has no line here, and nothing is shown for it.
     */
    data class BeingSolved(override val cause: Cause) : Problem

    /**
     * The app cannot solve it, and the person can: the cause's line with its button. [again] says that trying again
     * has already failed once more, which changes what is worth saying.
     */
    data class NeedsPerson(override val cause: Cause, val again: Boolean = false) : Problem

    /** It cannot be solved from where the person stands: the cause's line and the way back. */
    data class NotHere(override val cause: Cause) : Problem

    companion object {
        /**
         * The form a failure takes when nothing is solving it. What is gone cannot be brought back from its page;
         * every other cause leaves the person something to do.
         */
        fun of(cause: Cause, again: Boolean = false): Problem = when (cause) {
            Cause.Gone -> NotHere(cause)
            Cause.Offline,
            Cause.Lost,
            Cause.Service,
            Cause.Storage,
            Cause.File,
            Cause.Permission,
            Cause.Unexpected,
            Cause.Kept,
            -> NeedsPerson(cause, again)
        }

        fun of(error: AppError, again: Boolean = false): Problem = of(causeOf(error), again)
    }
}
