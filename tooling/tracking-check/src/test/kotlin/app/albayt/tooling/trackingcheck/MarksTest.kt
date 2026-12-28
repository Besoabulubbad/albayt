package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import app.albayt.core.tracking.Candidate
import app.albayt.core.tracking.EngineState
import app.albayt.core.tracking.Head
import app.albayt.core.tracking.Hearing
import app.albayt.core.tracking.ListenerSees
import app.albayt.core.tracking.Mode
import app.albayt.core.tracking.Place
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.RunNumbers
import app.albayt.core.tracking.Span
import app.albayt.core.tracking.TrackingRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The marks of the scorer itself: a wrong ayah planted on the wheel is found and timed, and what is only late or held
 * is not called wrong. Places are numbers; no word of the Quran is here.
 */
class MarksTest {

    /** Four ayahs of ten seconds each, from the second second. */
    private val recited = List(4) { Recited(Ayah(1, it + 1), 2_000L + it * 10_000, 12_000L + it * 10_000) }

    private fun on(at: Long, ayah: Int?, head: Head = Head.Following) =
        Change(at, ListenerSees(ayah?.let { Place(Ayah(1, it), 1) }, head))

    @Test
    fun a_wheel_that_follows_half_a_second_behind_is_late_and_never_wrong() {
        val marks = marks(recited, listOf(on(0, null, Head.Finding)) + recited.map { on(it.from + 500, it.ayah.ayah) })
        assertEquals(0, marks.wrong)
        assertEquals(emptyList(), marks.falseJumps)
        assertEquals(500, marks.time[Seen.Nothing])
        // The second before an ayah begins is not counted late for the one that comes, so three gaps of half a second.
        assertEquals(1_500, marks.time[Seen.Late])
        assertEquals(500, marks.firstPlace)
        assertEquals(List(4) { 500L }, marks.delays)
        assertEquals(emptyList(), marks.neverShown)
    }

    @Test
    fun an_ayah_nobody_recited_is_wrong_from_the_moment_it_is_shown_until_it_is_gone() {
        val marks = marks(recited, listOf(on(0, 1), on(15_000, 9), on(18_200, 2), on(22_000, 3), on(32_000, 4)))
        assertEquals(3_200, marks.wrong)
        assertEquals(3_200, marks.longestWrong)
        assertEquals(listOf(15_000L to Ayah(1, 9)), marks.falseJumps)
    }

    @Test
    fun an_unsure_head_does_not_excuse_an_ayah_that_was_wrong_when_the_wheel_came_to_it() {
        val marks = marks(recited, listOf(on(0, 1), on(12_000, 2), on(15_000, 9), on(15_100, 9, Head.Unsure)))
        assertEquals(42_000 - 15_000, marks.wrong)
    }

    @Test
    fun the_last_sure_ayah_is_held_while_the_wheel_says_it_is_not_sure_and_wrong_when_it_says_it_follows() {
        val held = marks(recited, listOf(on(0, 1), on(12_500, 1, Head.Unsure)))
        assertEquals(0, held.wrong)
        assertTrue(held.time.getValue(Seen.Held) > 25_000)
        val claims = marks(recited, listOf(on(0, 1)))
        assertEquals(LATE_AT_MOST + TENTH, claims.time[Seen.Late])
        assertEquals(30_000 - LATE_AT_MOST - TENTH, claims.wrong)
    }

    @Test
    fun an_ayah_the_wheel_never_came_to_is_named() {
        val marks = marks(recited, listOf(on(0, 1), on(12_000, 2), on(32_500, 4)))
        assertEquals(listOf(Ayah(1, 3)), marks.neverShown)
    }

    /** The reciter stops at the second ayah for half a minute, talks, and quotes; then he goes on with the third. */
    private val explained = listOf(
        Recited(Ayah(1, 1), 0, 10_000),
        Recited(Ayah(1, 2), 10_000, 20_000),
        Recited(Ayah(1, 3), 50_000, 60_000),
    )

    @Test
    fun while_a_reciter_talks_the_ayah_he_stopped_at_is_right_and_one_he_only_quoted_is_wrong() {
        val held = listOf(on(0, 1), on(10_500, 2), on(24_000, 2, Head.Unsure), on(50_800, 3))
        assertEquals(0, marks(explained, held).wrong)
        val fooled = marks(explained, listOf(on(0, 1), on(10_500, 2), on(30_000, 9), on(31_500, 2), on(50_800, 3)))
        assertEquals(1_500, fooled.wrong)
        assertEquals(listOf(30_000L to Ayah(1, 9)), fooled.falseJumps)
    }

    @Test
    fun a_real_jump_is_timed_from_its_first_word_to_its_ayah_on_the_wheel_or_to_the_next_that_came() {
        val jumped = listOf(recited[0], Recited(Ayah(1, 40), 12_000, 14_000), Recited(Ayah(1, 41), 14_000, 40_000))
        assertEquals(listOf(1_700L), marks(jumped, listOf(on(0, 1), on(13_700, 40))).recoveries)
        assertEquals(listOf(6_000L), marks(jumped, listOf(on(0, 1), on(18_000, 41))).recoveries)
    }

    /** A hundred ayahs of ten words. */
    private object Small : QuranShape {
        override fun ayahsIn(surah: Int) = if (surah == 1) 100 else 0
        override fun wordsIn(ayah: Ayah) = if (ayah.surah == 1 && ayah.ayah in 1..100) 10 else 0
        override fun alike(ayah: Ayah, word: Int) = 0
        override fun hizb(number: Int): Span? = null
    }

    @Test
    fun the_app_s_own_rules_stand_between_the_engine_and_what_is_marked() {
        fun lock(at: Long, ayah: Int, word: Int) =
            Report(at, Hearing(EngineState.Locked, listOf(Candidate(Ayah(1, ayah), word, 1.0))))
        val range = TrackingRange.Of(Portion.Range(Ayah(1, 1), Ayah(1, 4)))
        val reports = listOf(
            lock(2_500, 1, 1),
            lock(3_000, 1, 2),
            lock(12_500, 2, 1),
            lock(15_000, 50, 1),
            lock(15_500, 50, 2),
        )
        // Held to its range the wheel never goes to the ayah that was not recited; let go anywhere, it does.
        val locked = marks(recited, shown(reports, range, Mode.Locked, numbers("10,3,0.5,0.8,2,60"), Small, 42_000))
        assertEquals(emptyList(), locked.falseJumps)
        val open = marks(recited, shown(reports, range, Mode.Open, numbers("10,3,0.5,0.8,2,60"), Small, 42_000))
        assertEquals(listOf(Ayah(1, 50)), open.falseJumps.map { it.second })
        assertTrue(open.wrong > 0)
    }

    @Test
    fun numbers_are_read_with_a_run_of_words_or_without() {
        assertEquals(null, numbers("8,3,0.5,0.8,4,15,2,0.6").run)
        assertEquals(RunNumbers(0.05, words = 3, elsewhere = 5), numbers("8,3,0.5,0.8,4,15,2,0.6,0.05,3,5").run)
    }

    @Test
    fun what_a_phone_wrote_down_is_marked_as_the_rules_own_wheel_is() {
        val file = kotlin.io.path.createTempFile("phone", ".tsv").toFile().apply { deleteOnExit() }
        file.writeText("-900\t-\tByHand\n1000\t1:1\tByHand\n12500\t1:2\tFollowing\n22400\t1:4\tUnsure\n")
        val marks = marks(recited, wheel(file))
        assertEquals(listOf(0L, 500L, null, 0L), marks.came)
        assertEquals(listOf(22_400L to Ayah(1, 4)), marks.falseJumps)
    }
}
