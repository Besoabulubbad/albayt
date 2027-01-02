package app.albayt.core.clip

import app.albayt.core.model.ClipRun
import app.albayt.core.model.SaidWord
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The times of the recitation: how the table is read, and the table in the app held to what any clip needs of it. */
class ClipTimesTest {
    private val times = ClipTimes { TABLE.readBytes() }

    @Test
    fun the_ayahs_of_a_run_are_found_by_the_shortest_way_through_what_is_heard() {
        // The reciter says ayahs 1 to 3, goes back to 2, and goes on to 4.
        val sound = sound(1, 2, 3, 2, 3, 4)
        assertEquals(listOf(1_000L), sound.of(ClipRun(9, 2, 2)).map { it.startMs }, "the first time it is said")
        assertEquals(listOf(1, 2), sound.of(ClipRun(9, 1, 2)).map { it.ayah })
        assertEquals(listOf(3_000L, 4_000L, 5_000L), sound.of(ClipRun(9, 2, 4)).map { it.startMs })
        assertEquals(listOf(1, 2, 3, 2, 3, 4), sound.of(ClipRun(9, 1, 4)).map { it.ayah }, "as he said it")
        assertFailsWith<IllegalStateException> { sound.of(ClipRun(9, 5, 5)) }
    }

    @Test
    fun a_score_is_counted_from_the_clip_s_own_beginning() {
        val score = sound(1, 2, 3).score(ClipRun(9, 2, 3))
        assertEquals(2_000, score.lengthMs)
        assertEquals(listOf(SaidWord(2, 1, 100), SaidWord(3, 1, 1_100)), score.words)
        assertEquals(true to false, score.joinedBefore to score.joinedAfter)
    }

    @Test
    fun a_moment_and_its_place_in_the_file_are_each_other_s() {
        val sound = SurahSound(9, bytes = 1_000_000, tag = 500, kbps = 320, heard = emptyList())
        assertEquals(500, sound.byteAt(0))
        assertEquals(40_500, sound.byteAt(1_000))
        assertEquals(1_000, sound.msAt(40_500))
        assertEquals(500, sound.byteAt(-700), "not before the sound begins")
        assertEquals(1_000_000, sound.byteAt(9_999_999), "nor after it ends")
    }

    @Test
    fun the_table_holds_every_ayah_in_order_within_its_file() = runTest {
        var heard = 0
        var longest = 0L
        for (number in 1..114) {
            val surah = times.surah(number)
            val ayahs = surah.heard.map { it.ayah }
            assertEquals((1..ayahs.max()).toList(), ayahs.distinct().sorted(), "surah $number")
            heard += ayahs.distinct().size
            surah.heard.zipWithNext().forEach { (one, next) ->
                // Two ayahs may share the silence between them, and nothing that is said.
                assertTrue(one.endMs - next.startMs < 400, "$number:${one.ayah} runs into ${next.ayah}")
                assertTrue(one.times.last() < next.startMs, "$number:${one.ayah} has a word in ${next.ayah}")
            }
            surah.heard.forEach { ayah ->
                val at = "$number:${ayah.ayah}"
                assertTrue(ayah.endMs > ayah.startMs, at)
                assertTrue(ayah.times.toList() == ayah.times.sorted(), "$at goes back in time")
                assertTrue(
                    ayah.times.first() >= ayah.startMs && ayah.times.last() < ayah.endMs,
                    "$at: a word outside it",
                )
                longest = maxOf(longest, ayah.endMs - ayah.startMs)
            }
            assertTrue(surah.byteAt(surah.heard.last().endMs) < surah.bytes, "surah $number ends before its file does")
        }
        assertEquals(6_236, heard)
        // With its last two seconds the longest ayah is a clip, so any one ayah is.
        assertEquals(134_760, longest)
    }

    @Test
    fun another_file_in_its_place_is_refused() = runTest {
        assertFailsWith<IllegalStateException> { ClipTimes { "XXXX".encodeToByteArray() }.surah(1) }
        assertFailsWith<IllegalStateException> { ClipTimes { TABLE.readBytes() + 0 }.surah(1) }
    }
}

/** Ayahs of a second each, said in this order, each of one word; the reciter does not stop before the second heard. */
internal fun sound(vararg ayahs: Int, bytes: Long = 100_000) = SurahSound(
    surah = 9,
    bytes = bytes,
    tag = 0,
    kbps = 192,
    heard = ayahs.mapIndexed { at, ayah ->
        val start = at * 1_000L
        HeardAyah(ayah, start, start + 1_000, at == 1, at == 0, intArrayOf(1), longArrayOf(start + 100))
    },
)

internal val TABLE = File("src/commonMain/composeResources/files/times.bin")
