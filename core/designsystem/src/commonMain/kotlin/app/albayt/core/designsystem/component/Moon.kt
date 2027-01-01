package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The moon at a phase, drawn for the app as it is seen in the sky (owner, 25 December 2026: "add the more details
 * on moon surface to make it look more realistic … when it's dark, details must make it clear not a block of
 * black"; shown a preview with choices, he took "natural with dark with its surface showing").
 *
 * - **Its two colours are the design's,** `moonLit` and `moonDark`, in both looks, each shaded by the moon's own
 *   surface: the seas darker, the highlands brighter. The surface is NASA's map of the near side (THIRD_PARTY.md),
 *   north up.
 * - **The unlit part keeps its surface.** It is `moonDark` lifted a little and shaded the same way, more faintly,
 *   in the light look as in the dark one. It is never one flat colour.
 * - **The edge between light and shadow is soft,** as on the real moon, where the sun is low over the ground. So
 *   a moon a night past full already differs from a full one, also in the head of the main page: with a hard edge
 *   the unlit part of a moon that is 97% lit is a sliver one dp wide there, which nobody sees.
 * - [lit] is the lit fraction (0 to 1). Waxing, the light is on the right as seen from the northern half of the
 *   world. For someone in the southern half ([southernSky]) the whole picture is turned by half a turn, surface
 *   and light together. The sky is not mirrored in right-to-left layouts.
 * - **It leans as the real one does** (owner, 1 January 2027: "real moon light from different angle … can we match
 *   real moon?") where [turn] says how: the light from its true side, and the surface turned with the sky. Without
 *   one the moon stands upright, as the nights of a month do side by side.
 * - **Its outline** is on a light ground only, `line` at about half its strength: there a moon's pale edge needs one.
 *   On a dark ground it has none, since no moon in the sky has a ring around it (owner, the same day).
 *
 * **How it is drawn.** The rule is [moonPixels], one colour for each pixel, the same on Android and the iPhone. A
 * picture is shaded once for each size, lit part (to a thousandth), direction and half of the world, off the main
 * thread, and kept ([MoonPictures]); drawing the moon is drawing that picture. In the first frame of a moon whose
 * picture is not kept yet, the same moon is drawn from a small picture made at once, and the true one follows.
 *
 * **Its light** (owner, 24 December 2026): the lit part shines. A soft light of its own colour lies around it,
 * outside the disc only, so the moon's own colours stay as they are. Every lit point of the disc gives its share of
 * it ([haloPixels]), so it is strongest beside the lit edge and thins out past its two ends without a step. It
 * reaches half the moon's radius, and is fainter the less of the moon is lit; a new moon has none. It is drawn
 * outside the component's own bounds and takes no room in a layout. **On a light ground there is none:** light
 * cannot shine on white.
 *
 * Among many small moons side by side (the nights of a month, H5) the lights would run into each other and into the
 * numbers under them, so there the moons are drawn without it ([light] false), as the board draws them.
 *
 * Decorative: the row around it says the phase.
 */
@Composable
fun MoonPhase(
    lit: Float,
    waxing: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    southernSky: Boolean = false,
    light: Boolean = true,
    turn: MoonTurn? = null,
) {
    val fraction = lit.coerceIn(0f, 1f)
    val dark = AppTheme.dark
    val side = with(LocalDensity.current) { size.roundToPx() }
    val key = MoonKey.of(side, fraction, waxing, southernSky && turn == null, turn.lean(waxing))
    val picture = moonPicture(key)
    val halo = if (light && dark && key.lit > 0) moonHalo(key) else null
    val turned = turn?.frame(waxing) ?: 0f
    val outline = if (dark) {
        Modifier
    } else {
        Modifier.border(Border.hairline, AppTheme.colors.line.copy(alpha = OUTLINE_ON_LIGHT), CircleShape)
    }
    Spacer(
        modifier.size(size).then(outline).drawWithCache {
            val tint = ColorFilter.tint(FixedColors.moonLit)
            onDrawBehind { moon(picture.value, halo, turned, tint) }
        },
    )
}

/**
 * Draws the moon's [picture] over the whole of what is drawn in, and its light ([halo], coloured by [tint]) around it,
 * the two [turned] together.
 */
internal fun DrawScope.moon(picture: ImageBitmap, halo: ImageBitmap?, turned: Float, tint: ColorFilter) {
    val place = IntSize(size.width.roundToInt(), size.height.roundToInt())
    val beyond = (size.minDimension / 2 * HALO_REACH).roundToInt()
    rotate(turned) {
        if (halo != null) {
            drawImage(
                halo,
                dstOffset = IntOffset(-beyond, -beyond),
                dstSize = IntSize(place.width + 2 * beyond, place.height + 2 * beyond),
                colorFilter = tint,
                filterQuality = FilterQuality.High,
            )
        }
        drawImage(picture, dstSize = place)
    }
}

/**
 * How a moon leans, in degrees clockwise from straight up: where its own [north] points, and where its [light] comes
 * from. Its picture is shaded with the light straight from the side ([MoonKey]), the surface leaning in it by the
 * difference of the two, and is then turned as a whole. So the sky's slow turning makes no new picture.
 */
data class MoonTurn(val north: Float, val light: Float) {
    /** How far the picture is turned, for its light to come from where it does. */
    internal fun frame(waxing: Boolean): Float = light - if (waxing) QUARTER_TURN else QUARTER_TURN + HALF_TURN
}

/** How far the surface leans in the picture, in whole degrees from 0 to 359; 0 for a moon that stands upright. */
internal fun MoonTurn?.lean(waxing: Boolean): Int =
    if (this == null) 0 else (north - frame(waxing)).roundToInt().mod(FULL_TURN)

/**
 * The lit part of a moon of [radius] around [centre] as a shape with a hard edge: the limb on the lit side, a half
 * circle, closed by the terminator, half an ellipse whose width is the limb's times |2 × lit − 1|. Past half lit
 * the terminator bulges into the dark side; before it, into the lit one. The small moons inside the drawings of the
 * moon pages (the crescent over the horizon, the earth and the moon seen from above) are drawn with it, in the
 * design's two colours: they are signs in a diagram, not the moon in the sky.
 */
internal fun litShape(centre: Offset, radius: Float, lit: Float, litOnRight: Boolean): Path = Path().apply {
    if (lit <= 0f) return@apply
    val towardsLit = if (litOnRight) HALF_TURN else -HALF_TURN
    arcTo(Rect(centre, radius), -QUARTER_TURN, towardsLit, forceMoveTo = true)
    val reach = radius * abs(2 * lit - 1)
    if (reach >= HAIR) {
        val terminator = Rect(centre.x - reach, centre.y - radius, centre.x + reach, centre.y + radius)
        arcTo(terminator, QUARTER_TURN, if (lit >= HALF) towardsLit else -towardsLit, forceMoveTo = false)
    }
    close()
}

/** How much of `line` the moon's outline is on a light ground. */
private const val OUTLINE_ON_LIGHT = 0.55f

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360
private const val HALF = 0.5f

/** Narrower than this, in pixels, the terminator is a straight line. */
private const val HAIR = 0.01f
