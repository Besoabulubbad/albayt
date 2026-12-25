package app.albayt.core.ui

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.ProblemReport
import app.albayt.core.common.Problems
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The net under a screen's work (docs/specs/errors.md, version 1): a planted exception shows the screen's own
 * "something the app did not expect" and does not end the process; a cancelled job stays cancelled; and in a test
 * that did not plant it, the exception still fails the test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenNetTest {

    private data class PageState(val text: String? = null, val problem: Problem? = null) : UiState
    private sealed interface PageIntent : UiIntent {
        data class Read(val work: suspend () -> String, val twiceIsSafe: Boolean = false) : PageIntent
    }
    private object NoEffect : UiEffect

    private class PageViewModel : ScreenViewModel<PageState, PageIntent, NoEffect>(PageState()) {
        var last: Job? = null

        override fun handle(intent: PageIntent) {
            when (intent) {
                is PageIntent.Read -> last = launch(intent.twiceIsSafe) {
                    val text = intent.work()
                    setState { copy(text = text, problem = null) }
                }
            }
        }

        override fun failed(cause: Cause) = setState { copy(problem = Problem.of(cause)) }
    }

    /** A screen that has no words of its own for a failure: it does not override `failed`. */
    private class SilentViewModel : ScreenViewModel<PageState, PageIntent, NoEffect>(PageState()) {
        override fun handle(intent: PageIntent) {
            when (intent) {
                is PageIntent.Read -> launch(intent.twiceIsSafe) {
                    val text = intent.work()
                    setState { copy(text = text) }
                }
            }
        }
    }

    @Test
    fun a_failure_no_screen_answers_is_handed_to_the_shell_to_be_said() = runAppTest {
        val heard = mutableListOf<Cause>()
        val listening = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val page = SilentViewModel()
        expectingFailure {
            page.onIntent(PageIntent.Read({ error("a press that did nothing") }))
            advanceUntilIdle()
        }
        assertEquals(listOf(Cause.Unexpected), heard, "nothing the net takes is silent")
        // A failure that says its kind is said as that cause.
        spreading {
            page.onIntent(PageIntent.Read({ throw AppFailure(AppError.Offline) }))
            advanceUntilIdle()
        }
        assertEquals(listOf(Cause.Unexpected, Cause.Offline), heard)
        listening.cancel()
    }

    @Test
    fun a_screen_that_says_its_own_failure_hands_nothing_to_the_shell() = runAppTest {
        val heard = mutableListOf<Cause>()
        val listening = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val page = PageViewModel()
        expectingFailure {
            page.onIntent(PageIntent.Read({ error("the page says this itself") }))
            advanceUntilIdle()
        }
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), page.state.value.problem)
        assertEquals(emptyList(), heard, "no second line")
        listening.cancel()
    }

    @Test
    fun work_the_net_mended_by_itself_is_never_said() = runAppTest {
        val heard = mutableListOf<Cause>()
        val listening = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val page = SilentViewModel()
        var tries = 0
        spreading {
            page.onIntent(PageIntent.Read({ if (++tries == 1) error("the first try") else "read" }, twiceIsSafe = true))
            advanceUntilIdle()
        }
        assertEquals("read", page.state.value.text)
        assertEquals(emptyList(), heard)
        listening.cancel()
    }

    @Test
    fun a_planted_exception_shows_the_unexpected_state_and_does_not_end_the_process() = runAppTest {
        val page = PageViewModel()
        val planted = IllegalStateException("page 44")
        expectingFailure { failures ->
            page.onIntent(PageIntent.Read({ throw planted }))
            advanceUntilIdle()
            assertEquals(listOf(planted.message), failures.seen.map { it.message }, "handed to the one place")
        }
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), page.state.value.problem)
        // The process goes on, and so does the screen: the next work is done.
        page.onIntent(PageIntent.Read({ "read" }))
        advanceUntilIdle()
        assertEquals(PageState(text = "read"), page.state.value)
    }

    @Test
    fun an_exception_the_test_did_not_plant_still_fails_the_test() {
        assertFalse(Problems.spread, "a test never spreads the net by itself")
        val failure = assertFailsWith<Throwable> {
            runAppTest {
                val page = PageViewModel()
                page.onIntent(PageIntent.Read({ error("a real fault in the code under test") }))
                advanceUntilIdle()
            }
        }
        val told = generateSequence(failure) { it.cause }.flatMap { listOf(it) + it.suppressedExceptions }
        assertTrue(told.any { it.message == "a real fault in the code under test" }, "the test fails with the fault")
    }

    @Test
    fun saying_that_a_failure_is_expected_when_none_comes_fails_the_test() = runAppTest {
        val page = PageViewModel()
        assertFailsWith<AssertionError> {
            expectingFailure {
                page.onIntent(PageIntent.Read({ "read" }))
                advanceUntilIdle()
            }
        }
        assertFalse(Problems.spread, "the net is taken up again, whatever happened")
    }

    @Test
    fun a_cancelled_job_stays_cancelled_and_nothing_is_said() = runAppTest {
        val page = PageViewModel()
        var runs = 0
        val seen = spreading {
            page.onIntent(
                PageIntent.Read(
                    work = {
                        runs++
                        awaitCancellation()
                    },
                    twiceIsSafe = true,
                ),
            )
            advanceUntilIdle()
            page.last?.cancel()
            advanceUntilIdle()
        }
        assertTrue(page.last?.isCancelled == true)
        assertEquals(1, runs, "cancelled work is not tried once more")
        assertEquals(emptyList(), seen, "a cancellation is not written down")
        assertNull(page.state.value.problem, "a cancellation is no failure")
    }

    @Test
    fun the_same_work_is_tried_once_more_by_itself_only_where_the_caller_said_it_is_safe() = runAppTest {
        val page = PageViewModel()
        var tries = 0
        val failsOnce: suspend () -> String = { if (++tries == 1) error("the first try") else "read" }
        val handed = spreading {
            page.onIntent(PageIntent.Read(failsOnce, twiceIsSafe = true))
            advanceUntilIdle()
        }
        assertEquals(PageState(text = "read"), page.state.value, "the second try mended it, and nothing was said")
        assertEquals(2, tries)
        assertEquals(emptyList(), handed, "what the app mended by itself is no problem: it is handed to nobody")

        tries = 0
        expectingFailure {
            page.onIntent(PageIntent.Read(failsOnce))
            advanceUntilIdle()
        }
        assertEquals(1, tries, "by default the work is not done twice")
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), page.state.value.problem)
    }

    @Test
    fun a_failure_thrown_with_its_kind_reaches_the_screen_as_that_cause() = runAppTest {
        val page = PageViewModel()
        val seen = spreading {
            page.onIntent(PageIntent.Read({ throw AppFailure(AppError.NotFound("a collection")) }))
            advanceUntilIdle()
        }
        assertEquals(Problem.NotHere(Cause.Gone), page.state.value.problem)
        assertEquals(emptyList(), seen, "a failure that says its kind is not written down as a surprise")
    }

    /** Spreads the net for [body], as the running app has it, and answers what was handed to the one place. */
    private inline fun spreading(body: () -> Unit): List<Throwable> {
        val seen = mutableListOf<Throwable>()
        Problems.spread(ProblemReport { seen += it })
        try {
            body()
        } finally {
            Problems.spread(null)
        }
        return seen
    }
}
