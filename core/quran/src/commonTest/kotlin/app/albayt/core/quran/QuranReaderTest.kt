package app.albayt.core.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Installs the real bundled database on the platform and reads it back (Android under Robolectric, iOS simulator). */
class QuranReaderTest : PlatformTest() {

    private fun reader(storage: QuranStorage = newTestStorage()) =
        SqlQuranReader(QuranDatabaseProvider(storage), TestDispatcherProvider())

    @Test
    fun opening_pages_follow_the_print() = runAppTest {
        val reader = reader()
        val first = (reader.page(1) as AppResult.Success).value
        assertEquals(8, first.lines.size)
        assertEquals(MushafLine.SurahTitle(1, 1), first.lines[0])
        val opening = first.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }
        assertEquals(AyahKey(1, 1), opening.first().ayah)
        assertEquals(7, opening.count { it.isAyahEnd })

        val second = (reader.page(2) as AppResult.Success).value
        assertEquals(listOf(MushafLine.SurahTitle(1, 2), MushafLine.Basmala(2)), second.lines.take(2))
    }

    @Test
    fun every_page_has_its_lines_and_together_they_hold_every_word_once() = runAppTest {
        val reader = reader()
        var next = 1
        for (number in 1..MushafPage.COUNT) {
            val page = (reader.page(number) as AppResult.Success).value
            assertEquals(if (number <= 2) 8 else 15, page.lines.size, "page $number")
            page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }.forEach { word ->
                assertEquals(next++, word.id, "page $number")
            }
        }
        assertEquals(83_669, next)
    }

    /**
     * In this print (1405H, ADR 0033) every page ends where an ayah ends. So an ayah has one page, [Ayah.page], and
     * that page's font holds every one of its words: a verse drawn outside its page needs no second font (ADR 0036).
     * A print that broke an ayah across two pages would fail here, and its words would each need their own page.
     */
    @Test
    fun no_ayah_is_printed_across_two_pages_and_each_is_on_the_page_it_says() = runAppTest {
        val reader = reader()
        val pageOf = mutableMapOf<AyahKey, Int>()
        val broken = mutableListOf<String>()
        for (number in 1..MushafPage.COUNT) {
            val page = (reader.page(number) as AppResult.Success).value
            page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }.forEach { word ->
                val before = pageOf.put(word.ayah, number)
                if (before != null && before != number) broken += "${word.ayah} is on pages $before and $number"
            }
        }
        assertEquals(emptyList(), broken.distinct())
        assertEquals(6236, pageOf.size)
        val wrong = pageOf.filter { (key, page) -> (reader.ayah(key) as AppResult.Success).value.page != page }
        assertEquals(emptyMap(), wrong, "an ayah's page is the page its words are on")
    }

    @Test
    fun an_ayah_has_its_page_and_ends_with_its_marker() = runAppTest {
        val reader = reader()
        val kursi = (reader.ayah(AyahKey(2, 255)) as AppResult.Success).value
        assertEquals(42, kursi.page)
        assertTrue(kursi.words.last().isAyahEnd)
        assertEquals(1, kursi.words.count { it.isAyahEnd })
        assertEquals((1..kursi.words.size).toList(), kursi.words.map { it.position })
        assertEquals(604, (reader.ayah(AyahKey(114, 6)) as AppResult.Success).value.page)
    }

    @Test
    fun a_missing_ayah_is_not_found() = runAppTest {
        val result = reader().ayah(AyahKey(1, 8))
        assertEquals(AppResult.Failure(AppError.NotFound("1:8")), result)
    }

    @Test
    fun the_copy_is_installed_once_and_replaced_when_the_bundle_changes() = runAppTest {
        val storage = CountingStorage(newTestStorage())
        QuranDatabaseProvider(storage).get()
        QuranDatabaseProvider(storage).get()
        assertEquals(1, storage.installs)
        QuranDatabaseProvider(storage, bundledVersion = { "a newer build" }).get()
        assertEquals(2, storage.installs)
        assertIs<AppResult.Success<*>>(SqlQuranReader(QuranDatabaseProvider(storage), TestDispatcherProvider()).page(3))
    }

    private class CountingStorage(private val delegate: QuranStorage) : QuranStorage by delegate {
        var installs = 0
        override fun install(database: ByteArray, version: String) {
            installs++
            delegate.install(database, version)
        }
    }
}
