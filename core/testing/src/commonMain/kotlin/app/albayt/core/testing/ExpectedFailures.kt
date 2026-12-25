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
    val expected = ExpectedFailures()
    check(!Problems.spread) { "the net is already spread: a test spreads it only through expectingFailure" }
    Problems.spread(expected)
    val result = try {
        body(expected)
    } finally {
        Problems.spread(null)
    }
    if (expected.seen.isEmpty()) throw AssertionError("a failure was expected, and nothing reached the net")
    return result
}
