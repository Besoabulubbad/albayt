package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import androidx.compose.ui.geometry.Size as GeometrySize

/**
 * The moon at a phase, drawn for the app (design/v10/ICONS.md): its lit part over its dark part, the terminator an
 * ellipse, in a `line` outline. [lit] is
 * the lit fraction (0 to 1). Waxing, the lit side is on the right as seen from the northern hemisphere; [southernSky]
 * turns it round. The sky is not mirrored in right-to-left layouts. Decorative: the row around it says the phase.
 */
@Composable
fun MoonPhase(lit: Float, waxing: Boolean, size: Dp, modifier: Modifier = Modifier, southernSky: Boolean = false) {
    val fraction = lit.coerceIn(0f, 1f)
    val litOnRight = waxing != southernSky
    Canvas(modifier.size(size).border(Border.hairline, AppTheme.colors.line, CircleShape)) {
        val d = this.size.minDimension
        val r = d / 2
        drawCircle(FixedColors.moonDark, r)
        drawArc(
            color = FixedColors.moonLit,
            startAngle = if (litOnRight) -QUARTER_TURN else QUARTER_TURN,
            sweepAngle = HALF_TURN,
            useCenter = true,
        )
        val rx = r * kotlin.math.abs(2 * fraction - 1)
        drawOval(
            color = if (fraction >= HALF) FixedColors.moonLit else FixedColors.moonDark,
            topLeft = Offset(r - rx, 0f),
            size = GeometrySize(2 * rx, d),
        )
    }
}

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val HALF = 0.5f
