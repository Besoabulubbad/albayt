package app.albayt.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The net (docs/specs/errors.md, version 1): what nothing caught does not end the app, is handed to one place, and
 * its owner says that it failed. And what the net never holds back: a cancellation, anything before the app has
 * spread it, and what is not an `Exception`.
 */
class ProblemsTest {

    private val seen = mutableListOf<Throwable>()

    private fun spread() = Problems.spread(ProblemReport { seen += it })

    @AfterTest
    fun takeUpTheNet() = Problems.spread(null)

    // The one place

    @Test
    fun the_log_line_says_the_kind_of_error_and_never_its_words() {
        val lines = mutableListOf<String>()
        val typed = "ما كتبه القارئ"
        val under = RuntimeException("collection: $typed")
        val error = IllegalStateException("page 44, verse 2:255, searched: $typed", under)
        LoggedProblems(lines::add).unexpected(error)
        // The same kind has one name on Android and another on the iPhone.
        val kinds = lines.map { it.replace("java.lang", "kotlin") }
        assertEquals(listOf("unexpected: kotlin.IllegalStateException"), kinds)
        val line = lines.single()
        listOf("44", "2:255", typed, "page", "verse", "collection", "RuntimeException").forEach { word ->
            assertFalse(word in line, "«$word» is in the line: $line")
        }
    }

    @Test
    fun the_tag_of_the_log_is_the_app_s() {
        assertEquals("albayt", LOG_TAG)
    }

    @Test
    fun the_place_that_says_nothing_says_nothing() {
        NoProblemReport.unexpected(IllegalStateException("boom"))
    }

    // A screen's work, and the shell's: underNet

    @Test
    fun until_the_app_spreads_the_net_an_exception_goes_on_as_it_always_did() = runTest {
        assertFalse(Problems.spread)
        val thrown = IllegalStateException("boom")
        assertSame(thrown, assertFailsWith<IllegalStateException> { underNet { throw thrown } })
        assertSame(thrown, assertFailsWith<IllegalStateException> { underNet(twiceIsSafe = true) { throw thrown } })
        val known = AppFailure(AppError.Offline)
        assertSame(known, assertFailsWith<AppFailure> { underNet { throw known } })
    }

    @Test
    fun what_nothing_caught_is_handed_to_the_one_place_and_answered_as_unexpected() = runTest {
        spread()
        val thrown = IndexOutOfBoundsException("3")
        assertEquals(Cause.Unexpected, underNet { throw thrown })
        assertEquals(listOf<Throwable>(thrown), seen)
    }

    @Test
    fun work_that_ends_well_answers_nothing_and_says_nothing() = runTest {
        spread()
        var done = 0
        assertNull(underNet(twiceIsSafe = true) { done++ })
        assertEquals(1, done, "work that ends well is done once")
        assertEquals(emptyList(), seen)
    }

    @Test
    fun a_cancellation_is_never_caught() = runTest {
        spread()
        assertFailsWith<CancellationException> { underNet(twiceIsSafe = true) { throw CancellationException("stop") } }
        assertEquals(emptyList(), seen)
    }

    @Test
    fun a_cancelled_job_stays_cancelled_and_is_not_done_again() = runTest {
        spread()
        var runs = 0
        var answered = false
        val job = launch {
            underNet(twiceIsSafe = true) {
                runs++
                awaitCancellation()
            }
            answered = true
        }
        advanceUntilIdle()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertEquals(1, runs, "cancelled work is not tried once more")
        assertFalse(answered, "nothing runs after the cancellation")
        assertEquals(emptyList(), seen, "a cancellation is not written down")
    }

    @Test
    fun the_same_work_is_tried_once_more_only_where_the_caller_said_twice_is_safe() = runTest {
        spread()
        var runs = 0
        // By default: once, and it is said.
        assertEquals(Cause.Unexpected, underNet { if (++runs == 1) error("the first try") })
        assertEquals(1, runs)
        // Said to be safe: the second try is made without a word, and its end is the answer.
        runs = 0
        assertNull(underNet(twiceIsSafe = true) { if (++runs == 1) error("the first try") })
        assertEquals(2, runs)
        // Twice is all: a third try is never made.
        runs = 0
        assertEquals(Cause.Unexpected, underNet(twiceIsSafe = true) { error("try ${++runs}") })
        assertEquals(2, runs)
        assertEquals(2, seen.size, "a first try that the second mended is handed to nobody: it is no problem")
        assertEquals(listOf("the first try", "try 2"), seen.map { it.message }, "what is handed on is the last try")
    }

    @Test
    fun a_failure_thrown_with_its_kind_is_said_as_that_cause_and_is_no_surprise() = runTest {
        spread()
        var runs = 0
        val cause = underNet(twiceIsSafe = true) {
            runs++
            throw AppFailure(AppError.Offline)
        }
        assertEquals(Cause.Offline, cause)
        assertEquals(1, runs, "trying at once cannot bring a connection back")
        assertEquals(emptyList(), seen)
    }

    @Test
    fun what_is_not_an_exception_is_never_held_back() = runTest {
        spread()
        val fault = AssertionError("a fault under the code")
        assertSame(fault, assertFailsWith<AssertionError> { underNet(twiceIsSafe = true) { throw fault } })
        assertEquals(emptyList(), seen)
    }

    // What nobody on screen answered

    @Test
    fun of_the_failures_nobody_answered_only_the_newest_waits_to_be_said() = runTest {
        val said = mutableListOf<Cause>()
        // Three fail at once, before the shell has looked.
        val shell = launch(start = CoroutineStart.LAZY) { Problems.unanswered.collect { said += it } }
        shell.start()
        runCurrent()
        Problems.unanswered(Cause.Unexpected)
        Problems.unanswered(Cause.Offline)
        Problems.unanswered(Cause.Storage)
        advanceUntilIdle()
        assertEquals(listOf(Cause.Storage), said, "one line, not a pile: the newest takes the others' place")
        // One at a time, each is said.
        Problems.unanswered(Cause.Unexpected)
        advanceUntilIdle()
        Problems.unanswered(Cause.Unexpected)
        advanceUntilIdle()
        assertEquals(listOf(Cause.Storage, Cause.Unexpected, Cause.Unexpected), said)
        shell.cancel()
    }

    @Test
    fun with_no_shell_listening_a_failure_nobody_answered_waits_for_nobody() = runTest {
        Problems.unanswered(Cause.Unexpected)
        val said = mutableListOf<Cause>()
        val shell = launch { Problems.unanswered.collect { said += it } }
        advanceUntilIdle()
        assertEquals(emptyList(), said, "a line is for the page in front now, not for a later one")
        shell.cancel()
    }

    // A scope that outlives the screens: net

    @Test
    fun under_a_scope_what_nothing_caught_is_said_by_its_owner_and_the_scope_lives_on() = runTest {
        spread()
        val said = mutableListOf<Cause>()
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + net { said += it })
        val thrown = IllegalStateException("the media session cannot be reached")
        scope.launch { throw thrown }
        advanceUntilIdle()
        assertEquals(listOf(Cause.Unexpected), said)
        assertEquals(listOf<Throwable>(thrown), seen)
        // The next piece of work runs: the scope was not ended by the failure.
        var ran = false
        scope.launch { ran = true }
        advanceUntilIdle()
        assertTrue(ran)
        // A failure that says its kind is said as that cause, and not written down as a surprise.
        scope.launch { throw AppFailure(AppError.Remote(code = 503)) }
        advanceUntilIdle()
        assertEquals(listOf(Cause.Unexpected, Cause.Service), said)
        assertEquals(1, seen.size)
    }

    @Test
    fun under_a_scope_a_cancelled_job_stays_cancelled_and_nothing_is_said() = runTest {
        spread()
        val said = mutableListOf<Cause>()
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + net { said += it })
        val job = scope.launch { awaitCancellation() }
        advanceUntilIdle()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertEquals(emptyList(), said)
        assertEquals(emptyList(), seen)
    }

    @Test
    fun a_scope_s_net_holds_nothing_back_before_the_app_has_spread_it_nor_what_is_no_exception() {
        val said = mutableListOf<Cause>()
        val handler = net { said += it }
        val thrown = IllegalStateException("boom")
        // Thrown on from the handler, the error goes where it went before there was a net.
        val before = assertFailsWith<IllegalStateException> { handler.handleException(EmptyCoroutineContext, thrown) }
        assertSame(thrown, before)
        spread()
        val fault = AssertionError("a fault under the code")
        assertSame(fault, assertFailsWith<AssertionError> { handler.handleException(EmptyCoroutineContext, fault) })
        assertEquals(emptyList(), said)
        assertEquals(emptyList(), seen)
    }
}
