package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.ShadowSpec

/**
 * One of the three shadows (design answers §25): level 1 for the thumb of a segmented control, 2 for what floats
 * (the ayah bar, the dock, a line of confirmation), 3 for sheets and menus. The app is otherwise flat. In the dark
 * theme a shadow does not show, so each level also gets a `lineSoft` outline.
 */
@Composable
internal fun Modifier.elevated(level: ShadowSpec, shape: Shape): Modifier {
    val shadow = dropShadow(
        shape = shape,
        shadow = Shadow(radius = level.blur, color = level.color, offset = DpOffset(0.dp, level.offsetY)),
    )
    return if (AppTheme.dark) shadow.border(Border.hairline, AppTheme.colors.lineSoft, shape) else shadow
}
