package app.qurancommunity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.icon.Icon
import app.qurancommunity.core.designsystem.tokens.Border
import app.qurancommunity.core.designsystem.tokens.Layout
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space

/** A card (design v8 §6): `surface`, a `line` hairline, radius `l`, padding `cardPadding`, gap `cardGap`. No shadow. */
@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.l)
    val click = if (onClick != null) Modifier.tappable(shape, Role.Button, onClick) else Modifier
    Column(
        modifier = modifier
            .background(AppTheme.colors.surface, shape)
            .border(Border.hairline, AppTheme.colors.line, shape)
            .then(click)
            .padding(Layout.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Layout.cardGap),
        content = content,
    )
}

/** What a [ListRow] shows on its end side (design v8 §6). */
sealed interface RowTrailing {
    data object None : RowTrailing

    /** A chevron in `iconQuiet`: the row opens something. */
    data object Chevron : RowTrailing

    /** A value in `meta`, e.g. the chosen reciter. */
    data class Value(val text: String) : RowTrailing

    /** A badge, e.g. a waiting count. */
    data class Badge(val text: String) : RowTrailing

    /** A [Switch]; the row's title is its label. */
    data class Toggle(
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val onLabel: String,
        val offLabel: String,
    ) : RowTrailing

    /** An [IconButton] with its spoken label. */
    data class Action(val icon: AppIcon, val label: String, val onClick: () -> Unit) : RowTrailing
}

@Composable
private fun Modifier.toggles(toggle: RowTrailing.Toggle, shape: Shape): Modifier = this
    .semantics { stateDescription = if (toggle.checked) toggle.onLabel else toggle.offLabel }
    .tappable(shape, Role.Switch, { toggle.onCheckedChange(!toggle.checked) })

/**
 * A list row (design v8 §6): at least `rowMin` high (`settingsRowMin` when [settings]), an optional leading icon in
 * `accent`, the title in `subhead`, an optional subtitle in `meta`, and a [trailing] part. Rows inside one card are
 * split by `line` (the caller's [Divider]).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: AppIcon? = null,
    trailing: RowTrailing = RowTrailing.None,
    settings: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.m)
    val click = when {
        // The whole row is the switch, not only its knob.
        trailing is RowTrailing.Toggle -> Modifier.toggles(trailing, shape)
        onClick != null -> Modifier.tappable(shape, Role.Button, onClick)
        else -> Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (settings) Size.settingsRowMin else Size.rowMin)
            .then(click)
            .padding(horizontal = Layout.rowPaddingH, vertical = Layout.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.accent, size = Size.iconM)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            BasicText(title, style = AppTheme.text.subhead.copy(color = colors.text))
            if (subtitle != null) BasicText(subtitle, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        when (trailing) {
            RowTrailing.None -> Unit
            RowTrailing.Chevron ->
                Icon(AppIcon.Forward, contentDescription = null, tint = colors.iconQuiet, size = Size.iconM)
            is RowTrailing.Value -> BasicText(trailing.text, style = AppTheme.text.meta.copy(color = colors.textMuted))
            is RowTrailing.Badge -> Tag(trailing.text)
            is RowTrailing.Toggle -> TouchTarget { SwitchTrack(trailing.checked) }
            is RowTrailing.Action -> IconButton(trailing.icon, trailing.label, trailing.onClick, tint = colors.accent)
        }
    }
}

/** The `line` hairline between rows of one card. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier.fillMaxWidth().heightIn(min = Border.hairline).background(AppTheme.colors.line),
    )
}

/**
 * A section header (design v8 §6): the title in `subhead` on the start side; an optional link («الكل») in `label`
 * `accent` on the end side. The title is a heading for screen readers.
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, link: String? = null, onLink: (() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Layout.screenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (link != null && onLink != null) Button(link, onLink, kind = ButtonKind.Text)
    }
}

/**
 * An empty state (design v8 §6): an invitation, not an apology. The title in `subhead`, one line in `bodyS`, one
 * button.
 */
@Composable
fun EmptyState(
    title: String,
    body: String?,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Layout.screenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        if (icon != null) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(Size.avatarL).background(AppTheme.colors.accentTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = AppTheme.colors.accent, size = Size.iconL)
            }
        }
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
        )
        if (body != null) {
            BasicText(
                body,
                style = AppTheme.text.bodyS.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
            )
        }
        // An empty state with nothing to do (no results) has no button: never a dead control.
        if (action != null) Button(action, onAction, kind = ButtonKind.Secondary)
    }
}

/**
 * A toast (design v8 §6): `inverse`, radius `m`, an icon, the text and an optional action in `onAccentMuted`. The
 * caller shows it above the player bar for four seconds.
 */
@Composable
fun Toast(
    text: String,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.inverse, RoundedCornerShape(Radius.m))
            .padding(horizontal = Space.s12, vertical = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.onInverse, size = Size.iconM)
        BasicText(
            text,
            style = AppTheme.text.bodyS.copy(color = colors.onInverse),
            modifier = Modifier.weight(1f).padding(vertical = Space.s8),
        )
        if (action != null && onAction != null) {
            TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onAction)) {
                BasicText(action, style = AppTheme.text.label.copy(color = colors.onAccentMuted))
            }
        }
    }
}
