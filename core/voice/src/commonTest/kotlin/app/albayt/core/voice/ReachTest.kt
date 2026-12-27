package app.albayt.core.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** When a phone that sends its microphone is found to be speaking to nobody (docs/specs/realtime.md). */
class ReachTest {
    private val reach = Reach(lostAfter = 4.seconds)

    @Test
    fun a_server_that_goes_on_answering_is_never_lost_whatever_the_pauses_under_the_four_seconds() {
        listOf(0 to 10L, 1 to 10L, 2 to 10L, 3 to 11L, 4 to 11L, 6 to 11L, 7 to 900L).forEach { (at, count) ->
            assertNull(reach.heard(count, at.seconds), "at $at")
        }
        assertFalse(reach.isLost)
    }

    @Test
    fun one_that_has_said_nothing_for_four_seconds_is_lost_once_and_back_with_its_first_word() {
        assertNull(reach.heard(10, 0.seconds))
        assertNull(reach.heard(10, 3.seconds))
        assertEquals(true, reach.heard(10, 4.seconds))
        assertTrue(reach.isLost)
        assertNull(reach.heard(10, 9.seconds), "said once")
        assertEquals(false, reach.heard(12, 10.seconds))
        assertNull(reach.heard(12, 13.seconds), "and the four seconds begin anew")
        assertEquals(true, reach.heard(12, 14.seconds))
    }

    @Test
    fun a_connection_made_anew_counts_from_nothing_and_is_back_only_once_it_was_heard() {
        reach.heard(500, 0.seconds)
        assertEquals(true, reach.heard(500, 4.seconds))
        assertNull(reach.heard(0, 5.seconds), "the old one was let go: nobody has answered")
        assertNull(reach.heard(0, 6.seconds))
        assertEquals(false, reach.heard(3, 7.seconds))
    }
}

/** The two ways together, as the engine asks of them each second. */
class WaysTest {

    private val ways = Ways()

    private fun hears(count: Long?, at: Int) = ways.heard(count, null, at.seconds)

    @Test
    fun a_listener_whose_sound_stops_coming_is_told_after_five_seconds_and_told_when_it_is_back() {
        (0..3).forEach { assertNull(hears(1000L * (it + 1), it)) }
        (4..7).forEach { assertNull(hears(4000, it), "at $it") }
        assertEquals(true, hears(4000, 8))
        assertNull(hears(4000, 12), "once")
        assertEquals(false, hears(4100, 13))
    }

    @Test
    fun a_silent_room_in_which_the_two_ask_each_other_every_few_seconds_is_not_a_lost_one() {
        (0..60).forEach { at -> assertNull(hears(10L + at / 4, at), "at $at") }
    }

    /** With nobody's sound in the room there may be no such way at all, and later there is. */
    @Test
    fun a_way_that_nothing_has_come_by_yet_is_not_lost() {
        (0..30).forEach { assertNull(hears(0, it)) }
        (31..60).forEach { assertNull(hears(null, it)) }
        assertNull(hears(900, 61))
        assertEquals(true, hears(900, 66))
    }

    @Test
    fun cut_off_on_both_the_phone_is_told_once_and_is_back_when_both_are() {
        assertNull(ways.heard(10, 10, 0.seconds))
        assertEquals(true, ways.heard(10, 10, 4.seconds), "who speaks is told first")
        assertTrue(ways.isSpeakingLost)
        assertNull(ways.heard(10, 10, 5.seconds))
        assertNull(ways.heard(10, 20, 6.seconds), "it speaks again, and hears nothing yet")
        assertEquals(false, ways.heard(20, null, 7.seconds))
    }

    @Test
    fun a_microphone_opened_again_is_not_judged_by_when_the_last_one_was_heard() {
        assertNull(ways.heard(10, 10, 0.seconds))
        (1..20).forEach { assertNull(ways.heard(10L + it, null, it.seconds)) }
        assertNull(ways.heard(31, 10, 21.seconds))
        assertNull(ways.heard(32, 11, 22.seconds))
    }
}
