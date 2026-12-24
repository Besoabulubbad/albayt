package app.albayt.core.designsystem

import app.albayt.core.testing.ScreenshotSuite
import org.junit.Test
import kotlin.test.assertEquals

/**
 * How strictly a picture is held to its kept one: in every pixel where the pictures are recorded, a Mac with Apple's
 * chip, and with half a percent of room on any other machine, which draws thin strokes a little differently.
 */
class PictureCheckTest {

    @Test
    fun where_the_pictures_are_recorded_not_one_pixel_may_differ() {
        assertEquals(0f, ScreenshotSuite.changeThreshold(os = "Mac OS X", chip = "aarch64"))
    }

    @Test
    fun any_other_machine_keeps_half_a_percent() {
        assertEquals(HALF_A_PERCENT, ScreenshotSuite.changeThreshold(os = "Linux", chip = "amd64"))
        assertEquals(HALF_A_PERCENT, ScreenshotSuite.changeThreshold(os = "Linux", chip = "aarch64"))
        assertEquals(HALF_A_PERCENT, ScreenshotSuite.changeThreshold(os = "Mac OS X", chip = "x86_64"))
        assertEquals(HALF_A_PERCENT, ScreenshotSuite.changeThreshold(os = "", chip = ""))
    }

    private companion object {
        const val HALF_A_PERCENT = 0.005f
    }
}
