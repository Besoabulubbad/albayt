package app.albayt.core.domain

import app.albayt.core.model.AyahKey
import app.albayt.core.model.KeptVerse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** How bookmarks become rows of the shelf (docs/specs/screens.md, "«المرجعيات»"): what was kept together is one row. */
class BookmarkRunsTest {

    private val start = Instant.fromEpochMilliseconds(1_800_000_000_000)

    /** Ayah [ayah] of [surah], kept [after] the start. */
    private fun kept(surah: Int, ayah: Int, after: Duration = Duration.ZERO) =
        KeptVerse(AyahKey(surah, ayah), start + after)

    /** The rows as «67:1-5», in the order they are listed. */
    private fun rows(kept: List<KeptVerse>): List<String> = BookmarkRuns.of(kept).map { run ->
        if (run.first == run.last) "${run.first}" else "${run.first}-${run.last.ayah}"
    }

    @Test
    fun ayahs_side_by_side_kept_with_one_press_are_one_row() {
        // Selecting five ayahs and pressing «علامة» keeps them one after the other, milliseconds apart.
        val pressed = (1..5).map { kept(67, it, after = (it * 40).milliseconds) }
        assertEquals(listOf("67:1-5"), rows(pressed))
        assertEquals(listOf("67:1-5"), rows(pressed.reversed()), "whatever order they are read in")
        assertEquals(start + 200.milliseconds, BookmarkRuns.of(pressed).single().keptAt, "its moment is its last one's")
    }

    @Test
    fun one_ayah_is_a_row_of_itself() {
        assertEquals(listOf("2:153"), rows(listOf(kept(2, 153))))
        assertEquals(emptyList(), rows(emptyList()))
    }

    @Test
    fun a_gap_in_the_middle_makes_two_rows() {
        // The bookmark of ayah 3 was taken off, or it was never among them.
        assertEquals(listOf("67:1-2", "67:4-5"), rows(listOf(1, 2, 4, 5).map { kept(67, it) }))
    }

    @Test
    fun two_runs_in_one_surah_are_two_rows_the_last_kept_first() {
        val first = (1..3).map { kept(2, it) }
        val later = (10..12).map { kept(2, it, after = 5.minutes) }
        assertEquals(listOf("2:10-12", "2:1-3"), rows(first + later))
    }

    @Test
    fun the_same_ayahs_kept_one_by_one_minutes_apart_are_a_row_each() {
        val oneByOne = (1..3).map { kept(67, it, after = (it * 3).minutes) }
        assertEquals(listOf("67:3", "67:2", "67:1"), rows(oneByOne))
    }

    @Test
    fun a_run_across_a_surah_s_end_is_two_rows() {
        // الفلق has five ayahs: its last two and the first two of الناس, kept with one press.
        val pressed = listOf(kept(113, 4), kept(113, 5), kept(114, 1), kept(114, 2))
        assertEquals(listOf("113:4-5", "114:1-2"), rows(pressed))
    }

    @Test
    fun an_ayah_kept_later_beside_a_run_is_a_row_of_its_own() {
        val pressed = listOf(kept(67, 1), kept(67, 2), kept(67, 3, after = 10.minutes))
        assertEquals(listOf("67:3", "67:1-2"), rows(pressed))
    }

    @Test
    fun together_is_at_most_two_seconds_from_the_first_of_a_run_to_its_last() {
        assertEquals(2.seconds, BookmarkRuns.TOGETHER)
        assertEquals(listOf("67:1-2"), rows(listOf(kept(67, 1), kept(67, 2, after = 2.seconds))))
        assertEquals(listOf("67:2", "67:1"), rows(listOf(kept(67, 1), kept(67, 2, after = 2001.milliseconds))))
        // Each a second and a half after the one before: the third is three seconds after the first, so it is apart.
        val slow = (1..3).map { kept(67, it, after = (it * 1500).milliseconds) }
        assertEquals(listOf("67:3", "67:1-2"), rows(slow))
    }

    @Test
    fun rows_of_one_moment_follow_the_mushaf() {
        assertEquals(listOf("2:5", "2:9", "67:1"), rows(listOf(kept(67, 1), kept(2, 9), kept(2, 5))))
    }
}
