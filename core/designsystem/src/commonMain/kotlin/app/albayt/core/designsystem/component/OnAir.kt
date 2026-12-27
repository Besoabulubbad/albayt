package app.albayt.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import androidx.compose.animation.core.RepeatMode as Pulse

/**
 * The on-air dot by itself (the board's `.dot.pulse`): 8 across, in `accent`, beside the words that say what is on
 * air (R1's line, the head of the radio's card). It pulses once every 1.6 s. With [still], or when the theme says
 * that less motion was asked for ([LocalReducedMotion]), it is a still dot. Decorative: the words beside it say that
 * something is on air.
 */
@Composable
fun OnAirDot(modifier: Modifier = Modifier, still: Boolean = false) {
    val alpha = if (still || LocalReducedMotion.current) {
        1f
    } else {
        val pulse = rememberInfiniteTransition()
        val value by pulse.animateFloat(
            initialValue = 1f,
            targetValue = PULSE_LOW,
            animationSpec = infiniteRepeatable(
                animation = tween(Durations.onAirPulse / 2, easing = LinearEasing),
                repeatMode = Pulse.Reverse,
            ),
        )
        value
    }
    Box(modifier.size(Measure.dot).alpha(alpha).background(AppTheme.colors.accent, CircleShape))
}

/**
 * «مباشر» with the on-air dot (the board's `.livepill`): a `lineSoft` outline, the dot in `accent`, the word in
 * `meta` at weight 500. The dot pulses once every 1.6 s; with [still] (reduced motion) it is a still dot.
 *
 * [off], it says that nothing is heard now (`.livepill.off`; L6a's «انقطع الاتصال»): a `surface2` fill, the word in
 * `textMuted`, and no dot. The two differ by the dot and by their words, not by colour alone.
 */
@Composable
fun OnAirPill(label: String, modifier: Modifier = Modifier, still: Boolean = false, off: Boolean = false) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier
            .then(if (off) Modifier.background(colors.surface2, shape) else Modifier)
            .border(Border.hairline, colors.lineSoft, shape)
            .padding(horizontal = Space.s10, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!off) OnAirDot(still = still)
        BasicText(
            text = label,
            style = AppTheme.text.meta.copy(
                color = if (off) colors.textMuted else colors.text,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

/**
 * The four small bars at the end of the station that is chosen (the board's R2): 22 by 12, in `accent`, standing on
 * one line at four heights. The board draws them still, and so are they. Decorative: the option says that it is
 * chosen, and its words say what is on.
 */
@Composable
fun OnAirBars(modifier: Modifier = Modifier) {
    val accent = AppTheme.colors.accent
    Canvas(modifier.size(BARS_WIDTH, BARS_HEIGHT)) {
        val unit = size.height / BARS_BOX
        val round = CornerRadius(BAR_WIDTH / 2 * unit)
        BAR_HEIGHTS.forEachIndexed { index, height ->
            drawRoundRect(
                color = accent,
                topLeft = Offset((BAR_FIRST + index * BAR_PITCH) * unit, (BARS_BOX - height) * unit),
                size = Size(BAR_WIDTH * unit, height * unit),
                cornerRadius = round,
            )
        }
    }
}

/** How faint the on-air dot gets at the low point of its pulse (the board's `@keyframes pl`). */
private const val PULSE_LOW = 0.3f

/** R2: the room the four bars take. */
private val BARS_WIDTH: Dp = 22.dp
internal val BARS_HEIGHT: Dp = 12.dp

/** R2's drawing, in its own box of 22 by 12: each bar is 3 wide, the first 1 from the side, one every 5. */
private const val BARS_BOX = 12f
private const val BAR_WIDTH = 3f
private const val BAR_FIRST = 1f
private const val BAR_PITCH = 5f
private val BAR_HEIGHTS = listOf(5f, 11f, 7f, 12f)
