package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafPosition
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class ReadingRepositoryTest : PlatformTest() {

    private class Ticking(var millis: Long = 0) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(++millis)
    }

    private val database by lazy { inMemoryUserDatabase() }
    private val repository by lazy { LocalReadingRepository(database, Ticking(), TestDispatcherProvider()) }

    @Test
    fun the_mushaf_keeps_its_last_place() = runAppTest {
        assertNull(repository.mushafPosition().first())
        repository.saveMushafPosition(MushafPosition(42, AyahKey(2, 255)))
        assertEquals(MushafPosition(42, AyahKey(2, 255)), repository.mushafPosition().first())
        repository.saveMushafPosition(MushafPosition(50, AyahKey(3, 1)))
        assertEquals(MushafPosition(50, AyahKey(3, 1)), repository.mushafPosition().first())
    }

    /** The table still has room for the daily reading's place, which design v10 ended: it is not the Mushaf's. */
    @Test
    fun a_row_of_the_daily_reading_is_left_alone_and_never_read_as_the_mushafs() = runAppTest {
        database.readingQueries.savePosition("hizb", 5, 43, 2, 260, 1)
        assertNull(repository.mushafPosition().first())
        repository.saveMushafPosition(MushafPosition(42, AyahKey(2, 255)))
        assertEquals(MushafPosition(42, AyahKey(2, 255)), repository.mushafPosition().first())
        val kept = database.readingQueries.position("hizb").executeAsOne()
        assertEquals(listOf(5L, 43L, 2L, 260L), listOf(kept.hizb, kept.page, kept.surah, kept.ayah))
    }

    @Test
    fun recent_pages_are_the_last_ten_newest_first() = runAppTest {
        for (page in 1..12) repository.pageOpened(page)
        repository.pageOpened(5) // opened again: moves to the front, not duplicated
        assertEquals(listOf(5, 12, 11, 10, 9, 8, 7, 6, 4, 3), repository.recentPages().first())
    }

    @Test
    fun impossible_places_are_refused() = runAppTest {
        assertFailsWith<IllegalArgumentException> { repository.pageOpened(605) }
        assertFailsWith<IllegalArgumentException> { repository.saveMushafPosition(MushafPosition(0, AyahKey(1, 1))) }
    }
}
