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
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** The button kinds of design v8 §6. One [Primary] per screen. */
enum class ButtonKind {
    /** `inverse` fill, `onInverse` text. */
    Primary,

    /** `surface` fill, `lineStrong` border. */
    Secondary,

    /** A secondary button with `danger` text: «ارفض» in the review queue (H2). */
    Danger,

    /** `accent` text, no fill. */
    Text,
}

/**
 * A button: `pill`, `label` text, 44 visible and at least 48 to touch (design v8 §4, §6). [icon] sits before the
 * text. The text is the button's spoken label.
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
        !enabled -> colors.surface to colors.textFaint
        kind == ButtonKind.Primary -> colors.inverse to colors.onInverse
        kind == ButtonKind.Secondary -> colors.surface to colors.text
        kind == ButtonKind.Danger -> colors.surface to colors.danger
        else -> Color.Transparent to colors.accent
    }
    val border = if (!enabled || kind == ButtonKind.Secondary || kind == ButtonKind.Danger) {
        Modifier.border(Border.hairline, colors.lineStrong, shape)
    } else {
        Modifier
    }
    val click = if (enabled) Modifier.tappable(shape, Role.Button, onClick) else Modifier.semantics { disabled() }
    // Like TouchTarget, but the pill takes the caller's minimum width, so `Modifier.fillMaxWidth()` makes a full-width
    // button; the pill keeps its own height (`button`) inside the 48 dp target.
    Layout(
        modifier = modifier.sizeIn(minWidth = Size.touchMin, minHeight = Size.touchMin),
        content = {
            Row(
                modifier = Modifier
                    .heightIn(min = Size.button)
                    .background(fill, shape)
                    .then(border)
                    .then(click)
                    .padding(horizontal = Space.s16),
                horizontalArrangement = Arrangement.spacedBy(Space.s8, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.iconM)
                BasicText(text, style = AppTheme.text.label.copy(color = content, textAlign = TextAlign.Center))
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
 * An icon-only button: the icon at [size] (`iconM` unless the design says otherwise) in a 48 × 48
 * target. [label] is spoken by TalkBack and VoiceOver and is
 * required (design v8 §9).
 */
@Composable
fun IconButton(
    icon: AppIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.colors.text,
    size: Dp = Size.iconM,
) {
    TouchTarget(modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onClick)) {
        Icon(icon, contentDescription = label, tint = tint, size = size)
    }
}
