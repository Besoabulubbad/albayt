package app.albayt.core.analytics

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlaceOnTheIphoneTest {
    @Test
    fun the_place_is_the_line_that_threw_and_holds_no_address() {
        val place = assertNotNull(firstFrame(IllegalStateException("anything")))
        assertTrue("PlaceOnTheIphoneTest" in place, place)
        assertFalse("0x" in place, place)
    }
}
