package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.IndexTabCode
import app.albayt.core.analytics.KeptWaitingProblems
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.Cause
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.UsageStore
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The switch of usage counts and the line that says they are on (ADR 0039; design answers, round 3). */
class UsageCountingTest {

    private class Prefs : PreferencesRepository {
        val kept = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = kept.map { it[key] }

        override suspend fun put(key: String, value: String) {
            kept.value += key to value
        }

        override suspend fun remove(key: String) {
            kept.value -= key
        }
    }

    private val prefs = Prefs()
    private val sent = RecordingSink()

    /** The app as it starts: what the person chose before is read first, as the app's own wiring does. */
    private fun start(sink: RecordingSink = sent): UsageCounting {
        val store = UsageStore(prefs, FakeKeptApart())
        val consent = if (store.turnedOff()) AnalyticsConsent.Denied else AnalyticsConsent.Unknown
        return UsageCounting(Analytics(sink, consent), store)
    }

    @Test
    fun counting_is_on_from_the_start() = runTest {
        val usage = start()
        assertTrue(usage.on.first())
        assertEquals(true, sent.enabled)
    }

    @Test
    fun turning_it_off_stops_at_once_forgets_the_phone_and_stays_off_at_the_next_start() = runTest {
        val analytics = Analytics(sent)
        val usage = UsageCounting(analytics, UsageStore(prefs, FakeKeptApart()))
        usage.set(false)

        assertFalse(usage.on.first())
        assertEquals(false, sent.enabled)
        assertEquals(1, sent.forgotten)
        analytics.log(AnalyticsEvent.IndexTab(IndexTabCode.Shelf))
        assertTrue(sent.events.isEmpty(), "nothing is sent once it is off")

        val next = RecordingSink()
        assertFalse(start(next).on.first())
        assertEquals(false, next.enabled, "the next start never turns counting on by itself")
        assertEquals(0, next.forgotten, "the phone is forgotten once, when the switch is turned off")
    }

    @Test
    fun turning_it_off_stops_the_counting_before_the_choice_is_kept_also_when_it_cannot_be_kept() = runTest {
        // A phone too full to write: neither the place apart nor the database takes the choice.
        val full = object : PreferencesRepository by prefs {
            override suspend fun put(key: String, value: String) = error("the phone has no room")
        }
        val analytics = Analytics(sent)
        val usage = UsageCounting(analytics, UsageStore(full, FakeKeptApart().apply { this.full = true }))
        assertFailsWith<IllegalStateException> { usage.set(false) }

        assertEquals(false, sent.enabled, "the counting stopped first")
        assertEquals(1, sent.forgotten)
        analytics.log(AnalyticsEvent.IndexTab(IndexTabCode.Shelf))
        analytics.problem(Cause.Storage, ProblemPart.Settings)
        assertTrue(sent.events.isEmpty(), "and nothing is sent about the switch, not even that keeping it failed")
    }

    @Test
    fun turning_it_on_counts_only_once_the_choice_is_kept() = runTest {
        val apart = FakeKeptApart()
        val usage = UsageCounting(Analytics(sent, AnalyticsConsent.Denied), UsageStore(prefs, apart))
        apart.full = true
        assertFailsWith<IllegalStateException> { usage.set(true) }
        assertEquals(false, sent.enabled, "a choice that could not be kept is not acted on")
        apart.full = false
        usage.set(true)
        assertEquals(true, sent.enabled)
    }

    @Test
    fun the_opening_says_once_what_waited_from_behind_the_pages() = runTest {
        val apart = FakeKeptApart()
        // A worker's run, with the app not in front.
        Analytics(RecordingSink(), waiting = KeptWaitingProblems(apart))
            .problem(Cause.Storage, ProblemPart.Pages, inFront = false)
        assertEquals(setOf("problems"), apart.kept.keys)

        val analytics = Analytics(sent, waiting = KeptWaitingProblems(apart))
        val usage = UsageCounting(analytics, UsageStore(prefs, apart))
        usage.opened()
        usage.opened()
        assertEquals(listOf("problem{kind=storage, part=pages}"), sent.events)
        assertFalse("problems" in apart.kept.keys, "it no longer waits")
    }

    @Test
    fun turning_it_on_again_counts_again() = runTest {
        val usage = start()
        usage.set(false)
        usage.set(true)
        assertTrue(usage.on.first())
        assertEquals(true, sent.enabled)
        assertTrue(start(RecordingSink()).on.first())
    }

    @Test
    fun the_line_is_not_shown_the_first_time_the_app_is_opened() = runTest {
        val usage = start()
        usage.opened()
        assertFalse(usage.lineDue.first())
    }

    @Test
    fun the_line_shows_from_the_second_opening_and_stays_until_it_is_answered() = runTest {
        start().opened()
        val second = start()
        second.opened()
        second.opened() // the first page drawn again is not another opening
        assertTrue(second.lineDue.first())

        val third = start()
        third.opened()
        assertTrue(third.lineDue.first(), "it does not go away by itself")

        third.lineAnswered()
        assertFalse(third.lineDue.first())
        val later = start()
        later.opened()
        assertFalse(later.lineDue.first(), "answered once, it never returns")
        assertTrue(later.on.first(), "answering the line does not change the switch")
    }

    @Test
    fun the_line_tells_of_counting_so_it_is_not_shown_once_counting_is_off() = runTest {
        start().opened()
        val usage = start()
        usage.opened()
        usage.set(false)
        assertFalse(usage.lineDue.first())
    }

    @Test
    fun a_build_that_counts_nothing_has_no_switch_and_never_says_that_it_counts() = runTest {
        val nothing = RecordingSink(counts = false)
        start(nothing).opened()
        val usage = start(nothing)
        usage.opened()
        assertFalse(usage.available)
        assertFalse(usage.lineDue.first())
    }
}
