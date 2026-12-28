package app.albayt.server.rules

import app.albayt.core.live.LiveNumbers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

/** The words of the place cross to the program that hears the reciter as the rules write them, and nothing else does. */
class WordsTest {

    @Test
    fun what_the_service_said_and_what_this_program_said_are_read_with_an_ayah_as_two_numbers() {
        assertEquals("{\"count\":8,\"ayah\":[67,5],\"reciting\":true}", readPlaceSet("8 67:5 reciting 214"))
        assertEquals("{\"count\":0,\"ayah\":null,\"reciting\":false}", readPlaceSet("0 - break 3"))
        assertEquals("{\"count\":8,\"ayah\":[67,6]}", readPlaceHeard("8 67:6 Following 41"))
        for (word in listOf(null, "", "8 67:5", "8 67 reciting 1", "-1 67:5 reciting 1", "8 67:5 Reciting 1")) {
            assertNull(readPlaceSet(word), word)
        }
        for (word in listOf(null, "", "8 67:6 following 41", "8 67:6 Following")) assertNull(readPlaceHeard(word), word)
    }

    @Test
    fun what_was_heard_is_written_as_it_is_read() {
        assertEquals("8 67:6 Following 1700000000000", writePlaceHeard(8, arrayOf(67, 6), "Following", 1.7e12))
        assertEquals("0 - Finding 1", writePlaceHeard(0, emptyArray(), "Finding", 1.0))
        assertFails { writePlaceHeard(0, emptyArray(), "Lost", 1.0) }
    }

    @Test
    fun a_portion_is_read_as_a_person_at_the_mac_would_type_it() {
        val typed = mapOf(
            "Surah 67" to "67",
            "Juz 29" to "juz 29",
            "Hizb 57" to "hizb 57",
            "Range 67:1 67:15" to "67:1-67:15",
            "Range 67:1" to null,
            "Surah 115" to null,
            "Page 5" to null,
        )
        for ((word, said) in typed) assertEquals(said, readPortion(word), word)
        assertNull(readPortion(null))
    }

    @Test
    fun it_is_said_again_well_before_a_phone_would_say_that_it_stopped() {
        val numbers = LiveNumbers()
        assertEquals(numbers.heardSaidEvery.inWholeMilliseconds.toDouble(), heardSaidEvery())
        assertEquals(true, numbers.heardSaidEvery * 2 < numbers.heardWithin)
    }
}
