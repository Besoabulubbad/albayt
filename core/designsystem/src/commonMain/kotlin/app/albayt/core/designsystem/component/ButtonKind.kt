package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.button

/** The button kinds of the board. One [Primary] per screen: the accent is for a screen's one main action. */
enum class ButtonKind {
    /** `.btn`: `accent` fill, `onAccent` words. */
    Primary,

    /** `.btn2`: a `line` outline, no fill. */
    Secondary,

    /** `.btnd`: a `danger` outline and `danger` words. */
    Danger,

    /** Words only, in `accentInk`. */
    Text,
}

/**
 * A button: a `pill`, 44 visible and at least 48 to touch. [icon] sits before the words. The words are the button's
 * spoken label. Disabled, it is a `surface` fill with `textMuted` words (docs/design-requests.md).
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: AppIcon? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(Radius.pill)
    val colors = AppTheme.colors
    val (fill, content) = when {
        !enabled -> colors.surface to colors.textMuted
        kind == ButtonKind.Primary -> colors.accent to colors.onAccent
        kind == ButtonKind.Danger -> Color.Transparent to colors.danger
        kind == ButtonKind.Secondary -> Color.Transparent to colors.text
        else -> Color.Transparent to colors.accentInk
    }
    val outline = when {
        !enabled -> colors.lineSoft
        kind == ButtonKind.Secondary -> colors.line
        kind == ButtonKind.Danger -> colors.danger
        else -> null
    }
    val border = if (outline != null) Modifier.border(Border.hairline, outline, shape) else Modifier
    val click = if (enabled) Modifier.tappable(shape, Role.Button, onClick) else Modifier.semantics { disabled() }
    // Like TouchTarget, but the pill takes the caller's minimum width, so `Modifier.fillMaxWidth()` makes a full-width
    // button; the pill keeps its own height (`button`) inside the 48 dp target.
    Layout(
        modifier = modifier.sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget),
        content = {
            Row(
                modifier = Modifier
                    .heightIn(min = Measure.button)
                    .background(fill, shape)
                    .then(border)
                    .then(click)
                    .padding(horizontal = Measure.buttonPadding, vertical = Space.s8),
                horizontalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.icon)
                BasicText(text, style = AppTheme.text.button.copy(color = content, textAlign = TextAlign.Center))
            }
        },
    ) { measurables, constraints ->
        val pill = measurables.first().measure(constraints.copy(minHeight = 0))
        val width = maxOf(pill.width, constraints.minWidth)
        val height = maxOf(pill.height, constraints.minHeight)
        layout(width, height) { pill.place((width - pill.width) / 2, (height - pill.height) / 2) }
    }
}

/**
 * An icon-only button: the icon at [size] (`icon` unless the board says otherwise) in a 48 × 48 target. [label] is
 * spoken by TalkBack and VoiceOver and is required.
 */
@Composable
fun IconButton(
    icon: AppIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.colors.text,
    size: Dp = Size.icon,
) {
    TouchTarget(modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onClick)) {
        Icon(icon, contentDescription = label, tint = tint, size = size)
    }
}
