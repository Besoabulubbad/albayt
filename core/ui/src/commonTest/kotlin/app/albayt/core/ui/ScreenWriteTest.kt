package app.albayt.core.ui

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A write outlives its page (docs/specs/errors.md, "A write outlives its page"). Work a screen starts with `write`
 * is done though the page closes before it has begun on its own thread; work started with `launch` ends with the
 * page. A write's failure is told to its page while the page stands, and by the shell once it is gone; and a write is
 * never made twice.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenWriteTest {

    private data class PageState(val problem: Problem? = null) : UiState
    private sealed interface PageIntent : UiIntent {
        data class Keep(val work: suspend () -> Unit) : PageIntent
        data class Read(val work: suspend () -> Unit) : PageIntent
    }
    private object NoEffect : UiEffect

    private class PageViewModel : ScreenViewModel<PageState, PageIntent, NoEffect>(PageState()) {
        override fun handle(intent: PageIntent) {
            when (intent) {
                is PageIntent.Keep -> write(work = intent.work)
                is PageIntent.Read -> launch(work = intent.work)
            }
        }

        override fun failed(cause: Cause) = setState { copy(problem = Problem.of(cause)) }
    }

    private val pages = ViewModelStore()

    private fun page(): PageViewModel = PageViewModel().also { pages.put("page", it) }

    @Test
    fun a_write_is_done_though_its_page_closed_before_it_began_and_a_read_ends_with_its_page() = runAppTest {
        // The app's shape: what is kept is written on a thread of its own, which has not begun at the press.
        val ownThread = StandardTestDispatcher(testScheduler)
        var written = false
        var read = false

        page().onIntent(PageIntent.Keep { withContext(ownThread) { written = true } })
        pages.clear()
        advanceUntilIdle()
        assertTrue(written, "the press asked for it: it is kept, though the page is gone")

        page().onIntent(PageIntent.Read { withContext(ownThread) { read = true } })
        pages.clear()
        advanceUntilIdle()
        assertFalse(read, "nobody is left to read for")
    }

    @Test
    fun a_write_that_fails_is_told_to_its_page_while_the_page_stands_and_is_not_made_twice() = runAppTest {
        val heard = mutableListOf<Cause>()
        val shell = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val page = page()
        var tries = 0
        expectingFailure { failures ->
            page.onIntent(
                PageIntent.Keep {
                    tries++
                    error("the phone is full")
                },
            )
            advanceUntilIdle()
            assertEquals(listOf("the phone is full"), failures.seen.map { it.message }, "handed to the one place")
        }
        assertEquals(Problem.NeedsPerson(Cause.Unexpected), page.state.value.problem, "the page says it")
        assertEquals(1, tries, "a write is never tried a second time by itself")
        assertEquals(emptyList(), heard, "no second line from the shell")
        shell.cancel()
    }

    @Test
    fun a_write_that_fails_after_its_page_closed_is_said_by_the_shell() = runAppTest {
        val ownThread = StandardTestDispatcher(testScheduler)
        val heard = mutableListOf<Cause>()
        val shell = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            Problems.unanswered.collect { heard += it }
        }
        val page = page()
        expectingFailure { failures ->
            page.onIntent(PageIntent.Keep { withContext(ownThread) { error("the phone is full") } })
            pages.clear()
            advanceUntilIdle()
            assertEquals(listOf("the phone is full"), failures.seen.map { it.message }, "handed to the one place")
        }
        assertEquals(listOf(Cause.Unexpected), heard, "there is no page left to say it: the shell does")
        assertNull(page.state.value.problem, "and the page that is gone is told nothing")
        shell.cancel()
    }
}
