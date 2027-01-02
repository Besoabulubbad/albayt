package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.UsageStore
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a person asks to download, and how each ask ends (tracking plan, "When a download is counted"). */
class DownloadAsksTest {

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
    private val analytics = Analytics(sent)
    private val asks = DownloadAsks(prefs, analytics)

    private fun here(vararg surahs: Int, failed: Set<Int> = emptySet()) =
        RecitationDownloads(present = surahs.associateWith { 1L }, failed = failed)

    private suspend fun settle(here: RecitationDownloads, pagesHere: Boolean) =
        asks.settle(here.present.keys, here.failed, pagesHere)

    @Test
    fun an_ask_is_counted_when_it_is_made_by_what_it_is_for() = runTest {
        asks.asked(listOf(2))
        asks.asked(listOf(18, 19)) // «نزّل تلاوة …» in the reader, over two surahs: still one ask for surahs
        asks.asked((1..114).toList(), all = true)
        asks.asked(emptyList(), pages = true)
        assertEquals(
            listOf(
                "download{what=surah, result=started}",
                "download{what=surah, result=started}",
                "download{what=all_surahs, result=started}",
                "download{what=pages, result=started}",
            ),
            sent.events,
        )
    }

    @Test
    fun an_ask_that_is_all_here_at_the_next_start_is_done_once() = runTest {
        asks.asked(listOf(2, 3))
        sent.events.clear()

        settle(here(2), pagesHere = false)
        assertEquals(emptyList(), sent.events, "part of it is still to come: not an end")

        settle(here(2, 3), pagesHere = false)
        assertEquals(listOf("download{what=surah, result=done}"), sent.events)

        settle(here(2, 3), pagesHere = false)
        assertEquals(1, sent.events.size, "said once")
    }

    @Test
    fun an_ask_the_app_gave_up_on_has_failed() = runTest {
        asks.asked((1..114).toList(), all = true)
        sent.events.clear()
        settle(here(1, 2, failed = setOf(7)), pagesHere = false)
        assertEquals(listOf("download{what=all_surahs, result=failed}"), sent.events)
    }

    @Test
    fun the_pages_are_done_when_they_are_all_here() = runTest {
        asks.asked(emptyList(), pages = true)
        sent.events.clear()
        settle(here(), pagesHere = false)
        assertEquals(emptyList(), sent.events)
        settle(here(), pagesHere = true)
        assertEquals(listOf("download{what=pages, result=done}"), sent.events)
    }

    @Test
    fun stopping_ends_the_ask_it_stops_under_that_asks_own_kind() = runTest {
        asks.asked(listOf(5))
        asks.asked((1..114).toList(), all = true)
        sent.events.clear()

        // «أوقف التنزيل»: everything still to come is stopped, so both asks end, each under its own kind.
        asks.stopped((1..114).toList(), present = emptySet())
        assertEquals(
            listOf("download{what=surah, result=stopped}", "download{what=all_surahs, result=stopped}"),
            sent.events,
        )
        settle(here(), pagesHere = false)
        assertEquals(2, sent.events.size, "an ask that was stopped has ended")
    }

    @Test
    fun one_surah_taken_out_of_a_larger_ask_does_not_end_it() = runTest {
        asks.asked((1..114).toList(), all = true)
        sent.events.clear()

        asks.stopped(listOf(9), present = setOf(1, 2))
        assertEquals(emptyList(), sent.events, "the rest is still coming")

        settle(RecitationDownloads(present = ((1..114) - 9).associateWith { 1L }), pagesHere = false)
        assertEquals(listOf("download{what=all_surahs, result=done}"), sent.events)
    }

    @Test
    fun what_was_already_here_does_not_keep_an_ask_from_being_stopped() = runTest {
        asks.asked(listOf(2, 3))
        sent.events.clear()
        asks.stopped(listOf(3), present = setOf(2))
        assertEquals(listOf("download{what=surah, result=stopped}"), sent.events)
    }

    @Test
    fun nothing_is_kept_or_sent_while_counting_is_off_and_turning_it_off_drops_what_was_kept() = runTest {
        asks.asked(listOf(2))
        assertTrue(prefs.kept.value.isNotEmpty())

        val usage = UsageCounting(analytics, UsageStore(prefs, FakeKeptApart()), asks)
        usage.set(false)
        assertEquals(setOf("usage.off"), prefs.kept.value.keys, "what was kept only to count later is gone")

        sent.events.clear()
        asks.asked(listOf(3))
        settle(here(2, 3), pagesHere = true)
        assertEquals(emptyList(), sent.events)
        assertEquals(setOf("usage.off"), prefs.kept.value.keys)
    }

    @Test
    fun a_build_that_counts_nothing_keeps_nothing() = runTest {
        val quiet = DownloadAsks(prefs, Analytics(RecordingSink(counts = false), AnalyticsConsent.Unknown))
        quiet.asked(listOf(2))
        assertTrue(prefs.kept.value.isEmpty())
    }
}
