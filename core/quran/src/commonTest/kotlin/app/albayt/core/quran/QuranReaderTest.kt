package app.albayt.core.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranMarks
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
     * What a screen reader is told of a page's words (the design's answers, round 4, point 7), over every word of the
     * Mushaf: a word is read out as itself less the pause marks and the two signs, and nothing else; the sign of a
     * quarter is the first character of an ayah's first word; the sign of a prostration closes an ayah's last word.
     * What is taken out is counted mark by mark, and told from the letters by another way than [QuranMarks] tells it.
     */
    @Test
    fun what_is_passed_over_when_a_page_is_read_out_is_the_pause_marks_and_the_two_signs_and_nothing_else() =
        runAppTest {
            val reader = reader()
            val taken = mutableMapOf<Char, Int>()
            val wrong = mutableListOf<String>()
            val quarters = mutableListOf<AyahKey>()
            val sajdas = mutableListOf<AyahKey>()
            var seenKept = 0
            for (number in 1..MushafPage.COUNT) {
                val page = (reader.page(number) as AppResult.Success).value
                val words = page.lines.filterIsInstance<MushafLine.Words>().flatMap { it.words }
                words.filterNot { it.isAyahEnd }.forEach { word ->
                    val spoken = QuranMarks.spoken(word.text)
                    val passed = passedOver(word.text)
                    val left = word.text.filterIndexed { index, _ -> index !in passed }
                    if (spoken != left) wrong += "${word.ayah} word ${word.position}"
                    passed.forEach { taken[word.text[it]] = (taken[word.text[it]] ?: 0) + 1 }
                    seenKept += spoken.count { it == '\u06DC' }
                    if (QuranMarks.startsQuarter(word.text)) {
                        quarters += word.ayah
                        if (word.position != 1 || word.text.first() != QuranMarks.QUARTER) wrong += "${word.ayah} ۞"
                    }
                    if (QuranMarks.marksSajda(word.text)) {
                        sajdas += word.ayah
                        val last = words.last { it.ayah == word.ayah && !it.isAyahEnd }
                        if (word != last || word.text.last() != QuranMarks.SAJDA) wrong += "${word.ayah} ۩"
                    }
                }
            }
            assertEquals(emptyList(), wrong)
            assertEquals(
                mapOf('\u06D6' to 1651, '\u06D7' to 511, '\u06D8' to 21, '\u06DA' to 2083, '\u06DB' to 6) +
                    mapOf('\u06DC' to 5, QuranMarks.QUARTER to 199, QuranMarks.SAJDA to 15),
                taken.toMap(),
            )
            assertEquals(2, seenKept, "the small seen over a letter inside a word is of the word")
            assertEquals(199, quarters.distinct().size)
            assertEquals(PROSTRATIONS, sajdas)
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

    /**
     * Where in [word] a pause mark or one of the two signs stands, told by what a character is: one of the six small
     * high pause letters, the two signs, or the small seen with no letter after it.
     */
    private fun passedOver(word: String): Set<Int> = word.indices.filterTo(mutableSetOf()) { index ->
        when (word[index]) {
            in "\u06D6\u06D7\u06D8\u06D9\u06DA\u06DB\u06DE\u06E9" -> true
            '\u06DC' -> word.drop(index + 1).none { it.isLetter() }
            else -> false
        }
    }

    private companion object {
        /** The fifteen ayahs this print closes with the sign of a prostration, in the Mushaf's order. */
        val PROSTRATIONS = listOf(
            AyahKey(7, 206), AyahKey(13, 15), AyahKey(16, 50), AyahKey(17, 109), AyahKey(19, 58),
            AyahKey(22, 18), AyahKey(22, 77), AyahKey(25, 60), AyahKey(27, 26), AyahKey(32, 15),
            AyahKey(38, 24), AyahKey(41, 38), AyahKey(53, 62), AyahKey(84, 21), AyahKey(96, 19),
        )
    }
}
