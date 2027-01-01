package app.albayt.core.designsystem.wallpaper

import androidx.compose.ui.graphics.Color
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.FixedColors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Draws [wallpaper] at [width] by [height] pixels, a row at a time, by the numbers of the design's own drawings
 * (`brand/wallpapers`), which are made on [WIDE] by [TALL].
 *
 * - **It is fitted by its height,** its foot on the screen's foot and its middle on the middle. So the upper part that
 *   is the ground alone (`share.wallPlain`) is the same part of every screen. A wider screen sees more at the sides:
 *   the arcade goes on, the stars begin again, and the rest stands in the middle.
 * - **Where a light thins out it is dithered,** so that a dark ground shows no rings. A pixel nothing is drawn on is
 *   the ground's colour exactly.
 *
 * [skies] is how large the three skies are drawn beside the design's drawing of them.
 */
class WallpaperPainter internal constructor(
    private val wallpaper: Wallpaper,
    val width: Int,
    val height: Int,
    skies: Float,
) {
    constructor(wallpaper: Wallpaper, width: Int, height: Int) : this(wallpaper, width, height, SKIES)

    private val scale = height / TALL
    private val ground = Ink(wallpaper.ground.colour)
    private val layers = layersOf(wallpaper, scale, skies)

    /** Row [y] from the top into the first [width] places of [into], as ARGB. */
    fun row(y: Int, into: IntArray) {
        val down = (y + HALF) / scale
        val here = layers.mapNotNull { layer ->
            if (down in layer.from..layer.to) layer.at(down)?.let { InRow(layer.ink, it) } else null
        }
        for (x in 0 until width) {
            into[x] = if (here.isEmpty()) ground.argb else pixel(x, y, here)
        }
    }

    private fun pixel(x: Int, y: Int, here: List<InRow>): Int {
        val across = (x + HALF - width / 2f) / scale + MIDDLE
        var red = ground.red
        var green = ground.green
        var blue = ground.blue
        var touched = false
        here.forEach { layer ->
            val share = layer.share(across)
            if (share > 0f) {
                touched = true
                red += (layer.ink.red - red) * share
                green += (layer.ink.green - green) * share
                blue += (layer.ink.blue - blue) * share
            }
        }
        if (!touched) return ground.argb
        val grain = grain(x, y)
        return opaque((red + grain).toInt(), (green + grain).toInt(), (blue + grain).toInt())
    }

    internal companion object {
        const val WIDE = 1080f
        const val TALL = 2400f
        const val MIDDLE = WIDE / 2

        /**
         * The design's rule is that the upper 0.62 of a wallpaper is its ground alone, and its drawings of the three
         * skies have their light begin at 0.37. At this size, from the foot up, they keep the rule.
         */
        const val SKIES = 0.6f
    }
}

/** A colour as the numbers that are mixed. */
private class Ink(colour: Color) {
    val red = colour.red * FULL
    val green = colour.green * FULL
    val blue = colour.blue * FULL
    val argb = opaque((red + HALF).toInt(), (green + HALF).toInt(), (blue + HALF).toInt())
}

/** One thing drawn in [ink] between the heights [from] and [to]: how much of it shows along a row ([at]), or none. */
private class Layer(val ink: Ink, val from: Float, val to: Float, val at: (Float) -> ((Float) -> Float)?)

/** The same, by the point: across, then down. */
private fun shape(ink: Ink, from: Float, to: Float, share: (Float, Float) -> Float) =
    Layer(ink, from, to) { y -> { x -> share(x, y) } }

/** What a [Layer] shows along one row. */
private class InRow(val ink: Ink, val share: (Float) -> Float)

/** Three parts of a colour, each from 0 to 255, as one that is not clear at all. */
@Suppress("MagicNumber") // the places of a colour's four bytes
private fun opaque(red: Int, green: Int, blue: Int) = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue

/**
 * Less than one, different from each pixel to the next and even over any small patch: what a shade between two colours
 * is rounded by. It never moves a whole number.
 */
private fun grain(x: Int, y: Int): Float {
    val turned = GRAIN * ((GRAIN_X * x + GRAIN_Y * y) % 1f)
    return GRAIN_LEAST + (turned % 1f) * (1f - 2 * GRAIN_LEAST)
}

private fun layersOf(wallpaper: Wallpaper, scale: Float, skies: Float): List<Layer> {
    val ground = wallpaper.ground
    return when (wallpaper.design) {
        WallpaperDesign.Plain -> emptyList()
        WallpaperDesign.Horizon -> listOf(horizon(ground.light, HORIZON.getValue(ground)))
        WallpaperDesign.Door -> door(ground, scale)
        WallpaperDesign.Arcade -> arcade(ground, scale)
        WallpaperDesign.Stars -> listOf(stars(false, scale), stars(true, scale), horizon(ground.light, STARS_HORIZON))
        WallpaperDesign.Dawn -> sky(ground, Sky(DAWN_SUN, DAWN_LIGHT, DarkPalette.line), scale, skies)
        WallpaperDesign.Morning -> sky(ground, Sky(MORNING_SUN, MORNING_LIGHT, ground.line), scale, skies)
        WallpaperDesign.Evening -> sky(ground, Sky(HORIZON_LINE, EVENING_LIGHT, ground.line), scale, skies)
    }
}

/** The glow that stands on the screen's foot: [most] of it at its middle. */
private fun horizon(light: Color, most: Float) = shape(Ink(light), GLOW_TOP, TALL) { x, y ->
    most * (1 - hypot((x - MIDDLE) / GLOW_WIDE, (y - GLOW_MIDDLE) / GLOW_HIGH)).coerceAtLeast(0f)
}

private fun door(ground: WallpaperGround, scale: Float): List<Layer> {
    val lit = Ink(ground.light)
    val line = Ink(ground.line)
    val before = DOOR_BEFORE.getValue(ground)
    val inside = DOOR_INSIDE.getValue(ground)
    return listOf(
        shape(lit, DOOR_LIGHT_TOP, TALL) { x, y ->
            before * (1 - hypot((x - MIDDLE) / DOOR_LIGHT, (y - DOOR_FOOT) / (DOOR_LIGHT * DOOR_LIGHT_FLAT)))
                .coerceAtLeast(0f)
        },
        shape(lit, DOOR_SPRING - DOOR_IN, DOOR_FOOT) { x, y ->
            val share = (1 - (DOOR_FOOT - y) / (DOOR_FOOT - DOOR_IN_TOP)).coerceIn(0f, 1f)
            inside * share * covered(insideArch(x - MIDDLE, y, DOOR_IN, DOOR_SPRING, DOOR_FOOT), scale)
        },
        shape(line, DOOR_SPRING - DOOR_OUT - DOOR_LINE, DOOR_FOOT + DOOR_LINE) { x, y ->
            covered(onArch(x - MIDDLE, y, DOOR_OUT, DOOR_SPRING, DOOR_FOOT) - DOOR_LINE / 2, scale)
        },
        shape(line, DOOR_FOOT - DOOR_LINE, DOOR_FOOT + DOOR_LINE) { x, y ->
            val past = (abs(x - MIDDLE) - DOOR_STEP).coerceAtLeast(0f)
            covered(hypot(past, y - DOOR_FOOT) - DOOR_LINE / 2, scale)
        },
    )
}

private fun arcade(ground: WallpaperGround, scale: Float): List<Layer> {
    val line = Ink(ground.line)
    val lit = ARCADE_LIT.getValue(ground)
    return listOf(
        shape(Ink(ground.light), ARCH_SPRING - ARCH, ARCADE_FOOT) { x, y ->
            val share = (1 - (ARCADE_FOOT - y) / ARCADE_LIGHT_HIGH).coerceIn(0f, 1f)
            lit * share * covered(insideArch(x - MIDDLE, y, ARCH, ARCH_SPRING, ARCADE_FOOT), scale)
        },
        shape(line, ARCH_SPRING - ARCH - ARCADE_LINE, ARCADE_FOOT + ARCADE_LINE) { x, y ->
            // Every arch is the one in the middle, a step or more to the side.
            val fromNearest = (x - MIDDLE + ARCH_STEP / 2).mod(ARCH_STEP) - ARCH_STEP / 2
            val arch = onArch(fromNearest, y, ARCH, ARCH_SPRING, ARCADE_FOOT)
            covered(minOf(arch, abs(y - ARCADE_FOOT)) - ARCADE_LINE / 2, scale)
        },
    )
}

private fun stars(yellow: Boolean, scale: Float): Layer {
    val drawn = WallStars.filter { it.yellow == yellow }
    val ink = Ink(if (yellow) DarkPalette.accent else FixedColors.white)
    return Layer(ink, 0f, TALL) { y ->
        val near = drawn.filter { abs(it.y - y) < STAR_ROOM }
        val along = { x: Float ->
            val across = x.mod(WIDE)
            near.maxOf { it.share * covered(hypot(it.x - across, it.y - y) - it.radius, scale) }
        }
        along.takeIf { near.isNotEmpty() }
    }
}

/** A sky: where the sun's middle is, how much of its light shows at the most, and the colour of the horizon. */
private class Sky(val sun: Float, val light: Float, val horizon: Color)

/** The sun over its horizon; under it, before dawn, the part that has not risen is a ring of dots. */
private fun sky(ground: WallpaperGround, sky: Sky, scale: Float, size: Float): List<Layer> {
    fun down(y: Float) = TALL - (TALL - y) * size
    val (sun, horizon) = down(sky.sun) to down(HORIZON_LINE)
    val (radius, reach) = SUN * size to SUN_LIGHT * size
    val lit = Ink(ground.light)
    val notRisen = sky.sun > HORIZON_LINE
    val edge = HORIZON_WIDTH * size
    fun fromSun(x: Float, y: Float) = hypot(x - MIDDLE, y - sun)
    fun above(y: Float) = covered(y - horizon, scale)
    return listOfNotNull(
        shape(lit, sun - reach, horizon + edge) { x, y ->
            sky.light * (1 - fromSun(x, y) / reach).coerceAtLeast(0f) * above(y)
        },
        shape(lit, sun - radius - edge * 2, horizon + edge) { x, y ->
            val from = fromSun(x, y) - radius
            covered(if (notRisen) abs(from) - RING * size / 2 else from, scale) * above(y)
        },
        shape(Ink(ground.line), horizon, sun + radius + edge * 2) { x, y ->
            covered(toNearestDot(x - MIDDLE, y - sun, radius, DOTS_APART * size) - RING * size / 2, scale)
        }.takeIf { notRisen },
        shape(Ink(sky.horizon), horizon - edge, horizon + edge) { _, y ->
            covered(abs(y - horizon) - edge / 2, scale)
        },
    )
}

/** How far the point is from the nearest of the dots that stand [apart] on a ring of [radius]. */
private fun toNearestDot(x: Float, y: Float, radius: Float, apart: Float): Float {
    val along = atan2(y, x) * radius
    val beside = (along + apart / 2).mod(apart) - apart / 2
    return hypot(beside, hypot(x, y) - radius)
}

/** How far outside an arch the point is, or, under 0, how far inside. [x] is from its middle. */
private fun insideArch(x: Float, y: Float, radius: Float, spring: Float, foot: Float) =
    if (y <= spring) hypot(x, y - spring) - radius else maxOf(abs(x) - radius, y - foot)

/** How far the point is from the line of an arch, which begins and ends at [foot]. */
private fun onArch(x: Float, y: Float, radius: Float, spring: Float, foot: Float) = when {
    y <= spring -> abs(hypot(x, y - spring) - radius)
    y <= foot -> abs(abs(x) - radius)
    else -> hypot(abs(x) - radius, y - foot)
}

/** How much of a pixel a shape covers whose edge is [away] from the pixel's middle, in the drawing's measure. */
private fun covered(away: Float, scale: Float) = (HALF - away * scale).coerceIn(0f, 1f)

private const val TALL = WallpaperPainter.TALL
private const val WIDE = WallpaperPainter.WIDE
private const val MIDDLE = WallpaperPainter.MIDDLE
private const val HALF = 0.5f
private const val FULL = 255f

// An interleaved gradient noise (Jimenez, 2014).
private const val GRAIN = 52.9829189f
private const val GRAIN_X = 0.06711056f
private const val GRAIN_Y = 0.00583715f
private const val GRAIN_LEAST = 0.01f

// «أفق»
private const val GLOW_TOP = 1488f
private const val GLOW_MIDDLE = 2560.8f
private const val GLOW_WIDE = 1000f
private const val GLOW_HIGH = 680f
private val HORIZON = mapOf(
    WallpaperGround.Dark to 0.5f,
    WallpaperGround.Light to 0.34f,
    WallpaperGround.Paper to 0.3f,
    WallpaperGround.Lamp to 0.45f,
)
private const val STARS_HORIZON = 0.42f
private const val STAR_ROOM = 8f

// «الباب»
private const val DOOR_FOOT = 2260f
private const val DOOR_SPRING = 1868f
private const val DOOR_OUT = 232f
private const val DOOR_IN = 168f
private const val DOOR_IN_TOP = 1700f
private const val DOOR_LINE = 14f
private const val DOOR_STEP = 360f
private const val DOOR_LIGHT = 620f
private const val DOOR_LIGHT_FLAT = 0.55f
private const val DOOR_LIGHT_TOP = 1600f
private val DOOR_INSIDE = mapOf(
    WallpaperGround.Dark to 0.75f,
    WallpaperGround.Light to 0.59f,
    WallpaperGround.Paper to 0.55f,
    WallpaperGround.Lamp to 0.7f,
)
private val DOOR_BEFORE = mapOf(
    WallpaperGround.Dark to 0.275f,
    WallpaperGround.Light to 0.187f,
    WallpaperGround.Paper to 0.165f,
    WallpaperGround.Lamp to 0.2475f,
)

// «الرواق»
private const val ARCADE_FOOT = 2250f
private const val ARCH_SPRING = 2036f
private const val ARCH = 46f
private const val ARCH_STEP = 120f
private const val ARCADE_LINE = 8f
private const val ARCADE_LIGHT_HIGH = 300f
private val ARCADE_LIT = mapOf(
    WallpaperGround.Dark to 0.35f,
    WallpaperGround.Light to 0.238f,
    WallpaperGround.Paper to 0.21f,
    WallpaperGround.Lamp to 0.315f,
)

// The three skies
private const val HORIZON_LINE = 1900f
private const val HORIZON_WIDTH = 6f
private const val DAWN_SUN = 1970f
private const val MORNING_SUN = 1650f
private const val SUN = 130f
private const val SUN_LIGHT = 760f
private const val RING = 8f
private const val DOTS_APART = 24f
private const val DAWN_LIGHT = 0.375f
private const val MORNING_LIGHT = 0.17f
private const val EVENING_LIGHT = 0.225f
