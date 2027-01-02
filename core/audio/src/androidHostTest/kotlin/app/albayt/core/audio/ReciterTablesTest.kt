package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationFiles
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.LOOP_BEGAN_MS
import app.albayt.core.audio.radio.OnAirStations
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Reciter
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The reciters' tables as they are in the app (ADR 0076; docs/testing/recitation.md): every ayah, once, in order. */
class ReciterTablesTest {
    private val tabled = Reciter.entries.filter { ReciterPlaces.of(it) != null }

    private fun table(reciter: Reciter) =
        assertNotNull(File("src/commonMain/composeResources/files/${reciter.code}.bin").takeIf { it.exists() })

    @Test
    fun every_ayah_is_heard_in_its_order_and_none_begins_before_the_last_one_ended() = runTest {
        for (reciter in tabled) {
            val times = ReciterTimes { table(reciter).readBytes() }
            val surahs = (1..AyahKey.SURAH_COUNT).map { times.surah(it) }
            assertEquals(AYAHS, surahs.sumOf { it.size }, "$reciter")
            assertEquals(listOf(7, 286, 200), surahs.take(3).map { it.size })
            surahs.forEachIndexed { index, ayahs ->
                assertEquals((1..ayahs.size).map { AyahKey(index + 1, it) }, ayahs.map { it.key }, "$reciter")
                ayahs.zipWithNext { one, next -> assertTrue(one.toMs <= next.fromMs, "$reciter ${next.key}") }
                assertTrue(ayahs.all { it.toMs - it.fromMs >= SECOND_MS }, "$reciter $index: an ayah under a second")
            }
        }
    }

    @Test
    fun the_last_ayah_ends_within_the_file_by_its_size() = runTest {
        for (reciter in tabled) {
            val times = ReciterTimes { table(reciter).readBytes() }
            for (surah in 1..AyahKey.SURAH_COUNT) {
                val lasts = RecitationFiles.bytes(surah, reciter) / bytesOfMs(reciter)
                val left = lasts - times.surah(surah).last().toMs
                assertTrue(left in 0..MOST_LEFT_MS, "$reciter $surah: $left ms after its last ayah")
            }
        }
    }

    /** Every file of a reciter is of one rate: 96 thousand bits a second is twelve bytes a millisecond. */
    private fun bytesOfMs(reciter: Reciter) = when (reciter) {
        Reciter.AliJaber -> error("no table of his is in the app")
        Reciter.MuhammadAyyub, Reciter.SaadGhamdi -> 12
        Reciter.MahmoudHusary -> 16
    }

    /** «الصافات» ١٥١ is said twice in a row: one ayah in the table, lit for both, and as long as both. */
    @Test
    fun an_ayah_said_twice_in_a_row_is_one_as_long_as_both() = runTest {
        val said = ReciterTimes { table(Reciter.MahmoudHusary).readBytes() }.surah(37)
        val twice = said.single { it.key == AyahKey(37, 151) }
        assertTrue(twice.fromMs in 1_706_000..1_706_690, "its first saying: ${twice.fromMs}")
        assertEquals(1_724_706, twice.toMs, "its second's end, joined to the next ayah")
    }

    /** سعد الغامدي says ten ayahs twice in a row: each is one, over both sayings. */
    @Test
    fun each_ayah_that_saad_ghamdi_says_twice_is_one() = runTest {
        val times = ReciterTimes { table(Reciter.SaadGhamdi).readBytes() }
        for ((key, given) in SAID_TWICE) {
            val ayah = times.surah(key.surah).single { it.key == key }
            assertTrue(abs(ayah.fromMs - given.first) <= NEAR_MS, "$key begins at ${ayah.fromMs}")
            assertTrue(abs(ayah.toMs - given.last) <= NEAR_MS, "$key ends at ${ayah.toMs}")
        }
    }

    /** A station for each reciter (ADR 0077): a surah is on air from its file's beginning to its last ayah's end. */
    @Test
    fun a_reciters_station_is_on_air_by_the_times_their_recitation_is_followed_by() = runTest {
        val times = tabled.associateWith { ReciterTimes { table(it).readBytes() } }
        val stations = OnAirStations(times)
        times.forEach { (reciter, ayahs) ->
            val station = assertIs<AppResult.Success<RadioStation>>(stations.station(reciter.code)).value
            assertEquals(reciter.code, station.id)
            assertEquals(LOOP_BEGAN_MS, station.loopBeganMs)
            assertEquals(
                (1..AyahKey.SURAH_COUNT).map { ayahs.surah(it).last().toMs },
                station.table.map { it.lengthMs },
            )
            assertTrue(station.table.all { it.startMs == 0L })
        }
        assertEquals(Reciter.Default.code, FIRST_STATION)
    }

    @Test
    fun another_file_in_its_place_is_refused() = runTest {
        val good = table(Reciter.MuhammadAyyub).readBytes()
        assertFailsWith<IllegalStateException> { ReciterTimes { "XXXX".encodeToByteArray() + good }.surah(1) }
        assertFailsWith<IllegalStateException> { ReciterTimes { good + 0 }.surah(1) }
    }

    private companion object {
        const val AYAHS = 6236
        const val SECOND_MS = 1000
        const val MOST_LEFT_MS = 12_000L

        /** From the first saying's beginning to the second's end, as mp3quran.net gives them. */
        val SAID_TWICE = mapOf(
            AyahKey(16, 109) to 1_750_950..1_764_450,
            AyahKey(21, 50) to 689_160..711_190,
            AyahKey(23, 102) to 1_103_497..1_121_881,
            AyahKey(36, 26) to 242_100..252_469,
            AyahKey(37, 143) to 842_400..855_134,
            AyahKey(39, 39) to 726_729..738_858,
            AyahKey(40, 71) to 1_123_800..1_139_390,
            AyahKey(43, 77) to 863_081..882_980,
            AyahKey(85, 15) to 102_011..107_731,
            AyahKey(90, 13) to 53_314..56_795,
        )

        /** The table measures the silence around an ayah and keeps some of it: 440 ms more at the most, after 40:71. */
        const val NEAR_MS = 500
    }
}
