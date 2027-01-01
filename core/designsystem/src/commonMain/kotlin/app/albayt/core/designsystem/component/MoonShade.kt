package app.albayt.core.designsystem.component

import app.albayt.core.designsystem.tokens.FixedColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where the sun's light comes from for a moon of which [lit] is lit (0 to 1), seen from the northern half of the
 * world: [towardsEye] runs from −1 at the dark moon to +1 at the full one, and [towardsRight] is what is left of the
 * direction, to the right while the moon is [waxing] and to the left while it wanes. It is the direction
 * (sin a, 0, −cos a) of the phase angle a, where lit = (1 − cos a) / 2, worked out without the angle: only a square
 * root is taken, which every machine rounds alike, so Android and the iPhone shade the same picture.
 */
internal class MoonSun(lit: Float, waxing: Boolean) {
    val towardsEye: Float = 2f * lit.coerceIn(0f, 1f) - 1f
    val towardsRight: Float = sqrt(max(0f, 1f - towardsEye * towardsEye)).let { if (waxing) it else -it }

    /**
     * How much of the sun's light reaches the point of the disc that is [x] to the right of its middle and [z]
     * towards the eye (each a share of the radius): 0 in shadow, 1 in full light, and between the two a soft band,
     * as on the real moon, where the sun is low over the ground.
     */
    fun share(x: Float, z: Float): Float {
        val light = x * towardsRight + z * towardsEye
        val through = ((light - SHADOW_ENDS) / (LIGHT_BEGINS - SHADOW_ENDS)).coerceIn(0f, 1f)
        return through * through * (SMOOTH_3 - SMOOTH_2 * through)
    }
}

/**
 * The moon's colour at a point whose ground reflects [albedo] of the light (1 on the bright highlands, towards 0 in
 * the seas) and which [share] of the sun's light reaches: `moonLit` darkened by the seas, mixed by [share] with
 * `moonDark` lifted and darkened by the seas a little, so the unlit part is never a flat block. [rim] is how much of
 * the pixel lies inside the disc. The colour is 0xAARRGGBB, its alpha not multiplied in.
 */
internal fun moonColour(albedo: Float, share: Float, rim: Float = 1f): Int {
    val sea = 1f - albedo
    val inLight = 1f - SEA_IN_LIGHT * sea
    val inShadow = SHADOW_LIFT - SEA_IN_SHADOW * sea
    val red = mixed(LIT_RED * inLight, DARK_RED * inShadow, share)
    val green = mixed(LIT_GREEN * inLight, DARK_GREEN * inShadow, share)
    val blue = mixed(LIT_BLUE * inLight, DARK_BLUE * inShadow, share)
    return (whole(rim * FULL) shl ALPHA_SHIFT) or (red shl RED_SHIFT) or (green shl GREEN_SHIFT) or blue
}

private fun mixed(lit: Float, unlit: Float, share: Float): Int = whole(unlit + (lit - unlit) * share)

private fun whole(value: Float): Int = (value + HALF_UP).toInt().coerceIn(0, FULL)

/**
 * The moon as [side] by [side] pixels, north up, row by row from the top: the disc touches the picture's edges, and
 * what is outside it is clear. [sun] says where the light comes from. [albedo] is the surface at this same size
 * ([MoonSurface.at]), one byte a pixel; without it the whole ground is the surface's mean, so the moon has its phase
 * and its tones before its surface has been read. The last pixel towards the disc's edge fades out, so the edge is
 * soft. For someone in the southern half of the world ([southernSky]) the whole picture is turned by half a turn,
 * surface and light together. [lean] turns the surface alone, in degrees clockwise: the sun is seldom exactly beside
 * the moon's own north.
 */
internal fun moonPixels(
    side: Int,
    sun: MoonSun,
    albedo: ByteArray?,
    southernSky: Boolean = false,
    lean: Int = 0,
): IntArray {
    val pixels = IntArray(side * side)
    val radius = side / 2f
    val surface = albedo?.let { if (lean == 0) it else turned(it, side, lean) }
    for (at in pixels.indices) {
        val x = (at % side + HALF_UP - radius) / radius
        val y = (at / side + HALF_UP - radius) / radius
        val fromMiddle = x * x + y * y
        if (fromMiddle < 1f) {
            val ground = if (surface == null) MEAN_ALBEDO else (surface[at].toInt() and FULL) / FULL.toFloat()
            val rim = min(1f, (1f - sqrt(fromMiddle)) * radius)
            pixels[at] = moonColour(ground, sun.share(x, sqrt(1f - fromMiddle)), rim)
        }
    }
    if (southernSky) pixels.reverse()
    return pixels
}

/**
 * The moon's near side as it reflects light, from NASA's map (THIRD_PARTY.md): [side] by [side] bytes, north up,
 * 255 the brightest ground. The file's picture is a disc on black; here its last pixels and its corners are filled
 * from the ground just inside the edge, so that a picture of any size reads ground and never the black around it.
 */
internal class MoonSurface(private val side: Int, grey: ByteArray) {
    private val whole: ByteArray = filledToTheCorners(grey, side)
    private val small: ByteArray = resized(whole, side, SMALL)

    /** The surface at [side] by [side]: averaged where it is made smaller, so no detail flickers; smoothed larger. */
    fun at(side: Int): ByteArray = resized(whole, this.side, side)

    /** The same from a small copy, quickly: for a stand-in, which is [SMALL] pixels a side at most. */
    fun roughly(side: Int): ByteArray = resized(small, SMALL, side)

    /** The mean of the disc, 0 to 1: what [MEAN_ALBEDO] must say. */
    fun mean(): Float {
        var sum = 0L
        var count = 0
        val radius = side / 2f
        for (row in 0 until side) {
            for (column in 0 until side) {
                val x = column + HALF_UP - radius
                val y = row + HALF_UP - radius
                if (x * x + y * y < radius * radius) {
                    sum += whole[row * side + column].toInt() and FULL
                    count++
                }
            }
        }
        return sum / (count * FULL.toFloat())
    }

    companion object {
        /** The side of the small copy, and so the largest picture [roughly] is good for. */
        const val SMALL = 64
    }
}

/** [grey] with every pixel at or beyond the disc's last whole pixels taking the ground inward along its radius. */
private fun filledToTheCorners(grey: ByteArray, side: Int): ByteArray {
    val filled = grey.copyOf()
    val middle = side / 2f
    val kept = middle - EDGE_PIXELS
    for (row in 0 until side) {
        for (column in 0 until side) {
            val x = column + HALF_UP - middle
            val y = row + HALF_UP - middle
            val from = sqrt(x * x + y * y)
            if (from > kept) {
                val inward = kept / from
                val sourceColumn = (middle + x * inward).toInt().coerceIn(0, side - 1)
                val sourceRow = (middle + y * inward).toInt().coerceIn(0, side - 1)
                filled[row * side + column] = grey[sourceRow * side + sourceColumn]
            }
        }
    }
    return filled
}

/** A square picture of [from] pixels a side as one of [to]. The picture given is returned when the two are equal. */
private fun resized(picture: ByteArray, from: Int, to: Int): ByteArray = when {
    to == from -> picture
    to < from -> averaged(picture, from, to)
    else -> smoothed(picture, from, to)
}

/** Smaller: each new pixel is the mean of the old ones it covers, first along the rows, then down the columns. */
private fun averaged(picture: ByteArray, from: Int, to: Int): ByteArray {
    val scale = from.toFloat() / to
    val across = FloatArray(from * to)
    for (row in 0 until from) {
        for (column in 0 until to) {
            across[row * to + column] = mean(column * scale, (column + 1) * scale, from - 1) {
                (picture[row * from + it].toInt() and FULL).toFloat()
            }
        }
    }
    val out = ByteArray(to * to)
    for (row in 0 until to) {
        for (column in 0 until to) {
            out[row * to + column] = whole(mean(row * scale, (row + 1) * scale, from - 1) { across[it * to + column] })
                .toByte()
        }
    }
    return out
}

/** The mean of the values from [start] to [end] along a line whose pixels are a unit wide, the [last] at most. */
private inline fun mean(start: Float, end: Float, last: Int, value: (Int) -> Float): Float {
    var sum = 0f
    var weights = 0f
    var at = start.toInt()
    while (at <= last && at < end) {
        val weight = min(end, at + 1f) - max(start, at.toFloat())
        sum += value(at) * weight
        weights += weight
        at++
    }
    return if (weights > 0f) sum / weights else value(min(at, last))
}

/** Larger: each new pixel is read between the four old ones around its middle. */
private fun smoothed(picture: ByteArray, from: Int, to: Int): ByteArray {
    val scale = from.toFloat() / to
    val out = ByteArray(to * to)
    for (row in 0 until to) {
        val y = ((row + HALF_UP) * scale - HALF_UP).coerceIn(0f, from - 1f)
        val above = y.toInt()
        val below = min(from - 1, above + 1)
        for (column in 0 until to) {
            val x = ((column + HALF_UP) * scale - HALF_UP).coerceIn(0f, from - 1f)
            val before = x.toInt()
            val after = min(from - 1, before + 1)
            val top = between(picture[above * from + before], picture[above * from + after], x - before)
            val bottom = between(picture[below * from + before], picture[below * from + after], x - before)
            out[row * to + column] = whole(top + (bottom - top) * (y - above)).toByte()
        }
    }
    return out
}

/** The same picture turned by [degrees] clockwise about its middle, each pixel read between the four it came from. */
private fun turned(picture: ByteArray, side: Int, degrees: Int): ByteArray {
    val angle = degrees * PI.toFloat() / HALF_TURN
    val (along, aside) = cos(angle) to sin(angle)
    val middle = (side - 1) / 2f
    val last = side - 1f
    val out = ByteArray(side * side)
    for (row in 0 until side) {
        for (column in 0 until side) {
            val x = column - middle
            val y = row - middle
            val fromX = (middle + x * along + y * aside).coerceIn(0f, last)
            val fromY = (middle - x * aside + y * along).coerceIn(0f, last)
            val (before, above) = fromX.toInt() to fromY.toInt()
            val after = min(side - 1, before + 1)
            val below = min(side - 1, above + 1)
            val top = between(picture[above * side + before], picture[above * side + after], fromX - before)
            val bottom = between(picture[below * side + before], picture[below * side + after], fromX - before)
            out[row * side + column] = whole(top + (bottom - top) * (fromY - above)).toByte()
        }
    }
    return out
}

private fun between(first: Byte, second: Byte, share: Float): Float {
    val from = (first.toInt() and FULL).toFloat()
    return from + ((second.toInt() and FULL) - from) * share
}

/** The light a point needs before any of it shows, and the light from which it is fully lit: the soft band. */
private const val SHADOW_ENDS = -0.02f
private const val LIGHT_BEGINS = 0.22f

/** The smooth step 3t² − 2t³. */
private const val SMOOTH_3 = 3f
private const val SMOOTH_2 = 2f

/**
 * How strongly the surface shows (owner, 25 December 2026: "natural"). In the light a sea is darker than the
 * highlands by this share; in shadow the whole ground is lifted over `moonDark` and a sea takes this much of it
 * back, so the unlit part keeps its surface, faintly.
 */
private const val SEA_IN_LIGHT = 0.372f
private const val SHADOW_LIFT = 1.55f
private const val SEA_IN_SHADOW = 0.45f

/** The mean of the surface's disc: the ground of a moon drawn before its surface is read. */
internal const val MEAN_ALBEDO = 0.48f

/** The file's last pixels towards its edge are mixed with the black around the disc; this many are not read. */
private const val EDGE_PIXELS = 2f

private const val HALF_TURN = 180f
private const val FULL = 255
private const val HALF_UP = 0.5f
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8

/** The design's two colours of the moon, each part from 0 to 255. */
private val LIT_RED = FixedColors.moonLit.red * FULL
private val LIT_GREEN = FixedColors.moonLit.green * FULL
private val LIT_BLUE = FixedColors.moonLit.blue * FULL
private val DARK_RED = FixedColors.moonDark.red * FULL
private val DARK_GREEN = FixedColors.moonDark.green * FULL
private val DARK_BLUE = FixedColors.moonDark.blue * FULL
