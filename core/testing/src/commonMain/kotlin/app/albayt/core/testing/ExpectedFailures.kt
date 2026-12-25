package app.albayt.core.testing

import app.albayt.core.common.ProblemReport
import app.albayt.core.common.Problems

/** What reached the net while a test expected a failure: the errors, in the order they came. */
class ExpectedFailures : ProblemReport {
    private val caught = mutableListOf<Throwable>()

    /** Every error handed to the one place: what a net took, and what code caught and typed as unexpected. */
    val seen: List<Throwable> get() = caught.toList()

    override fun unexpected(cause: Throwable) {
        caught += cause
    }
}

/**
 * How a test says "this failure is expected" (docs/testing/README.md, "The net").
 *
 * The app's net is not spread in a test, so an exception that nothing caught fails the test, as it always did. A
 * test that plants one on purpose, to see what the app then says, does its work inside [body]: there the net is
 * spread as it is in the running app, and what it takes is kept in [ExpectedFailures.seen] in place of a log line.
 * The work must run to its end inside [body] (`advanceUntilIdle()`), since the net is taken up again after it.
 *
 * Saying that a failure is expected is itself a claim, and it is checked: if nothing reached the net, the test
 * fails.
 */
inline fun <T> expectingFailure(body: (ExpectedFailures) -> T): T {
    lateinit var expected: ExpectedFailures
    val result = underTheNet { failures ->
        expected = failures
        body(failures)
    }
    if (expected.seen.isEmpty()) throw AssertionError("a failure was expected, and nothing reached the net")
    return result
}

/**
 * Runs [body] with the net spread as in the running app, and claims nothing: for a test of what the net does when
 * it has nothing to hand on, as when the app mended a failure by itself. A test that plants a failure and expects it
 * to be handed on says so with [expectingFailure].
 */
inline fun <T> underTheNet(body: (ExpectedFailures) -> T): T {
    val failures = ExpectedFailures()
    check(!Problems.spread) { "the net is already spread: a test spreads it only through expectingFailure" }
    Problems.spread(failures)
    try {
        return body(failures)
    } finally {
        Problems.spread(null)
    }
}
