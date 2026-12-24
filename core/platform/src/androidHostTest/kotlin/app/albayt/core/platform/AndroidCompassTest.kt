package app.albayt.core.platform

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The heading read from Android's rotation sensor. A reading is the turn that takes the phone from lying flat with
 * its top to the north (x east, y north, z up) to how it is held, as a unit quaternion (x, y, z, w).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidCompassTest {

    /** A turn of [degrees] about the axis ([x], [y], [z]), counter-clockwise seen from the axis's tip. */
    private fun turn(degrees: Double, x: Double, y: Double, z: Double): FloatArray {
        val half = Math.toRadians(degrees) / 2
        val reach = sin(half)
        return floatArrayOf((x * reach).toFloat(), (y * reach).toFloat(), (z * reach).toFloat(), cos(half).toFloat())
    }

    private fun assertHeading(expected: Float, vector: FloatArray, declination: Float = 0f) {
        val heading = AndroidCompass.heading(vector, declination)
        val apart = abs(heading - expected).let { if (it > 180f) 360f - it else it }
        assertTrue(apart < 0.5f, "expected $expected, was $heading")
    }

    @Test
    fun lying_flat_the_heading_is_where_the_top_points() {
        assertHeading(0f, turn(0.0, 0.0, 0.0, 1.0))
        // Turned clockwise, seen from above: about the axis that points up, the other way.
        assertHeading(90f, turn(-90.0, 0.0, 0.0, 1.0))
        assertHeading(180f, turn(180.0, 0.0, 0.0, 1.0))
        assertHeading(270f, turn(90.0, 0.0, 0.0, 1.0))
        assertHeading(87f, turn(-87.0, 0.0, 0.0, 1.0))
    }

    @Test
    fun true_north_is_magnetic_north_and_the_declination() {
        assertHeading(5.5f, turn(0.0, 0.0, 0.0, 1.0), declination = 5.5f)
        assertHeading(1.5f, turn(4.0, 0.0, 0.0, 1.0), declination = 5.5f)
        assertHeading(0f, turn(-355.0, 0.0, 0.0, 1.0), declination = 5f)
    }

    @Test
    fun tilted_a_little_towards_the_eyes_it_still_reads_the_top() {
        // Top to the east, then its top edge raised by 30 degrees about its own x axis (now pointing south).
        val east = turn(-90.0, 0.0, 0.0, 1.0)
        assertHeading(90f, multiply(east, turn(30.0, 1.0, 0.0, 0.0)))
    }

    @Test
    fun held_up_it_reads_where_its_back_faces() {
        // Standing on its bottom edge with the screen to the south: its back faces north.
        assertHeading(0f, turn(90.0, 1.0, 0.0, 0.0))
        // The same, after turning the body to the east.
        assertHeading(90f, multiply(turn(-90.0, 0.0, 0.0, 1.0), turn(90.0, 1.0, 0.0, 0.0)))
        // Held up and leaning back a little, as when looking for the moon.
        assertHeading(90f, multiply(turn(-90.0, 0.0, 0.0, 1.0), turn(70.0, 1.0, 0.0, 0.0)))
    }

    @Test
    fun the_declination_comes_from_androids_model_of_the_field() {
        // Amman, December 2026: a few degrees east. The model is Android's own; this holds only that it is asked.
        val amman = AndroidCompass.declinationAt(GeoPoint(31.955, 35.945), 1_798_000_000_000L)
        assertTrue(amman in 3f..8f, "Amman's declination, was $amman")
        // The east of Canada: far to the west.
        val halifax = AndroidCompass.declinationAt(GeoPoint(44.65, -63.57), 1_798_000_000_000L)
        assertTrue(halifax in -22f..-12f, "Halifax's declination, was $halifax")
    }

    @Test
    fun a_phone_without_the_sensors_has_no_compass() {
        // Robolectric's phone has no sensors until they are added.
        val compass = AndroidCompass(RuntimeEnvironment.getApplication())
        assertFalse(compass.available)
        assertEquals(false, compass.available)
    }

    /** The turn [second] made in the frame the turn [first] leaves: quaternion product first × second. */
    private fun multiply(first: FloatArray, second: FloatArray): FloatArray {
        val (ax, ay, az) = first
        val aw = first[W]
        val (bx, by, bz) = second
        val bw = second[W]
        return floatArrayOf(
            aw * bx + ax * bw + ay * bz - az * by,
            aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw,
            aw * bw - ax * bx - ay * by - az * bz,
        )
    }

    private companion object {
        /** Where a quaternion keeps its fourth part. */
        const val W = 3
    }
}
