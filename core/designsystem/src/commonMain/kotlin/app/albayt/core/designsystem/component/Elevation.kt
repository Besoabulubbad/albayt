package app.albayt.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.tokens.ShadowSpec

/**
 * One of the three shadows (the board's K3; design answers §25): level 1 for the thumb of a segmented control, 2 for
 * what floats over content (the ayah bar, a line of confirmation, the player bar, the dock, the pill that returns to
 * the recited verse), 3 for sheets and menus. The app is otherwise flat.
 *
 * In dark a shadow does not show. What keeps the theme's own fill already has the line the board draws for it (the
 * thumb its `lineSoft` ring, the player bar and the dock their `line`, a sheet its `lineSoft` top line); what is
 * filled with `text` (the ayah bar, a line of confirmation) stands out by itself. So this adds no outline.
 */
internal fun Modifier.elevated(level: ShadowSpec, shape: Shape): Modifier = dropShadow(
    shape = shape,
    shadow = Shadow(radius = level.blur, color = level.color, offset = DpOffset(0.dp, level.offsetY)),
)
