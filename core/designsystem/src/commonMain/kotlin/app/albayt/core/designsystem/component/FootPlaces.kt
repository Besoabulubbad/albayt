package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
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
 */
@Composable
fun FootPlaces(places: List<FootPlace>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val icons = LocalDensity.current.fontScale < TextScales.large
    Row(
        modifier.fillMaxWidth().background(colors.surface, shape).padding(Measure.segmentInset).selectableGroup(),
    ) {
        places.forEachIndexed { index, place ->
            val here = index == selected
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
                    .weight(1f)
                    .heightIn(min = Size.tapTarget - Measure.segmentInset - Measure.segmentInset)
                    .then(thumb)
                    .semantics {
                        this.selected = here
                        contentDescription = place.label
                        place.state?.let { stateDescription = it }
                    }
                    .tappable(shape, Role.Tab, { onSelect(index) })
                    .padding(horizontal = Space.s4, vertical = Space.s8),
                horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (here) colors.text else colors.textMuted
                if (icons) Icon(place.icon, contentDescription = null, tint = color, size = Size.iconSmall)
                BasicText(
                    place.label,
                    style = (if (here) AppTheme.text.label else AppTheme.text.chip)
                        .copy(color = color, textAlign = TextAlign.Center),
                    modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics { },
                )
                if (place.waits) Box(Modifier.size(Space.s6).background(colors.accent, CircleShape))
            }
        }
    }
}
