package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * A chip (design v8 §6): `chip` high (48 to touch), `pill`, `label`. Off: `surface` with a `lineStrong` border. On:
 * `inverse` with `onInverse`, so selection never relies on colour alone (§9: the fill changes too). An [action] chip
 * («+ كلمة», «متقدم», «كل القرآن ▾») is a button, not a selectable tab; [trailing] adds the chevron of a menu.
 */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    trailing: AppIcon? = null,
    action: Boolean = false,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val fill by animateColorAsState(
        if (selected) colors.inverse else colors.surface,
        tween(Durations.fast, easing = Easings.standard),
    )
    val content = if (selected) colors.onInverse else colors.text
    val border = if (selected) Modifier else Modifier.border(Border.hairline, colors.lineStrong, shape)
    val state = if (action) Modifier else Modifier.semantics { this.selected = selected }
    TouchTarget(modifier.then(state)) {
        Row(
            modifier = Modifier
                .heightIn(min = Size.chip)
                .background(fill, shape)
                .then(border)
                .tappable(shape, if (action) Role.Button else Role.Tab, onClick)
                .padding(horizontal = Space.s12),
            horizontalArrangement = Arrangement.spacedBy(Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.iconS)
            BasicText(text, style = AppTheme.text.label.copy(color = content))
            if (trailing != null) Icon(trailing, contentDescription = null, tint = content, size = Size.iconS)
        }
    }
}

/** A row of [Chip]s that scrolls horizontally, one selected (design v8 §6, FilterChips and CommunitySegments). */
@Composable
fun FilterChips(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Layout.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        options.forEachIndexed { index, option ->
            Chip(text = option, selected = index == selected, onClick = { onSelect(index) })
        }
    }
}

/**
 * A segmented control (design v8 §6): a `surfaceSunk` `pill` track; the selected segment is `surface` with `text`,
 * the others `textMuted`. Each segment is at least 48 high to touch.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier.background(colors.surfaceSunk, shape).padding(Space.s4).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            val fill by animateColorAsState(
                if (isSelected) colors.surface else colors.surfaceSunk,
                tween(Durations.fast, easing = Easings.standard),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Size.touchMin)
                    .background(fill, shape)
                    .semantics { this.selected = isSelected }
                    .tappable(shape, Role.Tab, { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                val color = if (isSelected) colors.text else colors.textMuted
                BasicText(option, style = AppTheme.text.label.copy(color = color))
            }
        }
    }
}

/** What a [Tag] marks: the accent kind, «تأمّل», or the «مشرف» tag on `inverse` (design v8 §2, §6). */
enum class TagKind { Accent, Reflect, Inverse }

/**
 * A tag or badge (design v8 §6): a `pill` of `accentTint` with `accent` text; «تأمّل» uses `reflectTint`, «مشرف»
 * `inverse`. An optional [icon] leads («أفضل رد» with a check).
 */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, kind: TagKind = TagKind.Accent, icon: AppIcon? = null) {
    val colors = AppTheme.colors
    val (fill, content) = when (kind) {
        TagKind.Accent -> colors.accentTint to colors.accent
        TagKind.Reflect -> colors.reflectTint to colors.onReflectTint
        TagKind.Inverse -> colors.inverse to colors.onInverse
    }
    Row(
        modifier = modifier
            .background(fill, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.iconS)
        BasicText(text = text, style = AppTheme.text.meta.copy(color = content))
    }
}
