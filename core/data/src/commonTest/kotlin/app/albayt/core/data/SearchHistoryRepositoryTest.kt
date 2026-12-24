package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.Join
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchTerm
import app.albayt.core.quran.TermMode
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SearchHistoryRepositoryTest : PlatformTest() {

    private class Ticking(var millis: Long = 0) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(++millis)
    }

    private val database by lazy { inMemoryUserDatabase() }

    private val history by lazy { LocalSearchHistoryRepository(database, Ticking(), TestDispatcherProvider()) }

    private fun simple(text: String) = SearchQuery(listOf(SearchTerm(text)))

    @Test
    fun every_part_of_a_query_comes_back_as_it_was() = runAppTest {
        val scopes = listOf(
            SearchScope.Quran,
            SearchScope.Surah(2),
            SearchScope.Juz(30),
            SearchScope.Hizb(5),
            SearchScope.Range(AyahKey(2, 1), AyahKey(3, 9)),
            SearchScope.Meccan,
            SearchScope.Medinan,
        )
        val terms = listOf(
            SearchTerm("الصبر"),
            SearchTerm("رب العالمين", TermMode.Phrase, Join.Or),
            SearchTerm("الزكاة", join = Join.Not),
        )
        val queries = scopes.map { scope -> SearchQuery(terms, scope) }
        queries.forEach { history.record(it) }
        assertEquals(queries.reversed(), history.recent().first())
    }

    @Test
    fun the_newest_first_once_each_and_only_the_last_twenty() = runAppTest {
        for (i in 1..25) history.record(simple("كلمة$i"))
        history.record(simple(" كلمة3 ")) // searched again, with spaces: moves to the top
        history.record(simple("   ")) // nothing to remember
        val recent = history.recent().first()
        assertEquals(20, recent.size)
        assertEquals(simple("كلمة3"), recent.first())
        assertEquals(simple("كلمة25"), recent[1])
        history.clear()
        assertEquals(emptyList(), history.recent().first())
    }

    @Test
    fun one_search_is_removed_and_the_others_stay_in_their_order() = runAppTest {
        val inSurah = SearchQuery(listOf(SearchTerm("الصبر")), SearchScope.Surah(2))
        listOf(simple("الصبر"), inSurah, simple("الحمد"), simple("الرحمن")).forEach { history.record(it) }
        history.remove(simple("الصبر"))
        assertEquals(
            listOf(simple("الرحمن"), simple("الحمد"), inSurah),
            history.recent().first(),
            "the same word searched in one surah is another search",
        )
        history.remove(simple("الكهف")) // never searched: nothing to remove
        assertEquals(3, history.recent().first().size)

        history.record(simple("الصبر"))
        assertEquals(simple("الصبر"), history.recent().first().first(), "searched again, it is kept again")
    }

    @Test
    fun a_search_kept_in_another_form_of_its_text_is_removed_too() = runAppTest {
        // The same query, not as today's code writes it: its parts in another order, and one part it does not know.
        val older = """{"scope":"quran","a":[],"terms":[{"join":"And","mode":"Letters","text":"الصبر"}],"v":1}"""
        database.searchHistoryQueries.recordSearch(older, 0) // before anything the clock of this test stamps
        history.record(simple("الحمد"))
        assertEquals(listOf(simple("الحمد"), simple("الصبر")), history.recent().first())
        history.remove(simple("الصبر"))
        assertEquals(listOf(simple("الحمد")), history.recent().first())
    }
}
