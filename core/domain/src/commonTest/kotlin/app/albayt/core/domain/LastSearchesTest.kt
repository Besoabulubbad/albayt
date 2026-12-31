package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.KeptSearch
import app.albayt.core.data.KeptSearches
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchTerm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** «آخر ما بحثت عنه» on the home screen (design v10 G2): which searches, and the day of each. */
class LastSearchesTest {

    /** Half past midnight in Amman on Thursday 31 December: in Greenwich it is still Wednesday. */
    private val clock = object : AppClock {
        override val timeZone = TimeZone.of("Asia/Amman")
        override fun now() = Instant.parse("2026-12-30T21:30:00Z")
    }

    private fun kept(vararg searches: Pair<String, String>) = LastSearches(
        KeptSearches {
            flowOf(searches.map { (text, at) -> KeptSearch(asked(text), Instant.parse(at)) })
        },
        clock,
    )

    private fun asked(text: String) = SearchQuery(listOf(SearchTerm(text)))

    @Test
    fun a_day_is_the_phone_s_own_and_begins_at_its_midnight() = runTest {
        val last = kept(
            "الصبر" to "2026-12-30T21:10:00Z",
            "الرحمن" to "2026-12-30T20:50:00Z",
            "النور" to "2026-12-25T10:00:00Z",
        )(count = 3).first()
        assertEquals(listOf(0, 1, 6), last.map { it.daysAgo })
        assertEquals(DayOfWeek.FRIDAY, last.last().on.dayOfWeek)
    }

    @Test
    fun only_the_last_few_each_once_and_none_without_words() = runTest {
        val same = "2026-12-30T12:00:00Z"
        val last = kept("أ" to same, " " to same, "ب" to same, "أ" to same, "ج" to same, "د" to same)(count = 3).first()
        assertEquals(listOf("أ", "ب", "ج"), last.map { it.text })
    }

    @Test
    fun a_search_of_a_clock_that_was_set_back_is_today_s() = runTest {
        assertEquals(0, kept("أ" to "2027-01-05T12:00:00Z")(count = 3).first().single().daysAgo)
    }

    @Test
    fun today_ends_at_midnight() = assertEquals(Instant.parse("2026-12-31T21:00:00Z"), kept().changesAt())
}
