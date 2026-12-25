package app.albayt.core.designsystem.component

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The moon's surface as the app reads it from its own file (`composeResources/files/moon_surface.webp`;
 * THIRD_PARTY.md), checked on each platform by its own test, since each has its own reader of pictures. The file
 * is NASA's near side at 640 by 640: the numbers here are those of the picture in the file, which no reader of
 * pictures may change.
 */
internal suspend fun theSurfaceIsTheFileGiven() {
    val surface = assertNotNull(MoonPictures.surface(), "the file is read")
    val whole = surface.at(GIVEN)
    assertEquals(GIVEN * GIVEN, whole.size, "640 by 640")

    /** The ground around a point of the disc, x to the right and y up, each a share of the radius. */
    fun ground(x: Float, y: Float): Float {
        val column = (GIVEN / 2 + x * GIVEN / 2).toInt()
        val row = (GIVEN / 2 - y * GIVEN / 2).toInt()
        var sum = 0
        for (down in -AROUND..AROUND) {
            for (along in -AROUND..AROUND) sum += whole[(row + down) * GIVEN + column + along].toInt() and FULL
        }
        return sum / (FULL.toFloat() * (2 * AROUND + 1) * (2 * AROUND + 1))
    }

    // Every pixel well inside the disc is read as the file holds it: their sum is the file's.
    var inside = 0L
    for (row in 0 until GIVEN) {
        for (column in 0 until GIVEN) {
            val x = column + 0.5f - GIVEN / 2
            val y = row + 0.5f - GIVEN / 2
            if (x * x + y * y < INSIDE * INSIDE) inside += whole[row * GIVEN + column].toInt() and FULL
        }
    }
    assertEquals(SUM_INSIDE, inside, "the pixels are the file's own, bit for bit")

    // North is up: the Sea of Showers, in the north, is dark, and the highlands across from it in the south bright.
    assertTrue(ground(-0.245f, 0.545f) < SEA, "Mare Imbrium is a sea: ${ground(-0.245f, 0.545f)}")
    assertTrue(ground(-0.245f, -0.545f) > HIGHLAND, "the south is highland: ${ground(-0.245f, -0.545f)}")
    // East is on the right, as the moon is seen from the north: the Sea of Crises is there, and the Sea of Moisture
    // in the south-west, with highland where it would be if the picture were mirrored.
    assertTrue(ground(0.82f, 0.29f) < SEA, "Mare Crisium is on the right: ${ground(0.82f, 0.29f)}")
    assertTrue(ground(-0.575f, -0.407f) < SEA, "Mare Humorum is on the left: ${ground(-0.575f, -0.407f)}")
    assertTrue(ground(0.575f, -0.407f) > HIGHLAND, "across from it is highland: ${ground(0.575f, -0.407f)}")
    // Tycho's bright ground, in the south.
    assertTrue(ground(-0.14f, -0.68f) > BRIGHT, "Tycho is bright: ${ground(-0.14f, -0.68f)}")

    assertEquals(MEAN_ALBEDO, surface.mean(), MEAN_WITHIN, "the even ground of a moon not read yet is its mean")
}

private const val GIVEN = 640
private const val FULL = 255
private const val AROUND = 7

/** Inside this radius, in pixels, nothing is filled from elsewhere. */
private const val INSIDE = 312f
private const val SUM_INSIDE = 36_438_867L

private const val SEA = 0.3f
private const val HIGHLAND = 0.5f
private const val BRIGHT = 0.8f
private const val MEAN_WITHIN = 0.01f
