package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * The places of a break (the board's `.nav3`): the segmented control's track and thumb, each segment with its icon
 * before its words. From large text (150%) the icons give their room to the words. Each is a whole target.
 *
 * **No word is ever broken:** where the places do not stand beside one another with their words whole, they take two
 * in a row, and the last of three has a row of its own (`.big .nav3`, which wraps).
 */
@Composable
fun FootPlaces(places: List<FootPlace>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val large = LocalDensity.current.fontScale >= TextScales.large
    val track = RoundedCornerShape(if (large) Radius.option else Radius.pill)
    Layout(
        content = {
            places.forEachIndexed { index, place ->
                Segment(place, here = index == selected, icon = !large) { onSelect(index) }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, track)
            .padding(Measure.segmentInset)
            .selectableGroup(),
    ) { segments, constraints ->
        val width = constraints.maxWidth
        val widest = segments.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val rows = segments.chunked(if (widest * segments.size <= width) segments.size else TWO)
        val placed = rows.map { row ->
            val each = width / row.size
            val tall = row.maxOf { it.maxIntrinsicHeight(each) }
            row.map { it.measure(Constraints.fixed(each, tall)) }
        }
        layout(width, placed.sumOf { it.first().height }) {
            var top = 0
            placed.forEach { row ->
                row.forEachIndexed { index, segment -> segment.placeRelative(index * segment.width, top) }
                top += row.first().height
            }
        }
    }
}

@Composable
private fun Segment(place: FootPlace, here: Boolean, icon: Boolean, onSelect: () -> Unit) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val thumb = if (here) {
        Modifier
            .elevated(Elevations.level1, shape)
            .background(colors.bg, shape)
            .border(Border.hairline, colors.lineSoft, shape)
    } else {
        Modifier
    }
    Row(
        Modifier
            .heightIn(min = Size.tapTarget - Measure.segmentInset - Measure.segmentInset)
            .then(thumb)
            .semantics {
                selected = here
                contentDescription = place.label
                place.state?.let { stateDescription = it }
            }
            .tappable(shape, Role.Tab, onSelect)
            .padding(horizontal = Space.s4, vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (here) colors.text else colors.textMuted
        if (icon) Icon(place.icon, contentDescription = null, tint = color, size = Size.iconSmall)
        Box(Modifier.clearAndSetSemantics { }, Alignment.Center) {
            // The chosen words are the wider: every segment has the room for them, so that choosing one moves nothing.
            BasicText(place.label, style = AppTheme.text.label, modifier = Modifier.drawWithContent { })
            val style = if (here) AppTheme.text.label else AppTheme.text.chip
            BasicText(place.label, style = style.copy(color = color, textAlign = TextAlign.Center))
        }
        if (place.waits) Box(Modifier.size(Space.s6).background(colors.accent, CircleShape))
    }
}

/** Where they do not all fit beside one another, two do. */
private const val TWO = 2
