@file:Suppress("MagicNumber") // The measures of a drawing: each number is a place in it.

package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.Size as Sizes

/**
 * A person's own microphone in one quiet line, alive and pressable: its mark, and beside it how it is in [words], as
 * the foot of S3 has them (the owner, 27 December 2026: "I like how was the microphone only a text and you could make
 * it live and pressable to mute"; docs/design-requests.md, "Decided, not asked"). No circle and no ring.
 *
 * - **The mark fills with the voice that is sent** ([MicrophoneMark]). While it is [Open][MicrophoneLook.Open] its body
 *   is filled by [level], as it was measured. Silent, closed or not joined, it is empty.
 * - **A press anywhere on the line** closes it or opens it ([onClick]; null where neither can be done now), and is
 *   seen in the ink of a press. The line is a whole target, 48 high at least.
 * - **[room]** is every one of the words that may come: their room is kept, so that the mark stays where it is.
 * - **A screen reader** hears what a press does ([label]) and how the microphone is (the words); never the movement.
 */
@Composable
fun MicrophoneLine(
    look: MicrophoneLook,
    level: () -> Float,
    label: String,
    words: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: List<String> = emptyList(),
    still: Boolean = false,
) {
    val colors = AppTheme.colors
    val open = look == MicrophoneLook.Open
    val shape = RoundedCornerShape(Radius.pill)
    val press = if (onClick != null) {
        Modifier.tappable(shape, Role.Button, onClick)
    } else {
        Modifier.semantics {
            role = Role.Button
            disabled()
        }
    }
    Row(
        modifier
            .semantics {
                contentDescription = label
                stateDescription = words
            }
            .then(press)
            .heightIn(min = Sizes.tapTarget)
            .padding(horizontal = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MicrophoneMark(level.takeIf { open }, still = still)
        val style = AppTheme.text.meta.copy(color = colors.textMuted)
        Box(Modifier.clearAndSetSemantics { }) {
            room.forEach { BasicText(it, style = style, modifier = Modifier.drawWithContent { }) }
            BasicText(words, style = style)
        }
    }
}

/**
 * The mark of a microphone that fills with the voice going into it: the app's own icon, 24 tall and growing with the
 * text to 38, its body filled in `accent` from its base to its top. With no [loudness] it is a closed one, crossed and
 * in `textMuted`.
 *
 * It is for the person's **own** microphone, wherever they see it; another person's voice is their circle's ring
 * ([PersonCircle]) and the bars ([OnAirBars]). It takes the loudness as it was measured (0 to 1), eases it itself
 * ([easedVoice]), and reads it where it draws, so a voice composes and measures nothing. With reduced motion, or
 * [still], it does not move: whole while a voice goes out, and empty while none does.
 *
 * Decorative: the words beside it, or the button it stands in, say how the microphone is.
 */
@Composable
fun MicrophoneMark(loudness: (() -> Float)?, modifier: Modifier = Modifier, still: Boolean = false) {
    val colors = AppTheme.colors
    val ink = if (loudness != null) colors.text else colors.textMuted
    val tall = MARK * LocalDensity.current.fontScale.coerceAtMost(MARK_GROWS_TO)
    val shown = if (loudness != null) easedVoice(loudness) else null
    val holds = still || LocalReducedMotion.current
    Canvas(modifier.size(tall * (MARK_WIDE / GRID), tall).graphicsLayer()) {
        val level = shown?.invoke() ?: 0f
        val filled = if (holds && level > 0f) 1f else level
        microphone(ink, colors.accent, filled, crossed = loudness == null)
    }
}

/**
 * The microphone of the app's icons (`mic`, `mic-off`), drawn here as tall as the canvas so that its body can be
 * filled: on their grid of 24, a body of 6 by 13, the arc under it and its foot, in their stroke of 1.75.
 */
private fun DrawScope.microphone(ink: Color, fill: Color, filled: Float, crossed: Boolean) {
    val unit = size.height / GRID
    val corner = Offset((size.width - size.height) / 2, 0f)
    fun at(x: Float, y: Float) = corner + Offset(x * unit, y * unit)
    val body = RoundRect(Rect(at(9f, 2f), at(15f, 15f)), CornerRadius(3 * unit))
    val stroke = Stroke(width = LINE * unit, cap = StrokeCap.Round)
    if (filled > 0f) {
        clipPath(Path().apply { addRoundRect(body) }) {
            val top = body.bottom - (body.bottom - body.top) * filled
            drawRect(fill, topLeft = Offset(body.left, top), size = Size(body.width, body.bottom - top))
        }
    }
    drawPath(Path().apply { addRoundRect(body) }, ink, style = stroke)
    val arc = Path().apply {
        moveTo(at(19f, 10f).x, at(19f, 10f).y)
        lineTo(at(19f, 12f).x, at(19f, 12f).y)
        arcTo(Rect(at(5f, 5f), at(19f, 19f)), startAngleDegrees = 0f, sweepAngleDegrees = 180f, forceMoveTo = false)
        lineTo(at(5f, 10f).x, at(5f, 10f).y)
    }
    drawPath(arc, ink, style = stroke)
    drawLine(ink, at(12f, 19f), at(12f, 22f), strokeWidth = LINE * unit, cap = StrokeCap.Round)
    if (crossed) drawLine(ink, at(2f, 2f), at(22f, 22f), strokeWidth = LINE * unit, cap = StrokeCap.Round)
}

/** The mark is half as tall again as the icon this line had, so that its filling is read; and no wider. */
private val MARK: Dp = 24.dp

/** It grows with the text, up to here: at the largest text it is no taller than the line's target. */
private const val MARK_GROWS_TO = 1.6f

/** The part of the icon's grid that the mark takes from side to side: the rest of it is empty. */
private const val MARK_WIDE = 18f

/** The icons' own grid and stroke. */
private const val GRID = 24f
private const val LINE = 1.75f
