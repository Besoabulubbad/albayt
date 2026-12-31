package app.albayt.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.tokens.Border
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The wavy line under a word at which a moderator nudges the reciter (the board's `.nz`; M2, M2b, S3c): `strong` thick,
 * [width] long from [from], which is its left end and the middle of its height. Its waves are whole, however long the
 * word is.
 *
 * **It never touches a letter or a mark.** Wherever it would come nearer than its own thickness to the ink of [beside]
 * it is broken, as a browser breaks the board's underline around the letters that cross it: he is sent to this word to
 * read it again, and a vowel mark that a line runs through could be read for another.
 */
internal fun DrawScope.wavyLine(from: Offset, width: Float, color: Color, beside: List<Ink>) {
    val waves = max(1, (width / WAVE.toPx()).roundToInt())
    val half = width / waves / 2
    // A curve reaches half as high as the point that draws it.
    val high = HIGH.toPx() * 2
    val line = Path().apply {
        moveTo(from.x, from.y)
        repeat(waves) {
            relativeQuadraticTo(half / 2, -high, half, 0f)
            relativeQuadraticTo(half / 2, high, half, 0f)
        }
    }
    val thick = Border.strong.toPx()
    val reach = wavyRoom()
    val room = Rect(from.x - thick, from.y - reach, from.x + width + thick, from.y + reach)
    // Taken out around the letters' edge on both of its sides, and inside them.
    val around = Stroke(thick * 2, join = StrokeJoin.Round)
    drawIntoCanvas { canvas ->
        canvas.saveLayer(room, Paint())
        drawPath(line, color, style = Stroke(thick, cap = StrokeCap.Round))
        beside.forEach { letters ->
            for (style in listOf(Fill, around)) {
                drawText(letters.layout, Color.Black, letters.topLeft, drawStyle = style, blendMode = BlendMode.DstOut)
            }
        }
        canvas.restore()
    }
}

/** How much room the line takes on each side of its middle, with what it keeps clear. */
internal fun DrawScope.wavyRoom(): Float = HIGH.toPx() + Border.strong.toPx() / 2 + Border.strong.toPx()

/** The length of one wave and its height from the middle, as a browser draws the board's line at its thickness. */
private val WAVE = 6.dp
private val HIGH = 1.5.dp
