package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * One choice among a few, in a box of its own (the board's `.ropt`: a station in R2; K2 draws its states): a radio
 * circle, [title] in `label` over an optional [subtitle] in `meta`, and an optional drawing at its [end] (the four
 * bars of the station that is on, [OnAirBars]). Radius `option`, 10 above and below and 12 at its sides, at least
 * 48 high.
 *
 * - **Chosen** ([selected]): an outline of 1.5 in `accentInk`, and the circle's line 1.5 in `text` with a dot in it.
 *   Otherwise the outline is 1 in `lineSoft` and the circle's line 1 in `line`.
 * - **Not to be had yet** ([enabled] false; R2's «تُضاف لاحقًا»): its title in `textMuted`, and it does not answer
 *   a touch.
 * - **A screen reader** hears it as one radio button with its words, chosen or not; the circle says nothing more.
 *   The caller puts the boxes of one choice in one group.
 */
@Composable
fun OptionBox(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    end: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.option)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.tapTarget)
            .border(
                width = if (selected) Border.strong else Border.hairline,
                color = if (selected) colors.accentInk else colors.lineSoft,
                shape = shape,
            )
            .semantics { this.selected = selected }
            .tappable(shape, Role.RadioButton, onSelect, enabled = enabled)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioCircle(selected)
        Column(Modifier.weight(1f)) {
            BasicText(title, style = AppTheme.text.label.copy(color = if (enabled) colors.text else colors.textMuted))
            if (subtitle != null) BasicText(subtitle, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        end?.invoke()
    }
}

/** The radio circle (the board's `.rd`, K2): 18 across with a line of 1; chosen, a line of 1.5 in `text` and a dot. */
@Composable
internal fun RadioCircle(selected: Boolean) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .size(Measure.radio)
            .border(
                width = if (selected) Border.strong else Border.hairline,
                color = if (selected) colors.text else colors.line,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(RADIO_DOT).background(colors.text, CircleShape))
    }
}

/** `.rd.on:after`: the dot stands 3 inside the circle's line of 1.5, so it is 9 of the 18. */
private val RADIO_DOT: Dp = 9.dp
