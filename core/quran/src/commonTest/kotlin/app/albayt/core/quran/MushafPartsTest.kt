package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.MushafParts
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Where a surah, a hizb and a quarter end, as «استمع حتى» stops a recitation (design v10 Q5): proven for every ayah
 * of the Mushaf on the real data. The ends are worked out from the hizbs' file; they are judged here by the
 * database's own table of quarters, which is another source.
 */
class MushafPartsTest : PlatformTest() {

    private val dispatchers by lazy { TestDispatcherProvider() }
    private val reader by lazy { SqlQuranReader(QuranDatabaseProvider(newTestStorage()), dispatchers) }

    private fun <T> AppResult<T>.value(): T = (this as AppResult.Success).value

    @Test
    fun for_every_ayah_each_end_is_the_last_ayah_of_the_part_it_is_in() = runAppTest {
        val surahs = reader.surahs().value()
        val parts = MushafParts(surahs, BundledContentReader(reader, dispatchers).hizbs().value())
        val ayahs = surahs.flatMap { surah -> (1..surah.ayahCount).map { AyahKey(surah.number, it) } }
        assertEquals(6236, ayahs.size)
        val place = ayahs.associateWith { reader.position(it).value() }
        val order = ayahs.withIndex().associate { (index, key) -> key to index }

        /** [end] is in the same part as [key], not before it, and the ayah after it begins another part. */
        fun <T> check(what: String, key: AyahKey, end: AyahKey, part: (AyahKey) -> T) {
            assertTrue(end in parts, "$what of $key: $end is an ayah")
            assertTrue(key <= end, "$what of $key: $end is not behind it")
            assertEquals(part(key), part(end), "$what of $key: $end is in the same part")
            val after = ayahs.getOrNull(order.getValue(end) + 1) ?: return
            assertTrue(part(after) != part(key), "$what of $key: $after, after $end, begins another part")
        }

        ayahs.forEach { key ->
            check("the surah's end", key, parts.surahEnd(key)) { it.surah }
            check("the hizb's end", key, parts.hizbEnd(key)) { place.getValue(it).hizb }
            check("the quarter's end", key, parts.quarterEnd(key)) { place.getValue(it).run { hizb to quarter } }
        }
        assertEquals(114, ayahs.map(parts::surahEnd).toSet().size)
        assertEquals(60, ayahs.map(parts::hizbEnd).toSet().size)
        assertEquals(240, ayahs.map(parts::quarterEnd).toSet().size)
        assertEquals(AyahKey(114, 6), parts.last)
    }

    @Test
    fun the_ends_a_reader_of_the_mushaf_knows() = runAppTest {
        val parts = MushafParts(reader.surahs().value(), BundledContentReader(reader, dispatchers).hizbs().value())
        val fatiha = AyahKey(1, 1)
        assertEquals(AyahKey(1, 7), parts.end(ListenUntil.SurahEnd, fatiha))
        assertEquals(AyahKey(2, 25), parts.end(ListenUntil.QuarterEnd, fatiha), "the first quarter runs on into البقرة")
        assertEquals(AyahKey(2, 74), parts.end(ListenUntil.HizbEnd, fatiha))
        assertEquals(AyahKey(2, 141), parts.end(ListenUntil.HizbEnd, AyahKey(2, 75)), "the end of the first juz")
        assertEquals(AyahKey(2, 286), parts.end(ListenUntil.SurahEnd, AyahKey(2, 255)))
        assertEquals(AyahKey(3, 7), parts.end(ListenUntil.Ayah(AyahKey(3, 7)), AyahKey(2, 255)))
        assertEquals(AyahKey(114, 6), parts.end(ListenUntil.QuarterEnd, AyahKey(114, 6)))
        assertEquals(false, AyahKey(2, 287) in parts)
        assertEquals(true, AyahKey(2, 286) in parts)
    }
}
