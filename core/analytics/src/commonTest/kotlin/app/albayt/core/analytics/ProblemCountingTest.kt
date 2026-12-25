package app.albayt.core.analytics

import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.common.KeptApart
import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * `problem`, and the report without words that goes with the unexpected kind, as the tracking plan says them ("When
 * a problem is counted"): what is sent, once for each different report in a run, what waits from behind the pages,
 * and that nothing is sent, reported or kept with the switch off or for a person who holds a role.
 */
class ProblemCountingTest {

    private class Sink : AnalyticsSink {
        val events = mutableListOf<String>()
        val reports = mutableListOf<Throwable>()
        override fun log(name: String, params: Map<String, Any>) {
            events += "$name$params"
        }
        override fun setUserProperty(name: String, value: String) = Unit
        override fun setCollectionEnabled(enabled: Boolean) = Unit
        override fun forgetThisPhone() = Unit
        override fun report(error: Throwable) {
            reports += error
        }
    }

    /** The phone's place apart, which outlives a run of the app. While [full], nothing can be written to it. */
    private class Apart : KeptApart {
        val kept = mutableMapOf<String, String>()
        var full = false
        override fun get(key: String): String? = kept[key]
        override fun put(key: String, value: String?): Boolean {
            if (full) return false
            if (value == null) kept.remove(key) else kept[key] = value
            return true
        }
    }

    private val sink = Sink()
    private val apart = Apart()

    /** One run of the app: what was said in an earlier run is not remembered. */
    private fun run(
        consent: AnalyticsConsent = AnalyticsConsent.Unknown,
        switchReadApart: Boolean = true,
        sink: AnalyticsSink = this.sink,
    ) = Analytics(sink, consent, waiting = KeptWaitingProblems(apart), switchReadApart = switchReadApart)

    // An error thrown from a place of its own in the code: each function is one place.
    private fun fromOnePlace(words: String = "page 44"): Throwable = IllegalStateException(words)
    private fun fromAnotherPlace(): Throwable = IllegalStateException("verse 2:255")

    // What is sent

    @Test
    fun a_problem_is_its_kind_and_its_part_and_a_status_only_for_a_service_that_answered() {
        val app = run()
        app.problem(Cause.Offline, ProblemPart.Listen)
        app.problem(AppError.Remote(code = 429), ProblemPart.Listen)
        app.problem(AppError.Remote(code = 404), ProblemPart.Update)
        app.problem(AppError.Remote(code = 503), ProblemPart.RecitationDownload)
        // A service that did not answer, or answered what could not be read, has no status.
        app.problem(Cause.Service, ProblemPart.Pages)
        app.problem(AppError.Remote(code = 302), ProblemPart.Moon)
        app.problem(AppError.Unexpected(fromOnePlace()), ProblemPart.Search)
        assertEquals(
            listOf(
                "problem{kind=offline, part=listen}",
                "problem{kind=service, part=listen, status=429}",
                "problem{kind=service, part=update, status=4xx}",
                "problem{kind=service, part=recitation_download, status=5xx}",
                "problem{kind=service, part=pages}",
                "problem{kind=service, part=moon}",
                "problem{kind=unexpected, part=search}",
            ),
            sink.events,
        )
    }

    @Test
    fun a_status_belongs_to_a_service_only_and_no_other_parameter_exists() {
        assertFailsWith<IllegalArgumentException> {
            AnalyticsEvent.Problem(Cause.Offline, ProblemPart.Listen, ProblemStatus.Unwell)
        }
        // Handed a status with another cause, the wrapper sends the cause without it and never fails the caller.
        run().problem(Cause.Storage, ProblemPart.Pages, ProblemStatus.Refused)
        assertEquals(listOf("problem{kind=storage, part=pages}"), sink.events)
        // Whatever is built, it holds these names and no other: no screen, no place, no words.
        Cause.entries.forEach { kind ->
            ProblemPart.entries.forEach { part ->
                val statuses = if (kind == Cause.Service) ProblemStatus.entries + null else listOf(null)
                statuses.forEach { status ->
                    val event = AnalyticsEvent.Problem(kind, part, status)
                    assertTrue(event.params.keys.all { it in setOf("kind", "part", "status") }, "$event")
                    assertEquals("status" in event.params, status != null, "$event")
                }
            }
        }
    }

    @Test
    fun the_codes_are_the_plan_s_lists() {
        assertEquals(
            listOf("offline", "lost", "service", "storage", "file", "permission", "unexpected", "gone", "kept"),
            Cause.entries.map { it.code },
        )
        assertEquals(
            listOf(
                "app", "listen", "recitation_download", "pages", "quran_data", "search", "shelf", "settings", "moon",
                "update",
            ),
            ProblemPart.entries.map { it.code },
        )
        assertEquals(listOf("4xx", "429", "5xx"), ProblemStatus.entries.map { it.code })
        assertFalse("usage" in ProblemPart.entries.map { it.code }, "nothing is ever said about the switch")
    }

    // The limit: once for each different report in a run, and no other

    @Test
    fun a_thousand_of_one_report_send_one() {
        val app = run()
        repeat(1_000) { app.problem(Cause.Unexpected, ProblemPart.Shelf) }
        assertEquals(listOf("problem{kind=unexpected, part=shelf}"), sink.events)
    }

    @Test
    fun every_different_report_is_said_once_and_there_is_no_cap() {
        val app = run()
        val all = Cause.entries.flatMap { kind ->
            ProblemPart.entries.flatMap { part ->
                val statuses = if (kind == Cause.Service) ProblemStatus.entries + null else listOf(null)
                statuses.map { Triple(kind, part, it) }
            }
        }
        repeat(3) { all.forEach { (kind, part, status) -> app.problem(kind, part, status) } }
        assertEquals(all.size, sink.events.size, "each different report once, however many there are")
        assertEquals(sink.events.size, sink.events.toSet().size)
        assertTrue(all.size > 10, "more than the cap of ten that was proposed and struck")
    }

    @Test
    fun a_new_run_says_it_again() {
        run().problem(Cause.Storage, ProblemPart.Pages)
        run().problem(Cause.Storage, ProblemPart.Pages)
        assertEquals(2, sink.events.size)
    }

    // The report without words, for the unexpected kind

    @Test
    fun the_same_place_twice_is_one_report_and_two_places_in_one_part_are_two_reports_and_one_event() {
        val app = run()
        repeat(2) {
            // The same line of code, with other words each time.
            app.unexpected(fromOnePlace("page ${it + 1}"))
            app.problem(Cause.Unexpected, ProblemPart.Search)
        }
        assertEquals(1, sink.reports.size, "the same place twice is one report")
        app.unexpected(fromAnotherPlace())
        app.problem(Cause.Unexpected, ProblemPart.Search)
        assertEquals(2, sink.reports.size, "two places are two reports")
        assertEquals(listOf("problem{kind=unexpected, part=search}"), sink.events, "and one event")
    }

    @Test
    fun five_reports_in_a_run_at_most() {
        val app = run()
        // Ten different kinds of error are ten different places.
        val errors = listOf<Throwable>(
            IllegalStateException(), IllegalArgumentException(), IndexOutOfBoundsException(),
            NoSuchElementException(), UnsupportedOperationException(), ArithmeticException(),
            NumberFormatException(), ClassCastException(), NullPointerException(), ConcurrentModificationException(),
        )
        errors.forEach(app::unexpected)
        assertEquals(Analytics.REPORTS_IN_A_RUN, sink.reports.size)
        assertEquals(5, Analytics.REPORTS_IN_A_RUN)
        // A new run may report again.
        run().unexpected(errors.last())
        assertEquals(6, sink.reports.size)
    }

    @Test
    fun the_sink_is_handed_the_error_and_the_place_kept_of_it_says_nothing() {
        val error = fromOnePlace("the reader typed «ورد الصباح» on page 44")
        run().unexpected(error, inFront = false)
        assertEquals(listOf(error), sink.reports, "its words are taken out by whoever makes the report (core:firebase)")
        val place = apart.kept.getValue("problem.places")
        assertTrue(place.all { it.isDigit() || it == '-' || it == ';' }, "a number, and nothing readable: $place")
    }

    @Test
    fun a_cancelled_piece_of_work_sends_nothing() {
        val app = run()
        app.unexpected(CancellationException("the page was left"))
        app.unexpected(CancellationException("the page was left"), inFront = false)
        assertEquals(emptyList(), sink.reports)
        assertEquals(emptyMap(), apart.kept)
    }

    // The switch, and a role

    @Test
    fun with_the_switch_off_there_is_no_event_no_report_and_nothing_written_to_wait() {
        val app = run(AnalyticsConsent.Denied)
        app.problem(Cause.Offline, ProblemPart.Listen)
        app.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        app.unexpected(fromOnePlace())
        app.unexpected(fromAnotherPlace(), inFront = false)
        app.opened()
        assertEquals(emptyList(), sink.events)
        assertEquals(emptyList(), sink.reports)
        assertEquals(emptyMap(), apart.kept)
    }

    @Test
    fun a_person_who_holds_a_role_sends_nothing_whatever_the_switch() {
        val app = run(AnalyticsConsent.Granted)
        app.setHoldsRole(true)
        app.problem(Cause.Offline, ProblemPart.Listen)
        app.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        app.unexpected(fromOnePlace())
        app.unexpected(fromAnotherPlace(), inFront = false)
        app.opened()
        assertEquals(emptyList(), sink.events)
        assertEquals(emptyList(), sink.reports)
        assertEquals(emptyMap(), apart.kept)
    }

    @Test
    fun a_build_that_counts_nothing_sends_no_report_and_keeps_nothing() {
        val nothing = object : AnalyticsSink by sink {
            override val counts: Boolean get() = false
        }
        val app = run(sink = nothing)
        app.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        app.unexpected(fromOnePlace(), inFront = false)
        app.unexpected(fromAnotherPlace())
        assertEquals(emptyList(), sink.reports)
        assertEquals(emptyMap(), apart.kept)
    }

    @Test
    fun turning_the_switch_off_drops_what_waited_and_turning_it_on_again_brings_nothing_back() {
        val app = run()
        app.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        app.unexpected(fromOnePlace(), inFront = false)
        assertEquals(setOf("problems", "problem.places"), apart.kept.keys)
        app.setConsent(AnalyticsConsent.Denied)
        assertEquals(emptyMap(), apart.kept)
        app.setConsent(AnalyticsConsent.Granted)
        app.opened()
        assertEquals(emptyList(), sink.events)
        // And a run that starts with the switch off drops what an earlier run left.
        apart.kept["problems"] = "storage/pages"
        run(AnalyticsConsent.Denied)
        assertEquals(emptyMap(), apart.kept)
    }

    @Test
    fun a_problem_with_the_person_s_own_database_is_said_only_when_the_switch_was_read_from_another_place() {
        run(switchReadApart = false).problem(Cause.Kept, ProblemPart.App)
        run(switchReadApart = false).problem(Cause.Kept, ProblemPart.App, inFront = false)
        assertEquals(emptyList(), sink.events)
        assertEquals(emptyMap(), apart.kept)
        run(switchReadApart = true).problem(Cause.Kept, ProblemPart.App)
        assertEquals(listOf("problem{kind=kept, part=app}"), sink.events)
    }

    // Work that fails while the app is not in front

    @Test
    fun what_fails_behind_the_pages_waits_as_its_codes_and_is_said_once_when_the_app_is_opened() {
        // A worker's runs, each a run of its own, failing the same way every quarter of an hour.
        repeat(96) {
            val worker = run()
            worker.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
            worker.problem(AppError.Remote(code = 503), ProblemPart.RecitationDownload, inFront = false)
        }
        assertEquals(emptyList(), sink.events, "nothing leaves at the moment, and never from a worker's run")
        assertEquals(
            mapOf("problems" to "storage/pages;service/recitation_download/5xx"),
            apart.kept,
            "what waits is the codes, one of each different report, and nothing else",
        )

        val opened = run()
        opened.opened()
        assertEquals(
            listOf("problem{kind=storage, part=pages}", "problem{kind=service, part=recitation_download, status=5xx}"),
            sink.events,
        )
        assertEquals(emptyMap(), apart.kept, "said once: it no longer waits")
        // Opened again, in this run or the next, there is nothing more to say.
        opened.opened()
        run().opened()
        assertEquals(2, sink.events.size)
    }

    @Test
    fun what_was_said_from_waiting_is_not_said_again_in_front_in_the_same_run() {
        run().problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        val app = run()
        app.opened()
        app.problem(Cause.Storage, ProblemPart.Pages)
        assertEquals(1, sink.events.size)
    }

    @Test
    fun a_report_that_cannot_be_kept_is_dropped_and_never_tried_again() {
        apart.full = true
        val worker = run()
        worker.problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        worker.unexpected(fromOnePlace(), inFront = false)
        apart.full = false
        run().opened()
        assertEquals(emptyList(), sink.events)
        assertEquals(emptyList(), sink.reports, "a place that cannot be kept cannot be bounded, so it is not reported")
    }

    @Test
    fun what_waits_and_is_not_the_plan_s_codes_is_dropped_unsaid() {
        apart.kept["problems"] = listOf(
            "storage/pages", "storage", "storage/pages/5xx", "page 44/pages", "storage/الفاتحة", "service/update/200",
            "unexpected/search/extra/more", "",
        ).joinToString(";")
        run().opened()
        assertEquals(listOf("problem{kind=storage, part=pages}"), sink.events)
        assertEquals(emptyMap(), apart.kept)
    }

    @Test
    fun from_behind_the_pages_one_place_is_reported_once_until_the_app_is_next_opened() {
        repeat(96) { run().unexpected(fromOnePlace("run $it"), inFront = false) }
        assertEquals(1, sink.reports.size, "one for each different place, however many runs met it")
        run().unexpected(fromAnotherPlace(), inFront = false)
        assertEquals(2, sink.reports.size)

        run().opened()
        run().unexpected(fromOnePlace(), inFront = false)
        assertEquals(3, sink.reports.size, "after the app was opened, the place may be reported once more")
    }
}
