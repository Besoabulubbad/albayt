package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * A chip (the board's `.chip`): 32 high (48 to touch), a `pill`. Off: a `line` outline and no fill. On: a `text` fill
 * with `bg` words, so being chosen never rests on colour alone. An [action] chip («+ كلمة», «كل القرآن ▾») is a
 * button, not a selectable tab; [trailing] adds the chevron of a menu.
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
    disc: ColourDisc? = null,
) = Chip(text, selected, onClick, Measure.chip, modifier, icon, trailing, action, disc = disc)

/**
 * The colour a chip is the choice of, as a disc before its word (G8): [first] alone, or beside [second], each half of
 * the disc, where the choice is of two.
 */
@Immutable
data class ColourDisc(val first: Color, val second: Color = first)

/**
 * A chip whose body is [height] tall: 32, or 36 as a row's one action (U8). [said] is what a screen reader hears of it
 * where its words alone do not say enough («اقبل», of one request among several). [tight], it has 8 at its sides, where
 * several stand in one line (the board's `.mbar .chip`); [danger], its outline and words are the danger's (`.dgr`).
 * [disc] stands before its words.
 */
@Composable
internal fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    trailing: AppIcon? = null,
    action: Boolean = false,
    said: String? = null,
    tight: Boolean = false,
    danger: Boolean = false,
    disc: ColourDisc? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val fill by animateColorAsState(
        if (selected) colors.text else Color.Transparent,
        movement(Durations.fast),
    )
    val (content, outline) = when {
        danger -> colors.danger to colors.danger
        selected -> colors.bg to colors.text
        else -> colors.text to colors.line
    }
    val border = Modifier.border(Border.hairline, outline, shape)
    TouchTarget(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = height)
                // Whether it is chosen is said by the part that is pressed, with its words.
                .semantics {
                    if (!action) this.selected = selected
                    if (said != null) contentDescription = said
                }
                .background(fill, shape)
                .then(border)
                .tappable(shape, if (action) Role.Button else Role.Tab, onClick, ink = content)
                .padding(horizontal = if (tight) Measure.chipPaddingTight else Measure.chipPadding),
            horizontalArrangement = Arrangement.spacedBy(Space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (disc != null) Disc(disc)
            if (icon != null) Icon(icon, contentDescription = null, tint = content, size = Size.iconSmall)
            BasicText(text, style = AppTheme.text.chip.copy(color = content))
            if (trailing != null) Icon(trailing, contentDescription = null, tint = content, size = Size.iconSmall)
        }
    }
}

/** [disc] with a hairline around it, which keeps a colour that is the page's own in sight. */
@Composable
private fun Disc(disc: ColourDisc) {
    val line = AppTheme.colors.line
    Spacer(
        Modifier.size(Measure.colourDisc).clip(CircleShape).border(Border.hairline, line, CircleShape).drawBehind {
            drawRect(disc.first)
            // The second is the half under the line from the lower left to the upper right.
            val half = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(half, disc.second)
        },
    )
}

/**
 * A segmented control (the board's `.seg`): a `surface` `pill` track. The chosen segment is a `bg` thumb with a
 * `lineSoft` ring and the first shadow, its words in `text` at weight 500; the others are `textMuted`. Each segment
 * is at least 48 high to touch.
 *
 * Where a segment's words are cut short to fit («١٥ د»), [said] gives what a screen reader hears for each, in the
 * same order («١٥ دقيقة»); without it the words are heard as they are written.
 *
 * [stacks], for a control of long words («الأولى وحدها ٥٢»): from large text its segments stand one over another.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    said: List<String>? = null,
    stacks: Boolean = false,
) {
    require(said == null || said.size == options.size) { "One spoken word for each segment" }
    val colors = AppTheme.colors
    val stacked = stacks && LocalDensity.current.fontScale >= TextScales.large
    val shape = RoundedCornerShape(if (stacked) Radius.card else Radius.pill)
    val group = modifier.background(colors.surface, shape).padding(Measure.segmentInset).selectableGroup()
    val segments = @Composable { share: Modifier ->
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            val thumb = if (isSelected) {
                Modifier
                    .elevated(Elevations.level1, shape)
                    .background(colors.bg, shape)
                    .border(Border.hairline, colors.lineSoft, shape)
            } else {
                Modifier
            }
            Box(
                modifier = share
                    .heightIn(min = Size.tapTarget - Measure.segmentInset - Measure.segmentInset)
                    .then(thumb)
                    .semantics {
                        this.selected = isSelected
                        said?.let { contentDescription = it[index] }
                    }
                    .tappable(shape, Role.Tab, { onSelect(index) })
                    .padding(horizontal = Space.s4, vertical = Space.s8),
                contentAlignment = Alignment.Center,
            ) {
                val style = if (isSelected) AppTheme.text.label else AppTheme.text.chip
                val color = if (isSelected) colors.text else colors.textMuted
                BasicText(option, style = style.copy(color = color, textAlign = TextAlign.Center))
            }
        }
    }
    if (stacked) Column(group) { segments(Modifier.fillMaxWidth()) } else Row(group) { segments(Modifier.weight(1f)) }
}
