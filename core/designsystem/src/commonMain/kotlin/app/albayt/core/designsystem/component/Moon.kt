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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The moon at a phase, drawn for the app (design/v10/ICONS.md): its lit part over its dark part, the terminator an
 * ellipse, in a `line` outline. [lit] is the lit fraction (0 to 1). Waxing, the lit side is on the right as seen from
 * the northern hemisphere; [southernSky] turns it round. The sky is not mirrored in right-to-left layouts.
 *
 * **Its light** (owner, 24 December 2026): the lit part shines. A soft light of its own colour lies around it,
 * outside the disc only, so the moon's two colours stay exactly as the design gives them. The light follows the lit
 * part's shape, reaches half the moon's radius, and is fainter the less of the moon is lit; a new moon has none. It
 * is drawn outside the component's own bounds and takes no room in a layout.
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
) {
    val fraction = lit.coerceIn(0f, 1f)
    val litOnRight = waxing != southernSky
    Spacer(
        modifier.size(size).border(Border.hairline, AppTheme.colors.line, CircleShape).drawWithCache {
            val radius = this.size.minDimension / 2
            val centre = Offset(this.size.width / 2, this.size.height / 2)
            val disc = Path().apply { addOval(Rect(centre, radius)) }
            val shape = litShape(centre, radius, fraction, litOnRight)
            val glow = Moonlight(centre, radius, fraction)
            onDrawBehind {
                if (light && fraction > 0f) {
                    drawIntoCanvas { canvas ->
                        // The light is gathered on its own layer, then laid down once in the lit colour.
                        canvas.saveLayer(glow.bounds, glow.paint)
                        clipPath(disc, ClipOp.Difference) {
                            glow.strokes.forEach { stroke ->
                                drawPath(shape, FixedColors.white, LAYER, stroke, blendMode = BlendMode.Plus)
                            }
                        }
                        canvas.restore()
                    }
                }
                drawCircle(FixedColors.moonDark, radius, centre)
                drawPath(shape, FixedColors.moonLit)
            }
        },
    )
}

/**
 * The lit part of a moon of [radius] around [centre]: the limb on the lit side, a half circle, closed by the
 * terminator, half an ellipse whose width is the limb's times |2 × lit − 1|. Past half lit the terminator bulges
 * into the dark side; before it, into the lit one.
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

/**
 * The light around a moon of [radius] that is [lit]: the lit part's outline drawn [LAYERS] times, each wider and all
 * equally faint, and added up, so that together they are strongest at the moon's edge and gone at [REACH] of its
 * radius. The widths grow with the square of their order, which makes the light fall quickly at first and then
 * linger, as a glow does.
 *
 * The layers are added up in plain white on a layer of their own, and that layer is laid down once through [paint],
 * which gives it the lit colour and the strength the phase has. Laying each faint layer down in the colour itself
 * rounds each of its three parts apart, and the light comes out tinted.
 */
private class Moonlight(centre: Offset, radius: Float, lit: Float) {
    val strokes: List<Stroke> = (1..LAYERS).map { order ->
        val reach = radius * REACH * (order.toFloat() / LAYERS).pow(FALL)
        Stroke(width = 2 * reach, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }

    /** The room the light takes: the moon and its reach around it. */
    val bounds: Rect = Rect(centre, radius * (1 + REACH) + 1f)

    val paint: Paint = Paint().apply {
        alpha = STRENGTH * sqrt(lit)
        colorFilter = ColorFilter.tint(FixedColors.moonLit)
    }
}

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val HALF = 0.5f

/** Narrower than this, in pixels, the terminator is a straight line. */
private const val HAIR = 0.01f

/** How far the light reaches, as a share of the moon's radius. */
private const val REACH = 0.5f

/** How strong the light is at the edge of a full moon, as a share of the lit colour. */
private const val STRENGTH = 0.45f

/** How the light falls with distance: 2 is quick at first, then lingering. */
private const val FALL = 2f

/** How many layers the light is drawn in: enough that no step between two is seen. */
private const val LAYERS = 32

/** What one layer adds: all of them together are the whole. */
private const val LAYER = 1f / LAYERS
