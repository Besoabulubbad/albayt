package app.albayt.core.common

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.Volatile

/**
 * The one place that is told of a failure the code did not foresee (docs/specs/errors.md, part 1, point 2: "nothing
 * is logged"). Today it writes a line in the phone's log; the typed report of the specification's part 3 takes its
 * place, here and nowhere else.
 *
 * It is given the error itself and may keep only what holds no words: an error's message can name a page or a verse,
 * or hold something the person typed (the tracking plan's rule 12; `CrashWords` in `core:firebase`).
 */
fun interface ProblemReport {
    fun unexpected(cause: Throwable)
}

/**
 * One line in the phone's log for each failure, under the tag `albayt`: the kind of error it was (its class's name)
 * and nothing else. Never its message, and never the messages of what caused it.
 */
class LoggedProblems(private val write: (line: String) -> Unit = ::logProblem) : ProblemReport {
    override fun unexpected(cause: Throwable) = write("unexpected: ${kindOf(cause)}")

    private fun kindOf(error: Throwable): String = error::class.qualifiedName ?: error::class.simpleName ?: UNNAMED

    private companion object {
        const val UNNAMED = "an error with no name"
    }
}

/** Writes [line] in the phone's own log under the app's tag. */
internal expect fun logProblem(line: String)

/** The tag of every line the app writes in the phone's log. */
internal const val LOG_TAG = "albayt"

/**
 * The net under the app's work (docs/specs/errors.md, part 1, point 3: "what is not caught closes the app").
 *
 * The app spreads it once, as it starts ([spread]). From then on an exception that nothing caught, in a screen's
 * work ([underNet]) or in a scope that outlives the screens ([net]), no longer ends the process: it is handed to the
 * one place ([ProblemReport]) and the work's owner says that it failed. Where a person is in front of the work and
 * its screen has no words of its own, the shell says it ([unanswered]): nothing the net takes is silent.
 *
 * **Until it is spread, nothing is held back.** A test never spreads it, so an exception that nothing caught fails
 * the test as it always did; a test that plants one on purpose says so (`expectingFailure` in `core:testing`).
 *
 * Three things never stop in the net. A cancellation: a cancelled job stays cancelled. A failure whose thrower
 * said its kind ([AppFailure]): it is said as that cause, and is no surprise to write down. And what is not an
 * `Exception` (the phone out of memory, a fault in the machine under the code): nothing can safely go on after it.
 */
object Problems {

    @Volatile
    private var place: ProblemReport? = null

    /** Whether the net is spread. */
    val spread: Boolean get() = place != null

    /** Spreads the net over [report]; with null it is taken up again, which only a test does. */
    fun spread(report: ProblemReport?) {
        place = report
    }

    /** Where what a net took is handed, or null while no net is spread. */
    internal fun taking(): ProblemReport? = place

    /**
     * A failure the code caught and typed as [AppError.Unexpected]: its cause is handed to the one place, since no
     * screen shows it. Nothing is said before the app has started, nor of a failure whose cause is known, such as a
     * phone with no room: that is no surprise to write down.
     */
    fun caught(cause: Throwable) {
        if (Caught.of(cause) is Caught.Unforeseen) place?.unexpected(cause)
    }

    private val unsaid =
        MutableSharedFlow<Cause>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * The failures a net took and nobody on screen answered. The app's shell listens, and says each in a line over
     * whatever page is in front, so that nothing a net takes is silent: a press that did nothing has its sentence.
     * Only the newest waits to be said: three that fail at once are one line, not a pile.
     */
    val unanswered: SharedFlow<Cause> = unsaid.asSharedFlow()

    /**
     * [cause] was taken by a net for work a person is in front of, and its screen has no words of its own for it.
     * Never called for work behind the pages, which nobody waits for, nor by a screen that says its own failure.
     */
    fun unanswered(cause: Cause) {
        unsaid.tryEmit(cause)
    }
}

/**
 * Does [work] under the net and answers how it ended: null when it ended well, else the cause its owner says.
 *
 * - What nothing foresaw is handed to the one place, and the answer is [Cause.Unexpected].
 * - Where the caller says that doing the work twice can do no harm ([twiceIsSafe]), the same work is tried once
 *   more first, without a word; the answer is then that of the second try. The default is not to: only the caller
 *   knows whether its work may run twice. A first try that the second mended is no problem: it is handed to
 *   nobody, and nothing is said or counted of it.
 * - A failure whose thrower said its kind ([AppFailure]) answers that cause, and is not tried again from here.
 * - A cancellation is thrown on, and so is everything while no net is spread ([Problems]).
 */
suspend fun underNet(twiceIsSafe: Boolean = false, work: suspend () -> Unit): Cause? {
    if (!twiceIsSafe) return taken(work, last = true)
    val first = taken(work, last = false)
    return if (first == Cause.Unexpected) taken(work, last = true) else first
}

/**
 * One try of [work]: null when it ended well, else the cause the net took it for. What the net lets by is thrown.
 * Only the [last] try's unexpected failure is handed to the one place: one that is tried again is not yet a problem.
 */
private suspend fun taken(work: suspend () -> Unit, last: Boolean): Cause? = try {
    work()
    null
} catch (thrown: Exception) {
    val report = Problems.taking()
    val cause = causeOf(Caught.of(thrown))
    // A cancellation has no cause; and nothing is held back while no net is spread.
    if (report == null || cause == null) throw thrown
    if (cause == Cause.Unexpected && last) report.unexpected(thrown)
    cause
}

/**
 * The same net for a scope that outlives the screens (the player's, the updater's): put in the scope's context, it
 * takes what no `launch` of that scope caught. A scope has no screen, so [said] is where its owner makes its own
 * state say that it failed, with the cause.
 *
 * A handler is never given a cancellation. What is not an `Exception`, and everything while no net is spread, is
 * thrown on to where it went before there was a net.
 */
fun net(said: (Cause) -> Unit = {}): CoroutineExceptionHandler = CoroutineExceptionHandler { _, thrown ->
    val report = Problems.taking()
    if (thrown !is Exception || report == null) throw thrown
    when (val caught = Caught.of(thrown)) {
        is Caught.Cancelled -> Unit
        is Caught.Known -> said(causeOf(caught.error))
        is Caught.Unforeseen -> {
            report.unexpected(thrown)
            said(Cause.Unexpected)
        }
    }
}
