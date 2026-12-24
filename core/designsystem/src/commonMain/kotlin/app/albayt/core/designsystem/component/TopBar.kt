package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** The top bar's least height, for a screen that keeps room for the bar before it has been measured. */
val TopBarMinHeight: Dp = Measure.topBar

/**
 * An icon button in a [TopBar]: the icon and its spoken label. [outlined], it sits in a `lineSoft` circle of 44 (the
 * board's arrows between months, H5). Not [enabled], it is drawn in `textMuted` and does nothing.
 */
data class TopBarAction(
    val icon: AppIcon,
    val label: String,
    val onClick: () -> Unit,
    val outlined: Boolean = false,
    val enabled: Boolean = true,
)

/** The back button of a [TopBar], with its spoken label from the caller's strings. */
data class TopBarBack(val label: String, val onClick: () -> Unit)

/**
 * The top bar (the board's `.top`): at least 56 high on `bg`, no divider. Back (mirrored in RTL, from
 * [AppIcon.Back]), the title in `title` with an optional [subtitle] under it in `meta`, and at most two actions on
 * the far side.
 */
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    back: TopBarBack? = null,
    actions: List<TopBarAction> = emptyList(),
    subtitle: String? = null,
) {
    require(actions.size <= MAX_ACTIONS) { "A top bar has at most $MAX_ACTIONS actions" }
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.topBar)
            .background(colors.bg)
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (back != null) IconButton(AppIcon.Back, back.label, back.onClick)
        Column(Modifier.weight(1f).padding(horizontal = if (back == null) Space.s12 else Space.s4)) {
            BasicText(
                text = title,
                style = AppTheme.text.title.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) BasicText(subtitle, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        actions.forEach { action ->
            if (action.outlined) OutlinedAction(action) else IconButton(action.icon, action.label, action.onClick)
        }
    }
}

/** An action in its circle: 44 across with a `lineSoft` outline, in a whole 48 target. */
@Composable
private fun OutlinedAction(action: TopBarAction) {
    val colors = AppTheme.colors
    TouchTarget(
        Modifier
            .semantics { if (!action.enabled) disabled() }
            .tappable(CircleShape, Role.Button, action.onClick, enabled = action.enabled),
    ) {
        Box(
            Modifier.size(Measure.iconButton).border(Border.hairline, colors.lineSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                action.icon,
                action.label,
                tint = if (action.enabled) colors.text else colors.textMuted,
                size = Size.icon,
            )
        }
    }
}

private const val MAX_ACTIONS = 2

/** A screen's large title in `display`, and an optional line under it in `meta`. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        BasicText(
            title,
            style = AppTheme.text.display.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) BasicText(subtitle, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}
