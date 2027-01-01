package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.pow
import kotlin.math.sqrt

/** The light around the moon of [key], as a small white picture whose alpha is the light; drawn larger, and tinted. */
@Composable
internal fun moonHalo(key: MoonKey): ImageBitmap {
    val phase = key.copy(side = HALO_SIDE, lean = 0)
    return remember(phase) { haloPicture(phase) }
}

/** The light around the moon of [key], worked out here and now. */
internal fun haloPicture(key: MoonKey): ImageBitmap {
    val pixels = haloPixels(HALO_SIDE, key.sun)
    if (key.southernSky) pixels.reverse()
    return pictureOf(pixels, HALO_SIDE)
}

/**
 * The light around a moon whose light comes from [sun], [side] by [side] pixels that reach [HALO_REACH] of its radius
 * beyond it. Every lit point of the disc gives each point around it a little, less the farther it is, as light is
 * scattered in the air and in the eye. So the light lies beside the lit edge, thins out past its two ends, and has no
 * border anywhere: at its reach it is gone. Inside the disc it is not worked out, since the moon is drawn over it.
 */
internal fun haloPixels(side: Int, sun: MoonSun): IntArray {
    val sources = litPoints(sun)
    val whole = scattered(1f, 0f, litPoints(MoonSun(lit = 1f, waxing = true)))
    return IntArray(side * side) { at ->
        val x = ((at % side + HALF) / side * 2 - 1) * (1 + HALO_REACH)
        val y = ((at / side + HALF) / side * 2 - 1) * (1 + HALO_REACH)
        val from = sqrt(x * x + y * y)
        val out = (from - 1) / HALO_REACH
        if (out >= 1f || from < UNDER_THE_MOON) {
            0
        } else {
            val kept = 1f - out.coerceAtLeast(0f)
            val share = (scattered(x, y, sources) / whole).pow(EVEN) * kept.pow(FALL)
            val alpha = (MOON_GLOW * share * FULL + HALF).toInt().coerceIn(0, FULL)
            (alpha shl ALPHA_SHIFT) or WHITE
        }
    }
}

/** A grid over the disc: for each of its points how far right, how far down, and how much of the light reaches it. */
private fun litPoints(sun: MoonSun): List<FloatArray> = (0 until GRID * GRID).mapNotNull { at ->
    val x = (at % GRID + HALF) / GRID * 2 - 1
    val y = (at / GRID + HALF) / GRID * 2 - 1
    val within = 1 - x * x - y * y
    val share = if (within <= 0) 0f else sun.share(x, sqrt(within))
    if (share > 0f) floatArrayOf(x, y, share) else null
}

private fun scattered(x: Float, y: Float, sources: List<FloatArray>): Float {
    var sum = 0f
    sources.forEach { (fromX, fromY, share) ->
        val near = 1 + ((x - fromX) * (x - fromX) + (y - fromY) * (y - fromY)) / (SPREAD * SPREAD)
        sum += share / (near * near)
    }
    return sum
}

/** How far the light reaches beyond the moon, as a share of its radius. */
internal const val HALO_REACH = 0.5f

/** How strong the light is beside a full moon, as a share of the lit colour: the design's `share.moonGlow`. */
private const val MOON_GLOW = 0.45f

/** How far a point's light spreads before it is a quarter as strong, as a share of the moon's radius. */
private const val SPREAD = 0.4f

/** How the light ends towards its reach: between a straight fall and a quick one, so that it has no border. */
private const val FALL = 1.3f

/** A thin crescent's light is lifted a little by this power, as the eye makes more of a faint light. */
private const val EVEN = 0.7f

/** The light is worked out from just inside the moon's edge, so that none is missing beside it. */
private const val UNDER_THE_MOON = 0.85f

/** The picture's side: the light is smooth, so a small picture drawn larger is the same light. */
private const val HALO_SIDE = 64
private const val GRID = 18
private const val HALF = 0.5f
private const val FULL = 255
private const val ALPHA_SHIFT = 24
private const val WHITE = 0xFFFFFF
