package app.albayt.server.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** What the program on the Mac is told, over a Quran of two surahs made for the test: 3 and 2 ayahs, 6 words each. */
class FollowTest {
    private var now = 1_000.0
    private val follow = Follow(arrayOf(3, 2), Array(5) { 6 }, Array(30) { 0 }, runs = false, now).also { it.begins(now) }

    private fun hears(word: String, vararg places: Double): dynamic {
        now += 500
        return JSON.parse(follow.hears(word, places.toTypedArray(), now))
    }

    private fun locked(surah: Int, ayah: Int, word: Int, confidence: Double): dynamic =
        hears("locked", surah.toDouble(), ayah.toDouble(), word.toDouble(), confidence)

    /** The first ayah is found: the first place of a live is a jump. */
    private fun finds() = repeat(TRIED.jumpLocks) { locked(1, 1, it + 1, 0.9) }

    private fun shows(said: dynamic, head: String, ayah: String?) {
        assertEquals(head, said.head.unsafeCast<String>())
        assertEquals(ayah, said.ayah?.unsafeCast<Array<Int>>()?.joinToString(":"))
    }

    @Test
    fun the_first_place_needs_four_words_and_a_new_ayah_two_and_it_says_how_sure_it_is() {
        shows(JSON.parse(follow.said()), "Finding", null)
        (1..3).forEach { shows(locked(1, 1, it, 0.9), "Unsure", null) }
        shows(locked(1, 1, 3, 0.9), "Unsure", null)
        val first = locked(1, 1, 4, 0.93)
        shows(first, "Following", "1:1")
        assertEquals(0.93, first.confidence.unsafeCast<Double>())
        repeat(2) { shows(locked(1, 2, 1, 0.99), "Following", "1:1") }
        shows(locked(1, 2, 2, 0.7), "Following", "1:2")
    }

    @Test
    fun unsure_it_holds_the_ayah_and_names_what_it_may_be() {
        finds()
        val unsure = hears("ambiguous", 1.0, 3.0, 1.0, 0.4, 2.0, 1.0, 1.0, 0.4)
        shows(unsure, "Unsure", "1:1")
        assertEquals("1:3 2:1", unsure.maybe.unsafeCast<Array<Array<Int>>>().joinToString(" ") { it.joinToString(":") })
        shows(hears("lost"), "Stopped", "1:1")
    }

    @Test
    fun a_persons_word_is_the_place_at_once_and_what_follows_goes_on_from_it() {
        finds()
        shows(JSON.parse(follow.puts(1, 3, now)), "Following", "1:3")
        follow.begins(now)
        shows(locked(1, 3, 1, 0.9), "Following", "1:3")
        (1..2).forEach { locked(2, 1, it, 0.9) }
        shows(JSON.parse(follow.said()), "Following", "2:1")
        // The same ayah said again is a word like any other, and an ayah the Quran does not have moves nothing.
        shows(JSON.parse(follow.puts(2, 1, now)), "Following", "2:1")
        shows(JSON.parse(follow.puts(2, 3, now)), "Following", "2:1")
    }

    @Test
    fun in_a_break_nothing_it_hears_moves_the_place_and_after_it_the_engine_begins_again() {
        finds()
        follow.recites(false, now)
        shows(locked(2, 1, 1, 0.99), "Following", "1:1")
        shows(locked(2, 1, 2, 0.99), "Following", "1:1")
        shows(JSON.parse(follow.recites(true, now)), "Finding", "1:1")
        follow.begins(now)
        shows(locked(1, 1, 5, 0.9), "Following", "1:1")
    }

    @Test
    fun held_to_a_portion_an_ayah_from_elsewhere_is_named_and_moves_nothing() {
        assertEquals(true, follow.holdsTo(arrayOf(1, 1, 1, 3), now))
        finds()
        locked(2, 1, 1, 0.99)
        locked(2, 1, 2, 0.99)
        val quoted = locked(2, 1, 3, 0.99)
        shows(quoted, "Unsure", "1:1")
        assertEquals("2:1", quoted.outside.unsafeCast<Array<Int>>().joinToString(":"))
        shows(locked(1, 1, 5, 0.9), "Following", "1:1")
        // Let go of the portion, the same ayah is followed.
        assertEquals(true, follow.holdsTo(emptyArray(), now))
        repeat(TRIED.jumpLocks) { locked(2, 1, it + 1, 0.99) }
        shows(JSON.parse(follow.said()), "Following", "2:1")
        assertEquals(false, follow.holdsTo(arrayOf(1, 1, 9, 9), now))
        assertEquals(false, follow.holdsTo(arrayOf(1, 3, 1, 1), now))
    }

    @Test
    fun an_engine_that_says_nothing_for_fifteen_seconds_has_stopped() {
        finds()
        shows(JSON.parse(follow.passes(now + 14_999)), "Following", "1:1")
        shows(JSON.parse(follow.passes(now + 15_000)), "Stopped", "1:1")
    }

    /** It did not pass its second round, so nobody gets it without asking for it by name. */
    @Test
    fun a_run_of_words_none_of_them_sure_is_taken_only_where_it_was_asked_for() {
        val ayahs = listOf(false, true).map { runs ->
            val follow = Follow(arrayOf(3, 2), Array(5) { 6 }, Array(30) { 0 }, runs, now)
            follow.puts(1, 1, now)
            follow.begins(now)
            val row = { word: Int -> arrayOf(1.0, 2.0, word.toDouble(), 0.2) }
            (1..5).map { JSON.parse<dynamic>(follow.hears("locked", row(it), now + 500 * it)) }
                .last().ayah.unsafeCast<Array<Int>>().joinToString(":")
        }
        assertEquals(listOf("1:1", "1:2"), ayahs)
    }

    @Test
    fun what_is_no_report_changes_nothing() {
        finds()
        val before = follow.said()
        assertEquals(before, follow.hears("a word of its own", arrayOf(1.0, 2.0, 1.0, 0.9), now))
        assertEquals(before, follow.hears("locked", arrayOf(1.0, 2.0, 1.0), now))
    }

    @Test
    fun counts_that_do_not_agree_are_refused() {
        assertFailsWith<IllegalArgumentException> { Follow(arrayOf(3, 2), Array(4) { 6 }, Array(24) { 0 }, false, now) }
        assertFailsWith<IllegalArgumentException> { Follow(arrayOf(3, 2), Array(5) { 6 }, Array(29) { 0 }, false, now) }
    }

    @Test
    fun what_reads_the_same_elsewhere_is_counted_from_the_words_it_is_given() {
        // Two rows of four, the same but for their first word.
        val words = "بيت ورد شجر قمر نجم ورد شجر قمر".split(" ").toTypedArray()
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), readAlike(words).toList())
    }

    @Test
    fun the_one_ayah_the_two_cut_differently_is_read_as_ours() {
        assertEquals(listOf(1, 2, 3, 3), (1..4).map { ours(37, 130, it) })
        assertEquals(4, ours(37, 129, 4))
    }
}
