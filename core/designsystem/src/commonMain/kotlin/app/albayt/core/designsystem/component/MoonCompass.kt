package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The four names on a [CompassRing]. */
data class CompassWords(val north: String, val east: String, val south: String, val west: String)

/**
 * A compass that turns with the phone (the board's ring on H7), 232 across. The top of the ring is where the top of
 * the phone points ([heading], in degrees from north): the ticks and the four names turn against it, so «شمال»
 * stays over the real north. A `moonSun` arrow from the middle points at [target] (the moon's direction, in degrees
 * from north), and the moon stands on the ring there. When the arrow points up, the moon is straight ahead.
 *
 * The sky is not mirrored in right-to-left layouts. It says nothing to a screen reader: the words under it do.
 */
@Composable
fun CompassRing(heading: Float, target: Float, words: CompassWords, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    Canvas(modifier.widthIn(max = BoardMeasure.compass).aspectRatio(1f).clearAndSetSemantics {}) {
        val unit = size.width / COMPASS
        val centre = Offset(size.width / 2, size.height / 2)
        val hairline = Border.hairline.toPx()

        // A point [away] from the middle, [degrees] from north, as the phone is turned.
        fun at(degrees: Float, away: Float): Offset {
            val turn = (degrees - heading) * RADIANS
            return Offset(centre.x + away * unit * sin(turn), centre.y - away * unit * cos(turn))
        }
        drawCircle(colors.line, RING * unit, centre, style = Stroke(hairline))
        for (step in 0 until TICKS) {
            val degrees = step * TICK_EVERY
            val inner = if (step % LONG_EVERY == 0) RING - LONG_TICK else RING - SHORT_TICK
            drawLine(colors.line, at(degrees, RING), at(degrees, inner), hairline)
        }
        listOf(words.north, words.east, words.south, words.west).forEachIndexed { quarter, name ->
            val laid = measurer.measure(name, quiet)
            val middle = at(quarter * QUARTER, NAMES)
            drawText(laid, topLeft = Offset(middle.x - laid.size.width / 2f, middle.y - laid.size.height / 2f))
        }
        drawLine(FixedColors.moonSun, centre, at(target, ARROW), ARROW_WIDTH * unit, StrokeCap.Round)
        val head = Path().apply {
            val tip = at(target, ARROW_TIP)
            val left = at(target - HEAD_OPEN, ARROW)
            val right = at(target + HEAD_OPEN, ARROW)
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(head, FixedColors.moonSun)
        drawCircle(colors.bg, (RING_MOON + 2) * unit, at(target, RING))
        drawCircle(FixedColors.moonLit, RING_MOON * unit, at(target, RING))
        drawCircle(colors.text, HUB * unit, centre)
    }
}

/** The names of the two ends of a [HeightDial]: the horizon («٠°») and the point overhead («٩٠°»). */
data class DialWords(val low: String, val high: String)

/**
 * How high to look (the board's dial on H7), 130 across: a quarter circle from the horizon to the point overhead,
 * with a `moonSun` line from its corner to the moon at [altitude] degrees. Not mirrored in right-to-left layouts;
 * it says nothing to a screen reader.
 */
@Composable
fun HeightDial(altitude: Float, words: DialWords, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    val dial = modifier.widthIn(max = BoardMeasure.heightDial).aspectRatio(DIAL_WIDTH / DIAL_HEIGHT)
    Canvas(dial.clearAndSetSemantics {}) {
        val unit = size.width / DIAL_WIDTH
        val corner = Offset(DIAL_LEFT * unit, DIAL_BASE * unit)
        val radius = DIAL_RADIUS * unit
        val arc = Path().apply { arcTo(Rect(corner, radius), 0f, -QUARTER, forceMoveTo = true) }
        drawPath(arc, colors.line, style = Stroke(Border.hairline.toPx()))
        drawLine(colors.line, corner, corner + Offset(DIAL_FLOOR * unit, 0f), Border.strong.toPx())
        val turn = altitude.coerceIn(0f, QUARTER) * RADIANS
        val moon = Offset(corner.x + radius * cos(turn), corner.y - radius * sin(turn))
        drawLine(FixedColors.moonSun, corner, moon, ARROW_WIDTH * unit, StrokeCap.Round)
        drawCircle(FixedColors.moonLit, DIAL_MOON * unit, moon)
        val zero = measurer.measure(words.low, quiet)
        drawText(zero, topLeft = Offset(size.width - zero.size.width, corner.y - zero.size.height - unit))
        drawText(measurer.measure(words.high, quiet), topLeft = Offset(corner.x + 2 * unit, 0f))
    }
}

private const val RADIANS = (PI / 180).toFloat()
private const val QUARTER = 90f

// The compass, in the board's units.
private const val COMPASS = 232f
private const val RING = 96f
private const val TICKS = 36
private const val TICK_EVERY = 10f
private const val LONG_EVERY = 3
private const val LONG_TICK = 9f
private const val SHORT_TICK = 5f
private const val NAMES = 66f
private const val ARROW = 34.5f
private const val ARROW_TIP = 43f
private const val ARROW_WIDTH = 2.5f
private const val HEAD_OPEN = 8f
private const val RING_MOON = 12f
private const val HUB = 4f

// The height dial, in the board's units.
private const val DIAL_WIDTH = 130f
private const val DIAL_HEIGHT = 104f
private const val DIAL_LEFT = 14f
private const val DIAL_BASE = 96f
private const val DIAL_RADIUS = 86f
private const val DIAL_FLOOR = 94f
private const val DIAL_MOON = 6f
