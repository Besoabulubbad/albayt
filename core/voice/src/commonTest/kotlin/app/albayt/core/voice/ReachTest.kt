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
