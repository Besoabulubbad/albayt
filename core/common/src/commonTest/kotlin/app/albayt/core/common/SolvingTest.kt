package app.albayt.core.common

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The two tools the app solves a problem with before it says one (docs/specs/errors.md, "Solve it first, say it only
 * when it cannot be solved"), on the test's own clock: each try is noted with the moment it was made.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SolvingTest {

    /** Work that fails with [failures] in turn, then succeeds; [at] is the moment of each try, in seconds. */
    private class Work(private val scope: TestScope, vararg failures: AppError) {
        private val left = failures.toMutableList()
        val at = mutableListOf<Long>()

        @Suppress("RedundantSuspendModifier") // it stands for work that suspends
        suspend fun run(): AppResult<String> {
            at += scope.currentTime / MILLIS
            return if (left.isEmpty()) AppResult.Success("done") else AppResult.Failure(left.removeAt(0))
        }
    }

    /**
     * The same for work that says its cause itself: no kind of [AppError] says a cut connection, a full phone or
     * kept data that cannot be opened yet. Null is a success.
     */
    private class Causes(private val scope: TestScope, vararg failures: Cause) {
        private val left = failures.toMutableList()
        val at = mutableListOf<Long>()

        @Suppress("RedundantSuspendModifier")
        suspend fun run(): Cause? {
            at += scope.currentTime / MILLIS
            return if (left.isEmpty()) null else left.removeAt(0)
        }
    }

    private suspend fun again(work: Causes): Cause? = tryAgain(failed = { it?.let(::FailedTry) }, work = work::run)

    private val unwell = AppError.Remote(code = 503)
    private val tooMany = AppError.Remote(code = 429)

    // tryAgain

    @Test
    fun the_numbers_are_the_ones_the_page_says() {
        assertEquals(3, TryAgain.TRIES)
        assertEquals(2.seconds, TryAgain.FIRST_WAIT)
        assertEquals(2, TryAgain.TRIES_AT_ONCE)
        assertEquals(60.seconds, TryAgain.REFUSED_WAIT)
        assertEquals(4.seconds, TryAgain.PATIENCE, "the longest of the growing waits")
    }

    @Test
    fun work_that_succeeds_is_done_once() = runTest {
        val work = Work(this)
        assertEquals(AppResult.Success("done"), tryAgain(work = work::run))
        assertEquals(listOf(0L), work.at)
    }

    @Test
    fun a_service_that_is_unwell_is_tried_three_times_each_wait_twice_the_one_before() = runTest {
        val work = Work(this, unwell, unwell, unwell, unwell)
        assertEquals(AppResult.Failure(unwell), tryAgain(work = work::run))
        assertEquals(listOf(0L, 2L, 6L), work.at, "at once, after 2 seconds, after 4 more; then it gives up")
    }

    @Test
    fun the_first_success_ends_the_tries() = runTest {
        val work = Work(this, unwell)
        assertEquals(AppResult.Success("done"), tryAgain(work = work::run))
        assertEquals(listOf(0L, 2L), work.at)
    }

    @Test
    fun no_connection_and_a_cut_connection_are_tried_as_a_service_is() = runTest {
        listOf(Cause.Offline, Cause.Lost, Cause.Service).forEach { cause ->
            val start = currentTime / MILLIS
            val work = Causes(this, cause, cause)
            assertNull(again(work), "the third try succeeds")
            assertEquals(listOf(0L, 2L, 6L), work.at.map { it - start }, "$cause")
        }
        val offline = Work(this, AppError.Offline, AppError.Offline)
        assertEquals(AppResult.Success("done"), tryAgain(work = offline::run))
        assertEquals(3, offline.at.size)
    }

    @Test
    fun what_trying_cannot_mend_is_given_up_at_once() = runTest {
        listOf(Cause.Permission, Cause.Storage, Cause.Gone, Cause.Kept).forEach { cause ->
            val work = Causes(this, cause, cause)
            assertEquals(cause, again(work))
            assertEquals(1, work.at.size, "$cause is not tried again")
        }
        val refused = Work(this, AppError.PermissionDenied)
        assertEquals(AppResult.Failure(AppError.PermissionDenied), tryAgain(work = refused::run))
        assertEquals(1, refused.at.size)
        assertEquals(0L, currentTime, "and nothing was waited for")
    }

    @Test
    fun every_cause_has_its_number_of_tries() = runTest {
        Cause.entries.forEach { cause ->
            val expected = when (cause) {
                Cause.Permission, Cause.Storage, Cause.Gone, Cause.Kept -> 1
                Cause.File, Cause.Unexpected -> TryAgain.TRIES_AT_ONCE
                Cause.Offline, Cause.Lost, Cause.Service -> TryAgain.TRIES
            }
            // It never succeeds: the tries end by themselves.
            val work = Causes(this, *Array(TryAgain.TRIES + 2) { cause })
            assertEquals(cause, again(work))
            assertEquals(expected, work.at.size, "$cause")
        }
    }

    @Test
    fun a_damaged_file_and_what_nothing_foresaw_are_tried_once_more_at_once() = runTest {
        listOf(AppError.Validation("not a font"), AppError.Unexpected()).forEach { error ->
            val work = Work(this, error, error, error)
            assertEquals(AppResult.Failure(error), tryAgain(work = work::run))
            assertEquals(listOf(0L, 0L), work.at, "$error: twice, with no wait")
        }
        val mended = Work(this, AppError.Unexpected())
        assertEquals(AppResult.Success("done"), tryAgain(work = mended::run))
        assertEquals(2, mended.at.size)
    }

    @Test
    fun a_service_that_said_too_many_requests_is_never_asked_sooner_than_it_allows() = runTest {
        // It did not say for how long: a minute is the least that is known to be allowed.
        val patient = Work(this, tooMany)
        assertEquals(AppResult.Success("done"), tryAgain(patience = TryAgain.REFUSED_WAIT * 2, work = patient::run))
        assertEquals(listOf(0L, 60L), patient.at)
    }

    @Test
    fun a_caller_that_will_not_wait_that_long_is_answered_at_once_and_the_service_is_left_alone() = runTest {
        val work = Work(this, tooMany, tooMany)
        assertEquals(AppResult.Failure(tooMany), tryAgain(work = work::run))
        assertEquals(listOf(0L), work.at, "it is not tried sooner instead")
        assertEquals(0L, currentTime)
    }

    @Test
    fun the_wait_a_service_asked_for_is_kept_when_it_is_longer_than_the_growing_wait() = runTest {
        val asked = AppError.Remote(code = 503, retryAfter = 3.seconds)
        val work = Work(this, asked, asked)
        assertEquals(AppResult.Success("done"), tryAgain(work = work::run))
        assertEquals(listOf(0L, 3L, 7L), work.at, "3 seconds as asked, then the growing wait of 4, which is longer")
        // And a refusal that names its own time is waited for exactly that long.
        val start = currentTime / MILLIS
        val named = Work(this, AppError.Remote(code = 429, retryAfter = 10.seconds))
        assertEquals(AppResult.Success("done"), tryAgain(patience = 30.seconds, work = named::run))
        assertEquals(listOf(0L, 10L), named.at.map { it - start })
    }

    // whenConnectionIsBack

    @Test
    fun what_could_not_be_done_without_a_connection_is_done_when_it_is_back_with_no_press() = runTest {
        val connected = MutableStateFlow(false)
        val work = Work(this, AppError.Offline)
        var waits = 0
        val answer = async { whenConnectionIsBack(connected, onWaiting = { waits++ }, work = work::run) }
        advanceUntilIdle()
        assertFalse(answer.isCompleted, "it waits")
        assertEquals(1, work.at.size)
        assertEquals(1, waits, "the caller is told that it is being solved")
        connected.value = true
        advanceUntilIdle()
        assertEquals(AppResult.Success("done"), answer.await())
        assertEquals(2, work.at.size)
    }

    @Test
    fun a_connection_that_goes_again_is_waited_for_again() = runTest {
        val connected = MutableStateFlow(true)
        val work = Causes(this, Cause.Lost, Cause.Offline)
        val answer = async { whenConnectionIsBack(connected, cause = { it }, work = work::run) }
        advanceUntilIdle()
        repeat(2) {
            assertFalse(answer.isCompleted)
            connected.value = false
            advanceUntilIdle()
            connected.value = true
            advanceUntilIdle()
        }
        assertNull(answer.await(), "the third try succeeds")
        assertEquals(3, work.at.size)
    }

    @Test
    fun a_phone_that_says_it_is_connected_throughout_is_not_asked_again_in_a_loop() = runTest {
        val connected = MutableStateFlow(true)
        val work = Work(this, AppError.Offline, AppError.Offline)
        val answer = async { whenConnectionIsBack(connected, work = work::run) }
        advanceUntilIdle()
        assertFalse(answer.isCompleted)
        assertEquals(1, work.at.size, "it waits for the connection to be seen back, and the button is the person's")
        answer.cancel()
    }

    @Test
    fun a_connection_that_returned_while_the_work_was_still_failing_is_not_missed() = runTest {
        val connected = MutableStateFlow(true)
        var tries = 0
        val answer = async {
            whenConnectionIsBack(connected, cause = { cause: Cause? -> cause }) {
                if (++tries == 1) {
                    // It goes and comes back before the first try has answered.
                    connected.value = false
                    yield()
                    connected.value = true
                    yield()
                    Cause.Lost
                } else {
                    null
                }
            }
        }
        advanceUntilIdle()
        assertTrue(answer.isCompleted)
        assertNull(answer.await())
        assertEquals(2, tries)
    }

    @Test
    fun a_failure_that_is_not_the_connection_s_is_answered_at_once() = runTest {
        val connected = MutableStateFlow(false)
        val work = Work(this, unwell)
        assertEquals(AppResult.Failure(unwell), whenConnectionIsBack(connected, work = work::run))
        val done = Work(this)
        assertEquals(AppResult.Success("done"), whenConnectionIsBack(connected, work = done::run))
    }

    private companion object {
        const val MILLIS = 1_000L
    }
}
