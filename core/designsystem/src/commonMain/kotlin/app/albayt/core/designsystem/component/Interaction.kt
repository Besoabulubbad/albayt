package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size

/**
 * The states every tappable component shares (the board's K1 and K2; design answers, round 3, point 4).
 *
 * - **Pressed:** the component is washed with a tenth (`share.pressedWash`) of the [ink] that sits on its fill, in
 *   its own [shape], faded in and out at `fast`. So every fill keeps its colour: `text` on `bg` and the surfaces,
 *   `onAccent` on the main button, `bg` on what is filled with `text`.
 * - **Focused** (a keyboard or a switch control, never a touch): a ring of `accentInk`, `border.focus` wide, drawn
 *   outside the component and `border.focusGap` away from it, following its shape. A list cuts what leaves it, so a
 *   row inside a list ([ringInside]) draws its ring just inside its own edge.
 *
 * [does] names what a press does, for a screen reader, where the component's own words do not («انسخ» for a line
 * that shows a number).
 */
@Composable
internal fun Modifier.tappable(
    shape: Shape,
    role: Role,
    onClick: () -> Unit,
    enabled: Boolean = true,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    ink: Color = AppTheme.colors.text,
    ringInside: Boolean = false,
    does: String? = null,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val wash by animateColorAsState(
        targetValue = if (pressed) ink.copy(alpha = Shares.pressedWash) else Color.Transparent,
        animationSpec = movement(Durations.fast),
    )
    val ring = if (focused) Modifier.focusRing(shape, AppTheme.colors.accentInk, ringInside) else Modifier
    return this
        .then(ring)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClickLabel = does,
            role = role,
            onClick = onClick,
        )
        .background(wash, shape)
}

/** The focus ring: outside [shape] and a gap away, or just inside its edge when [inside]. */
internal fun Modifier.focusRing(
    shape: Shape,
    color: Color,
    inside: Boolean = false,
    width: Dp = Border.focus,
): Modifier = drawWithCache {
    val line = width.toPx()
    // How far the middle of the ring's line is from the component's edge: outwards, or inwards when cut by a list.
    val grow = if (inside) -line / 2 else Border.focusGap.toPx() + line / 2
    val ring = shape.createOutline(size, layoutDirection, this).grown(grow)
    onDrawWithContent {
        drawContent()
        drawOutline(ring, color, style = Stroke(line))
    }
}

/** This outline pushed out by [by] on every side, its corners growing with it so the two stay parallel. */
private fun Outline.grown(by: Float): Outline = when (this) {
    is Outline.Rectangle -> Outline.Rectangle(rect.inflate(by))
    is Outline.Rounded -> Outline.Rounded(
        RoundRect(
            left = roundRect.left - by,
            top = roundRect.top - by,
            right = roundRect.right + by,
            bottom = roundRect.bottom + by,
            topLeftCornerRadius = roundRect.topLeftCornerRadius.grown(by),
            topRightCornerRadius = roundRect.topRightCornerRadius.grown(by),
            bottomRightCornerRadius = roundRect.bottomRightCornerRadius.grown(by),
            bottomLeftCornerRadius = roundRect.bottomLeftCornerRadius.grown(by),
        ),
    )
    // A shape drawn by hand keeps its own edge.
    is Outline.Generic -> this
}

private fun CornerRadius.grown(by: Float): CornerRadius =
    CornerRadius((x + by).coerceAtLeast(0f), (y + by).coerceAtLeast(0f))

/**
 * Centres [content] in a box at least `tapTarget` square (48 × 48), so anything that looks smaller is still easy to
 * tap (brief §10).
 */
@Composable
internal fun TouchTarget(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget), contentAlignment = Alignment.Center) {
        content()
    }
}
