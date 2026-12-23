package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Size

/**
 * The states every tappable component shares (design v8 §6): pressed is a `surfaceSunk` overlay faded in at `fast`;
 * focused is a 2 dp `accent` ring ([Border.focus]). [shape] is the component's own shape.
 */
@Composable
internal fun Modifier.tappable(
    shape: Shape,
    role: Role,
    onClick: () -> Unit,
    enabled: Boolean = true,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val overlay by animateColorAsState(
        targetValue = if (pressed) AppTheme.colors.surfaceSunk.copy(alpha = PRESS_OVERLAY) else Color.Transparent,
        animationSpec = tween(Durations.fast, easing = Easings.standard),
    )
    val ring = if (focused) Modifier.border(Border.focus, AppTheme.colors.accent, shape) else Modifier
    return this
        .then(ring)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
        .background(overlay, shape)
}

/**
 * Centres [content] in a box at least `touchMin` square (48 × 48), so anything that looks smaller is still easy to
 * tap (design v8 §4).
 */
@Composable
internal fun TouchTarget(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.sizeIn(minWidth = Size.touchMin, minHeight = Size.touchMin), contentAlignment = Alignment.Center) {
        content()
    }
}

/** How much of `surfaceSunk` the press overlay shows. */
private const val PRESS_OVERLAY = 0.6f
