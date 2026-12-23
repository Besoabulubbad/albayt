package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Space

/** The top bar's least height, for a screen that keeps room for the bar before it has been measured. */
val TopBarMinHeight: Dp = Measure.topBar

/** An icon button in a [TopBar]: the icon and its spoken label. */
data class TopBarAction(val icon: AppIcon, val label: String, val onClick: () -> Unit)

/** The back button of a [TopBar], with its spoken label from the caller's strings. */
data class TopBarBack(val label: String, val onClick: () -> Unit)

/**
 * The top bar (the board's `.top`): at least 56 high on `bg`, no divider. Back (mirrored in RTL, from
 * [AppIcon.Back]), the title in `title`, and at most two actions on the far side.
 */
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    back: TopBarBack? = null,
    actions: List<TopBarAction> = emptyList(),
) {
    require(actions.size <= MAX_ACTIONS) { "A top bar has at most $MAX_ACTIONS actions" }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.topBar)
            .background(AppTheme.colors.bg)
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (back != null) IconButton(AppIcon.Back, back.label, back.onClick)
        BasicText(
            text = title,
            style = AppTheme.text.title.copy(color = AppTheme.colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = if (back == null) Space.s12 else Space.s4)
                .semantics { heading() },
        )
        actions.forEach { IconButton(it.icon, it.label, it.onClick) }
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
