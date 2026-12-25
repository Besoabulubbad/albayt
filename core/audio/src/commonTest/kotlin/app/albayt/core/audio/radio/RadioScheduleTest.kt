package app.albayt.core.audio.radio

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The radio's schedule ([RadioSchedule]): two phones given the same table, the same start of the loop and the same
 * moment must name the same place, for any table and any moment. So the rules are tried over many made-up tables and
 * moments, not over a few picked by hand.
 *
 * **Replaying a failure.** Every case is made from one number, its seed, and a failure names it:
 * `replay(seed) { … }` runs that one case again.
 */
class RadioScheduleTest {

    @Test
    fun any_moment_is_where_walking_surah_by_surah_from_the_loops_start_arrives() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        // Up to three loops after the start, and up to three before it: the loop runs for ever both ways.
        val apart = random.nextLong(-3 * schedule.loopMs, 3 * schedule.loopMs + 1)
        val walked = walk(table, apart)
        val place = schedule.at(began, began + apart)
        assertEquals(walked.surah, place.surah, "the surah on air, $apart ms from the start of $table")
        assertEquals(walked.intoMs, place.intoMs, "how far into it, $apart ms from the start of $table")
        assertEquals(table[place.surah - 1], place.lengthMs)
        assertEquals(place.surah % table.size + 1, place.nextSurah)
        assertEquals(began + apart, place.momentMs)
    }

    @Test
    fun two_moments_are_apart_by_the_time_between_them_around_the_loop() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val first = began + random.nextLong(-YEAR_MS, YEAR_MS)
        val second = began + random.nextLong(-YEAR_MS, YEAR_MS)
        val between = (second - first).mod(schedule.loopMs)
        val moved = (inLoop(table, schedule.at(began, second)) - inLoop(table, schedule.at(began, first)))
            .mod(schedule.loopMs)
        assertEquals(between, moved, "from $first to $second in a loop of ${schedule.loopMs} ms that began at $began")
    }

    @Test
    fun every_surah_is_reached_once_in_a_loop_and_in_order() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val joined = schedule.at(began, began + random.nextLong(-YEAR_MS, YEAR_MS))

        val reached = mutableListOf<RadioPlace>()
        var place = joined
        repeat(table.size + 1) {
            place = schedule.at(began, place.changeAtMs)
            reached += place
        }
        val inOrder = List(table.size + 1) { step -> (joined.surah - 1 + step + 1) % table.size + 1 }
        assertEquals(inOrder, reached.map { it.surah }, "each change is to the surah after; the first follows the last")
        assertTrue(reached.all { it.intoMs == 0L }, "each surah is joined at its start")
        assertEquals((1..table.size).toSet(), reached.dropLast(1).map { it.surah }.toSet(), "none is skipped")
        assertEquals(
            schedule.loopMs,
            reached.last().momentMs - reached.first().momentMs,
            "the same surah begins again exactly one loop later",
        )
    }

    @Test
    fun a_moment_exactly_on_a_change_belongs_to_the_new_surah() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val loop = random.nextLong(-3, 4) // loops before the start as well as after it
        var begins = began + loop * schedule.loopMs
        table.forEachIndexed { index, length ->
            val before = (index - 1 + table.size) % table.size
            val onChange = schedule.at(began, begins)
            assertEquals(index + 1, onChange.surah, "surah ${index + 1} is on air at its own first millisecond")
            assertEquals(0L, onChange.intoMs)
            assertEquals(length, onChange.untilChangeMs)

            val justBefore = schedule.at(began, begins - 1)
            assertEquals(before + 1, justBefore.surah, "one millisecond earlier it is still the surah before")
            assertEquals(table[before] - 1, justBefore.intoMs)
            assertEquals(1L, justBefore.untilChangeMs)
            assertEquals(index + 1, justBefore.nextSurah)
            assertEquals(begins, justBefore.changeAtMs)
            begins += length
        }
    }

    @Test
    fun the_next_change_is_in_the_future_and_landing_on_it_is_the_next_surah_at_its_start() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val moment = began + random.nextLong(-YEAR_MS, YEAR_MS)
        val place = schedule.at(began, moment)
        assertTrue(place.changeAtMs > moment, "the change at ${place.changeAtMs} is after $moment")
        assertTrue(place.intoMs in 0 until place.lengthMs, "${place.intoMs} ms into a surah of ${place.lengthMs} ms")
        assertEquals(place.lengthMs - place.intoMs, place.changeAtMs - moment)

        val landed = schedule.at(began, place.changeAtMs)
        assertEquals(place.nextSurah, landed.surah)
        assertEquals(0L, landed.intoMs)
        assertEquals(place.surah, schedule.at(began, place.changeAtMs - 1).surah, "and not a millisecond sooner")
    }

    @Test
    fun the_place_is_the_same_whichever_start_of_the_loop_is_given() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val moment = began + random.nextLong(-YEAR_MS, YEAR_MS)
        val otherStart = began + random.nextLong(-5, 6) * schedule.loopMs
        assertEquals(schedule.at(began, moment), schedule.at(otherStart, moment))
    }

    @Test
    fun a_table_of_one_surah_plays_it_again_and_again() = cases { random ->
        val length = random.length()
        val schedule = RadioSchedule(listOf(length))
        val began = random.moment()
        val moment = began + random.nextLong(-YEAR_MS, YEAR_MS)
        val place = schedule.at(began, moment)
        assertEquals(length, schedule.loopMs)
        assertEquals(1, place.surah)
        assertEquals(1, place.nextSurah, "the surah after the only surah is itself")
        assertEquals((moment - began).mod(length), place.intoMs)
        val again = schedule.at(began, place.changeAtMs)
        assertEquals(1, again.surah)
        assertEquals(0L, again.intoMs)
    }

    @Test
    fun a_surah_of_one_millisecond_is_on_air_for_exactly_that_millisecond() = cases { random ->
        val table = random.table().toMutableList()
        val short = random.nextInt(table.size)
        table[short] = 1
        val schedule = RadioSchedule(table)
        val began = random.moment()
        val itsMoment = began + random.nextLong(-3, 4) * schedule.loopMs + table.take(short).sum()

        val place = schedule.at(began, itsMoment)
        assertEquals(short + 1, place.surah)
        assertEquals(0L, place.intoMs)
        assertEquals(1L, place.untilChangeMs)
        assertEquals(itsMoment + 1, place.changeAtMs)
        if (table.size > 1) {
            assertEquals(place.nextSurah, schedule.at(began, itsMoment + 1).surah, "the next millisecond is not its")
            assertEquals(place.surah, schedule.at(began, itsMoment - 1).nextSurah, "nor is the one before")
        }
    }

    @Test
    fun a_loop_of_single_milliseconds_changes_at_every_millisecond() {
        val schedule = RadioSchedule(List(7) { 1L })
        assertEquals(7L, schedule.loopMs)
        val surahs = (-7L..13L).map { schedule.at(loopBeganMs = 0, momentMs = it).surah }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 1, 2, 3, 4, 5, 6, 7, 1, 2, 3, 4, 5, 6, 7), surahs)
    }

    @Test
    fun ten_years_on_the_place_is_the_one_reached_surah_by_surah() = cases(count = 20) { random ->
        val table = List(SURAHS) { random.nextLong(SHORTEST_SURAH_MS, LONGEST_SURAH_MS) }
        val schedule = RadioSchedule(table)
        val began = random.moment()
        for (apart in listOf(TEN_YEARS_MS, TEN_YEARS_MS + random.nextLong(schedule.loopMs), -TEN_YEARS_MS)) {
            val walked = walk(table, apart)
            val place = schedule.at(began, began + apart)
            assertEquals(walked.surah, place.surah, "$apart ms from the loop's start")
            assertEquals(walked.intoMs, place.intoMs, "$apart ms from the loop's start, with no millisecond lost")
        }
    }

    @Test
    fun the_first_and_the_last_moment_that_can_be_counted_have_a_place() = cases { random ->
        val table = random.table()
        val schedule = RadioSchedule(table)
        val began = if (random.nextBoolean()) random.nextLong() else random.moment()

        val last = schedule.at(began, Long.MAX_VALUE)
        val first = schedule.at(began, Long.MIN_VALUE)
        for (place in listOf(first, last)) {
            assertTrue(place.surah in 1..table.size)
            assertTrue(place.intoMs in 0 until place.lengthMs)
        }
        // One millisecond apart in time is one millisecond apart in the loop, at the very ends too (and no distance
        // at all in a loop of 1 ms, where every moment is the same place).
        val oneOn = 1L.mod(schedule.loopMs)
        val beforeLast = schedule.at(began, Long.MAX_VALUE - 1)
        assertEquals(oneOn, (inLoop(table, last) - inLoop(table, beforeLast)).mod(schedule.loopMs))
        val afterFirst = schedule.at(began, Long.MIN_VALUE + 1)
        assertEquals(oneOn, (inLoop(table, afterFirst) - inLoop(table, first)).mod(schedule.loopMs))

        assertEquals(Long.MIN_VALUE + first.untilChangeMs, first.changeAtMs)
        val refused = assertFailsWith<IllegalStateException> { last.changeAtMs }
        assertTrue("past the last moment" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun an_empty_table_is_refused() {
        val refused = assertFailsWith<IllegalArgumentException> { RadioSchedule(emptyList()) }
        assertTrue("empty" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun a_length_of_zero_or_less_is_refused_and_the_error_names_the_surah() = cases { random ->
        val table = random.table().toMutableList()
        val wrong = random.nextInt(table.size)
        val length = if (random.nextBoolean()) 0L else -random.length()
        table[wrong] = length
        val refused = assertFailsWith<IllegalArgumentException> { RadioSchedule(table) }
        assertTrue("Surah ${wrong + 1} " in refused.message.orEmpty(), refused.message)
        assertTrue("$length ms" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun a_table_too_long_to_count_is_refused() {
        val refused = assertFailsWith<IllegalArgumentException> { RadioSchedule(listOf(Long.MAX_VALUE, 5, 1)) }
        assertTrue("overflows at surah 2" in refused.message.orEmpty(), refused.message)
        assertEquals(Long.MAX_VALUE, RadioSchedule(listOf(Long.MAX_VALUE - 1, 1)).loopMs, "the longest that fits")
    }

    @Test
    fun the_same_seed_makes_the_same_case() {
        assertEquals(Random(FIRST_SEED).table(), Random(FIRST_SEED).table())
        var seen = 0L
        replay(FIRST_SEED + 3) { seen = it.moment() }
        assertEquals(Random(FIRST_SEED + 3).moment(), seen)
        val failure = assertFailsWith<AssertionError> { cases(count = 5) { assertEquals(1, 2) } }
        assertTrue("seed $FIRST_SEED" in failure.message.orEmpty(), failure.message)
    }
}

/** A place worked out the slow way, to compare with. */
private data class Walked(val surah: Int, val intoMs: Long)

/**
 * Where a loop is [apartMs] after its start (or before it, when negative), found one surah at a time with nothing
 * but adding and subtracting whole lengths: forwards from the first surah's start, backwards from the last one's end.
 */
private fun walk(table: List<Long>, apartMs: Long): Walked {
    var left = apartMs
    var index = 0
    if (left >= 0) {
        while (left >= table[index]) {
            left -= table[index]
            index = (index + 1) % table.size
        }
    } else {
        index = table.lastIndex
        left += table[index]
        while (left < 0) {
            index = (index - 1 + table.size) % table.size
            left += table[index]
        }
    }
    return Walked(index + 1, left)
}

/** A place as milliseconds from the first surah's start, added up here and not taken from the schedule. */
private fun inLoop(table: List<Long>, place: RadioPlace): Long = table.take(place.surah - 1).sum() + place.intoMs

/** Runs [check] over [count] made-up cases; a failure says which seed made the case, so it can be run again alone. */
private fun cases(count: Int = CASES, check: (Random) -> Unit) {
    repeat(count) { replay(FIRST_SEED + it, check) }
}

private fun replay(seed: Long, check: (Random) -> Unit) {
    try {
        check(Random(seed))
    } catch (failure: AssertionError) {
        throw AssertionError("seed $seed: ${failure.message}", failure)
    } catch (crash: RuntimeException) {
        throw AssertionError("seed $seed: the schedule threw $crash", crash)
    }
}

/**
 * A table of 1 to 150 lengths. Most are of one kind, so that the rare shapes come up often: every surah 1 ms, a few
 * milliseconds each, the lengths of real recitations, or days long; and the last kind mixes them all.
 */
private fun Random.table(): List<Long> {
    val size = when (nextInt(6)) {
        0 -> 1
        1 -> 2
        2 -> SURAHS
        else -> nextInt(1, 151)
    }
    val kind = nextInt(5)
    return List(size) {
        when (kind) {
            0 -> 1L
            1 -> nextLong(1, 6)
            2 -> nextLong(SHORTEST_SURAH_MS, LONGEST_SURAH_MS)
            3 -> nextLong(1, 3 * DAY_MS)
            else -> length()
        }
    }
}

/** One length: 1 ms, a few, a real surah's, or days. */
private fun Random.length(): Long = when (nextInt(4)) {
    0 -> 1L
    1 -> nextLong(1, 6)
    2 -> nextLong(SHORTEST_SURAH_MS, LONGEST_SURAH_MS)
    else -> nextLong(1, 3 * DAY_MS)
}

/** A moment a loop began, in milliseconds since 1970: some three centuries either side, so before 1970 too. */
private fun Random.moment(): Long = nextLong(-MOMENTS_MS, MOMENTS_MS)

/** The first case's seed; case n is made from this plus n. A fixed number, so every run tries the same cases. */
private const val FIRST_SEED = 20_261_224L
private const val CASES = 2_000
private const val SURAHS = 114
private const val DAY_MS = 86_400_000L
private const val YEAR_MS = 365 * DAY_MS
private const val TEN_YEARS_MS = 3_652 * DAY_MS // ten years with two leap days
private const val MOMENTS_MS = 10_000_000_000_000L

/** About the shortest and the longest surah of the app's reciter, to make tables of a real shape. */
private const val SHORTEST_SURAH_MS = 18_000L
private const val LONGEST_SURAH_MS = 7_900_000L
