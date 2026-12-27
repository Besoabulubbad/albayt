@file:Suppress("MagicNumber") // The measures of a drawing: each number is a place in it.

package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border

/**
 * A person's own microphone, which is its control and its proof in one (engineering, 27 December 2026, over L4c's
 * and S5's round button; docs/design-requests.md, "Decided, not asked"): a circle of 56 with the microphone in it.
 *
 * - **It fills with the voice that is sent.** While it is [Open][MicrophoneLook.Open] the microphone's body is filled
 *   in `accent` from its base to its top by [level], and the circle behind it in `accentTint`, so that it is seen from
 *   an arm's length. Silent, closed or not joined, it is empty.
 * - **[level] is read while drawing** and nowhere else, so a voice that moves composes and measures nothing. With
 *   reduced motion ([still]) it does not move: it is whole while a voice goes out, and empty while none does.
 * - **A press** closes it or opens it ([onClick]; null where neither can be done now). A screen reader hears what a
 *   press does ([label]) and how the microphone is ([state]); never the movement.
 */
@Composable
fun MicrophoneButton(
    look: MicrophoneLook,
    level: () -> Float,
    label: String,
    state: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    still: Boolean = false,
) {
    val colors = AppTheme.colors
    val open = look == MicrophoneLook.Open
    val press = if (onClick != null) {
        Modifier.tappable(CircleShape, Role.Button, onClick, ink = colors.text)
    } else {
        Modifier.semantics {
            role = Role.Button
            disabled()
        }
    }
    Box(
        modifier
            .size(MICROPHONE)
            .background(if (open) Color.Transparent else colors.surface2, CircleShape)
            .border(Border.strong, if (open) colors.text else colors.line, CircleShape)
            .semantics {
                contentDescription = label
                stateDescription = state
            }
            .then(press),
    ) {
        val ink = if (open) colors.text else colors.textMuted
        Canvas(Modifier.fillMaxSize()) {
            val filled = when {
                !open -> 0f
                still -> if (level() > 0f) 1f else 0f
                else -> level().coerceIn(0f, 1f)
            }
            if (filled > 0f) wash(colors.accentTint, filled)
            microphone(ink, colors.accent, filled, crossed = !open)
        }
    }
}

/** The circle's own fill, from its base up. */
private fun DrawScope.wash(color: Color, filled: Float) {
    val inside = Border.strong.toPx()
    val circle = Path().apply { addOval(Rect(Offset.Zero, size).deflate(inside)) }
    clipPath(circle) {
        val top = size.height * (1f - filled)
        drawRect(color, topLeft = Offset(0f, top), size = Size(size.width, size.height - top))
    }
}

/**
 * The microphone of the app's icons (`mic`, `mic-off`), drawn here at [MARK] so that its body can be filled: on their
 * grid of 24, a body of 6 by 13, the arc under it and its foot, in their stroke of 1.75.
 */
private fun DrawScope.microphone(ink: Color, fill: Color, filled: Float, crossed: Boolean) {
    val unit = MARK.toPx() / GRID
    val corner = Offset((size.width - MARK.toPx()) / 2, (size.height - MARK.toPx()) / 2)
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

/** The circle: more than a target, for a control he reaches for without looking. */
internal val MICROPHONE: Dp = 56.dp

/** The microphone's mark in it. */
private val MARK: Dp = 40.dp

/** The icons' own grid and stroke. */
private const val GRID = 24f
private const val LINE = 1.75f
