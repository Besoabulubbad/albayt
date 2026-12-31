package app.albayt.core.common

import kotlinx.coroutines.CancellationException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Every failure has exactly one of the nine causes (docs/specs/errors.md, version 1). The lists below are written
 * with `when`s that have no `else`, as the mapping is: a new kind of failure does not compile here until it is given
 * its place.
 */
class CauseTest {

    @AfterTest
    fun takeUpTheNet() = Problems.spread(null)

    /** One of each kind of [AppError]. */
    private val errors: List<AppError> = listOf(
        AppError.Offline,
        AppError.Remote(code = 503),
        AppError.NotFound("a collection"),
        AppError.PermissionDenied,
        AppError.NoRoom,
        AppError.Validation("page 3: not a font"),
        AppError.Unexpected(IllegalStateException("boom")),
    )

    private fun expected(error: AppError): Cause = when (error) {
        AppError.Offline -> Cause.Offline
        is AppError.Remote -> Cause.Service
        is AppError.NotFound -> Cause.Gone
        AppError.PermissionDenied -> Cause.Permission
        AppError.NoRoom -> Cause.Storage
        is AppError.Validation -> Cause.File
        is AppError.Unexpected -> Cause.Unexpected
    }

    @Test
    fun each_kind_of_failure_has_exactly_one_cause() {
        assertEquals(7, errors.map { it::class }.toSet().size, "one of each kind")
        errors.forEach { assertEquals(expected(it), causeOf(it), "$it") }
    }

    @Test
    fun the_nine_causes_have_nine_codes_that_are_plain_words() {
        assertEquals(9, Cause.entries.size)
        assertEquals(
            setOf("offline", "lost", "service", "storage", "file", "permission", "unexpected", "gone", "kept"),
            Cause.entries.map { it.code }.toSet(),
        )
    }

    @Test
    fun what_a_catch_holds_is_one_of_three_kinds_and_each_has_its_answer() {
        val cancelled = Caught.of(CancellationException("left the page"))
        val known = Caught.of(AppFailure(AppError.Offline))
        val unforeseen = Caught.of(IndexOutOfBoundsException("3"))
        assertTrue(cancelled is Caught.Cancelled)
        assertEquals(Caught.Known(AppError.Offline), known)
        assertTrue(unforeseen is Caught.Unforeseen)
        listOf(cancelled, known, unforeseen).forEach { caught ->
            val expected = when (caught) {
                is Caught.Cancelled -> null
                is Caught.Known -> Cause.Offline
                is Caught.Unforeseen -> Cause.Unexpected
            }
            assertEquals(expected, causeOf(caught))
        }
    }

    @Test
    fun a_failure_thrown_with_its_kind_keeps_its_kind_whatever_the_kind() {
        errors.forEach { error ->
            assertEquals(expected(error), causeOf(Caught.of(AppFailure(error))), "$error")
            assertEquals(AppResult.Failure(error), runCatchingApp { throw AppFailure(error) })
        }
        assertNull(AppFailure(AppError.NotFound("2:255")).message, "it carries a kind and no words")
    }

    @Test
    fun an_unexpected_failure_s_cause_is_handed_to_the_one_place() {
        val seen = mutableListOf<Throwable>()
        Problems.spread(ProblemReport { seen += it })
        val thrown = IllegalStateException("page 44")
        val result = runCatchingApp<Unit> { throw thrown }
        assertEquals(AppResult.Failure(AppError.Unexpected(thrown)), result)
        assertEquals(listOf<Throwable>(thrown), seen, "the comment on AppError.Unexpected is true")
        // A failure that says its kind is no surprise, and is not written down as one.
        runCatchingApp<Unit> { throw AppFailure(AppError.Offline) }
        assertEquals(1, seen.size)
    }

    @Test
    fun before_the_app_has_started_a_caught_failure_is_only_typed() {
        val thrown = IllegalStateException("boom")
        assertSame(thrown, (runCatchingApp<Unit> { throw thrown }.errorOrNull() as AppError.Unexpected).cause)
    }

    @Test
    fun a_cancellation_is_never_turned_into_a_failure() {
        assertFailsWith<CancellationException> { runCatchingApp<Unit> { throw CancellationException("stop") } }
        assertFailsWith<CancellationException> { failureOf(CancellationException("stop")) }
    }

    @Test
    fun a_failure_that_nothing_is_solving_is_the_person_s_unless_the_thing_is_gone() {
        Cause.entries.forEach { cause ->
            val problem = Problem.of(cause)
            if (cause == Cause.Gone) {
                assertEquals(Problem.NotHere(cause), problem)
            } else {
                assertEquals(Problem.NeedsPerson(cause), problem)
            }
        }
        val again = Problem.of(AppError.Unexpected(), again = true)
        assertEquals(Problem.NeedsPerson(Cause.Unexpected, again = true), again)
        assertEquals(Problem.NotHere(Cause.Gone), Problem.of(AppError.NotFound("x"), again = true))
    }
}
