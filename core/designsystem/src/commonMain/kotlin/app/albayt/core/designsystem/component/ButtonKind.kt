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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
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

/** How a button of one kind is drawn: its fill, its words' colour, its outline if it has one, and its press's ink. */
private class ButtonLook(val fill: Color, val content: Color, val outline: Color?, val ink: Color)

/** The look of each kind while it can be used (the board's K1). */
@Composable
private fun ButtonKind.look(): ButtonLook {
    val colors = AppTheme.colors
    // The wash of a press is a tenth of the ink on the button's fill: `onAccent` on the main button, `danger` on the
    // delete button, `text` on the page.
    return when (this) {
        ButtonKind.Primary -> ButtonLook(colors.accent, colors.onAccent, outline = null, ink = colors.onAccent)
        ButtonKind.Secondary -> ButtonLook(Color.Transparent, colors.text, colors.line, ink = colors.text)
        ButtonKind.Danger -> ButtonLook(Color.Transparent, colors.danger, colors.danger, ink = colors.danger)
        ButtonKind.Text -> ButtonLook(Color.Transparent, colors.accentInk, outline = null, ink = colors.text)
    }
}

/**
 * A disabled button (K1): a `surface` fill, a `lineSoft` outline and `textMuted` words. It carries no yellow: the
 * yellow comes when the action can be taken. A button of words only is its words alone.
 */
@Composable
private fun ButtonKind.disabledLook(): ButtonLook {
    val colors = AppTheme.colors
    return when (this) {
        ButtonKind.Text -> ButtonLook(Color.Transparent, colors.textMuted, outline = null, ink = colors.text)
        else -> ButtonLook(colors.surface, colors.textMuted, colors.lineSoft, ink = colors.text)
    }
}

/**
 * A button: a `pill`, 44 visible and at least 48 to touch. [icon] sits before the words, at `iconSmall` (the board's
 * «نزّل كل القرآن», Q10), and [trailing] after them («التالية», M3). The words are the button's spoken label, in
 * `button`; a button of words only ([ButtonKind.Text]) has them in `label`. [said] is what a screen reader hears of it
 * where its words alone do not say enough («اسأل», which is about the ayah in front of them). [tall], it is 56 high
 * (the board's `.btn.tall`: the answers of an alarm's page, T5), so a thumb finds it without looking.
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: AppIcon? = null,
    enabled: Boolean = true,
    said: String? = null,
    tall: Boolean = false,
    trailing: AppIcon? = null,
) {
    val shape = RoundedCornerShape(Radius.pill)
    val look = if (enabled) kind.look() else kind.disabledLook()
    val fill = look.fill
    val content = look.content
    val border = look.outline?.let { Modifier.border(Border.hairline, it, shape) } ?: Modifier
    val click = when {
        enabled -> Modifier.tappable(shape, Role.Button, onClick, ink = look.ink)
        // Still a button to a screen reader, which says in its own words that it cannot be used now.
        // Its words are its own, as a button's that can be used are: without them it would say only that it cannot.
        else -> Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            disabled()
        }
    }
    val words = if (kind == ButtonKind.Text) AppTheme.text.label else AppTheme.text.button
    // Like TouchTarget, but the pill takes the caller's minimum width, so `Modifier.fillMaxWidth()` makes a full-width
    // button; the pill keeps its own height (`button`) inside the 48 dp target.
    Layout(
        modifier = modifier.sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget),
        content = {
            Row(
                modifier = Modifier
                    .heightIn(min = if (tall) Measure.alarmButton else Measure.button)
                    .background(fill, shape)
                    .then(border)
                    .then(if (said == null) Modifier else Modifier.semantics { contentDescription = said })
                    .then(click)
                    .padding(horizontal = Measure.buttonPadding, vertical = Space.s8),
                horizontalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.iconSmall)
                BasicText(text, style = words.copy(color = content, textAlign = TextAlign.Center))
                if (trailing != null) Icon(trailing, contentDescription = null, tint = content, size = Size.iconSmall)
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
    TouchTarget(modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onClick, ink = tint)) {
        Icon(icon, contentDescription = label, tint = tint, size = size)
    }
}
