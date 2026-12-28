package app.albayt.core.voice

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** When a phone that sends its microphone is found to be speaking to nobody (docs/specs/realtime.md). */
class ReachTest {
    private val reach = Reach(lostAfter = 4.seconds)

    @Test
    fun a_server_that_goes_on_answering_is_never_lost_whatever_the_pauses_under_the_four_seconds() {
        listOf(0 to 10L, 1 to 10L, 2 to 10L, 3 to 11L, 4 to 11L, 6 to 11L, 7 to 900L).forEach { (at, count) ->
            assertFalse(reach.isLost(count, at.seconds), "at $at")
        }
    }

    @Test
    fun one_that_has_said_nothing_for_four_seconds_is_lost() {
        assertFalse(reach.isLost(10, 0.seconds))
        assertFalse(reach.isQuiet)
        assertFalse(reach.isLost(10, 3.seconds))
        assertTrue(reach.isQuiet)
        assertTrue(reach.isLost(10, 4.seconds))
    }

    @Test
    fun a_phone_with_no_network_is_cut_off_after_a_second_of_silence() {
        (0..20).forEach { assertFalse(reach.isLost(10L * it, it.seconds, isOffline = true), "at $it") }
        assertFalse(reach.isLost(200, 20.5.seconds, isOffline = true))
        assertTrue(reach.isLost(200, 21.seconds, isOffline = true))
    }

    /** The library is taking its connection up by itself: closed in the middle of that, it may end the app. */
    @Test
    fun a_network_that_was_gone_for_less_than_a_second_is_given_the_whole_time_once_it_is_back() {
        assertFalse(reach.isLost(10, 0.seconds))
        assertFalse(reach.isLost(10, 0.9.seconds, isOffline = true))
        assertFalse(reach.isLost(10, 1.4.seconds), "it is back")
        assertFalse(reach.isLost(10, 5.3.seconds))
        assertTrue(reach.isLost(10, 5.4.seconds))
    }
}

/** The two ways together, as the engine asks of them each second. */
class WaysTest {

    private val ways = Ways()

    private fun hears(count: Long?, at: Int) = ways.areLost(count, null, at.seconds)

    @Test
    fun a_listener_whose_sound_stops_coming_is_told_after_five_seconds() {
        (0..3).forEach { assertFalse(hears(1000L * (it + 1), it)) }
        assertFalse(ways.isQuiet)
        (4..7).forEach { assertFalse(hears(4000, it), "at $it") }
        assertTrue(ways.isQuiet, "it is looked at again sooner")
        assertTrue(hears(4000, 8))
    }

    @Test
    fun one_whose_phone_has_no_network_is_told_after_one() {
        (0..3).forEach { assertFalse(ways.areLost(1000L * (it + 1), null, it.seconds)) }
        assertFalse(ways.areLost(4000, null, 3.5.seconds, isOffline = true))
        assertTrue(ways.areLost(4000, null, 4.seconds, isOffline = true))
    }

    @Test
    fun a_silent_room_in_which_the_two_ask_each_other_every_few_seconds_is_not_a_lost_one() {
        (0..60).forEach { at -> assertFalse(hears(10L + at / 4, at), "at $at") }
    }

    /**
     * The pauses as they were measured in two minutes of a silent room (28 December 2026): 2.7 seconds between two
     * answers, 2.1 between two questions of the server's. On a real Wi-Fi one of either is lost now and then.
     */
    @Test
    fun one_answer_or_one_question_lost_in_a_silent_room_is_no_cut() {
        for (lost in listOf("responsesReceived", "requestsReceived")) {
            for (nth in 1..20) {
                val room = SilentRoom(lost, nth)
                val listener = Ways()
                (0..70).forEach { at ->
                    assertFalse(listener.areLost(room.count(ServerIsThere.ByWhatItHears, at), null, at.seconds), "$at")
                }
            }
        }
    }

    /** What the phone sends goes nowhere, and what the server asks goes on arriving: whoever speaks is told. */
    @Test
    fun a_server_that_asks_and_does_not_answer_is_lost_to_whoever_speaks() {
        val room = SilentRoom(answersUntil = 10)
        val cut = (0..30).first { at ->
            val hearing = room.count(ServerIsThere.ByWhatItHears, at)
            ways.areLost(hearing, room.count(ServerIsThere.ByWhatItAnswers, at), at.seconds)
        }
        assertTrue(cut in 11..15, "at $cut")
    }

    /** With nobody's sound in the room there may be no such way at all, and later there is. */
    @Test
    fun a_way_that_nothing_has_come_by_yet_is_not_lost() {
        (0..30).forEach { assertFalse(ways.areLost(0, null, it.seconds, isOffline = it > 9)) }
        (31..60).forEach { assertFalse(hears(null, it)) }
        assertFalse(hears(900, 61))
        assertTrue(hears(900, 66))
    }

    @Test
    fun whoever_speaks_is_told_first() {
        assertFalse(ways.areLost(10, 10, 0.seconds))
        assertFalse(ways.areLost(10, 10, 3.seconds))
        assertTrue(ways.areLost(10, 10, 4.seconds))
        assertFalse(Ways().run { areLost(10, 10, 0.seconds) || areLost(20, 20, 4.seconds) })
        assertTrue(Ways().run { areLost(10, 10, 0.seconds) || areLost(20, 10, 4.seconds) }, "though it hears")
    }

    @Test
    fun a_microphone_opened_again_is_not_judged_by_when_the_last_one_was_heard() {
        assertFalse(ways.areLost(10, 10, 0.seconds))
        (1..20).forEach { assertFalse(ways.areLost(10L + it, null, it.seconds)) }
        assertFalse(ways.areLost(31, 10, 21.seconds))
        assertFalse(ways.areLost(32, 11, 22.seconds))
    }
}

/** What a phone counts in a silent room: the [nth] of the [lost] missing, or no answer after a while. */
private class SilentRoom(
    private val lost: String? = null,
    private val nth: Int = 0,
    private val answersUntil: Int = Int.MAX_VALUE,
) {
    fun count(way: ServerIsThere, at: Int): Long = way.counts.sumOf { of ->
        val came = when (of) {
            "responsesReceived" -> (minOf(at, answersUntil) / ANSWERED_EVERY).toInt()
            "requestsReceived" -> (at / ASKED_EVERY).toInt()
            else -> 0
        }
        1L + if (of == lost && came >= nth) came - 1 else came
    }

    private companion object {
        const val ANSWERED_EVERY = 2.7
        const val ASKED_EVERY = 2.1
    }
}
