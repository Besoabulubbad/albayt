package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.data.ReadingRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.HizbPosition
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReaderTest {

    private fun word(key: AyahKey, position: Int, end: Boolean = false) =
        QuranWord(position, key, position, "", if (end) "۝${key.ayah}" else "كلمة", end)

    /** Page 562: the end of الملك's band, its basmala, then 67:1. */
    private val page562 = MushafPage(
        562,
        listOf(
            MushafLine.SurahTitle(1, 67),
            MushafLine.Basmala(2),
            MushafLine.Words(3, false, listOf(word(AyahKey(67, 1), 1), word(AyahKey(67, 1), 2, end = true))),
        ),
    )

    private val quran = object : QuranReader {
        override suspend fun page(number: Int) = AppResult.Success(page562)
        override suspend fun ayah(key: AyahKey) =
            AppResult.Success(Ayah(key, 1, listOf(word(key, 1), word(key, 2), word(key, 3, end = true)), ""))
        override suspend fun surahs() = AppResult.Success(
            listOf(
                Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
                Surah(67, "الملك", 30, RevelationPlace.Meccan, 77, 562),
            ),
        )
        override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 562, 29, 57, 1, false))
    }

    private class Reading : ReadingRepository {
        val mushaf = MutableStateFlow<MushafPosition?>(null)
        val opened = mutableListOf<Int>()
        override fun mushafPosition(): Flow<MushafPosition?> = mushaf
        override fun hizbPosition(): Flow<HizbPosition?> = emptyFlow()
        override suspend fun saveMushafPosition(position: MushafPosition) {
            mushaf.value = position
        }
        override suspend fun saveHizbPosition(position: HizbPosition) = Unit
        override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
        override suspend fun pageOpened(page: Int) {
            opened += page
        }
    }

    @Test
    fun a_jump_opens_at_its_verse_and_saves_nothing() = runAppTest {
        val reading = Reading()
        val start = (ReadMushaf(quran, reading).start(page = null, verse = AyahKey(67, 1)) as AppResult.Success).value
        assertEquals(ReaderStart(562, AyahKey(67, 1)), start)
        assertNull(reading.mushaf.value, "a jump never moves the reading")
    }

    @Test
    fun without_a_target_the_reader_opens_where_it_was_left_or_at_page_one() = runAppTest {
        val reading = Reading()
        val reader = ReadMushaf(quran, reading)
        assertEquals(ReaderStart(1, null), (reader.start(null, null) as AppResult.Success).value)
        reading.mushaf.value = MushafPosition(300, AyahKey(18, 1))
        assertEquals(ReaderStart(300, null), (reader.start(null, null) as AppResult.Success).value)
        assertEquals(ReaderStart(44, null), (reader.start(44, null) as AppResult.Success).value)
    }

    @Test
    fun a_page_knows_its_surah_place_band_and_basmala_and_reading_it_saves_its_first_ayah() = runAppTest {
        val reading = Reading()
        val reader = ReadMushaf(quran, reading)
        val page = (reader.page(562) as AppResult.Success).value
        assertEquals("الملك", page.surah.name)
        assertEquals(Triple(29, 57, 1), Triple(page.juz, page.hizb, page.quarter))
        assertEquals(setOf(67), page.bands.keys)
        assertEquals(listOf("كلمة", "كلمة"), page.basmala.map { it.text }, "the basmala's words, without the end mark")
        reader.read(page)
        assertEquals(MushafPosition(562, AyahKey(67, 1)), reading.mushaf.value)
        assertEquals(listOf(562), reading.opened)
    }
}
