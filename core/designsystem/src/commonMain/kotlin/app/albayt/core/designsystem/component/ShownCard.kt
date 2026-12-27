package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * The card over the reciter's foot while an ayah from the questions is shown to the listeners (the board's `.shb`;
 * S6b): [title] in `label` with [count] at its end, what was asked of it ([asked]) in `meta`, and two buttons: [back]
 * to the list and [next], the next ayah of it, which is not there after the last. An outline of `accentInk` at 1.5, 12
 * from the page's sides. A screen reader hears [said] in the words' place. While a press is on its way ([enabled]
 * false) [next] is off, and stands where it stood.
 *
 * It leaves the page as much room as it can. From 130% of the text size the buttons stand one under another; from
 * large text (150%) what was asked is not drawn, since the list has it. On a [short] screen it is not drawn either, and
 * the buttons stand after the title, or under it where they do not fit beside it.
 */
@Composable
fun ShownCard(
    title: String,
    asked: String,
    count: String,
    said: String,
    back: LiveAct,
    next: LiveAct?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    short: Boolean = false,
) {
    val colors = AppTheme.colors
    val textScale = LocalDensity.current.fontScale
    val card = modifier
        .fillMaxWidth()
        .background(colors.bg)
        .padding(horizontal = Space.s12, vertical = if (short) Space.s4 else Space.s8)
        .border(Border.strong, colors.accentInk, RoundedCornerShape(Radius.option))
        .padding(horizontal = Space.s12, vertical = if (short) Space.s4 else Space.s10)
    val words = @Composable {
        Column(
            Modifier.clearAndSetSemantics {
                contentDescription = said
                liveRegion = LiveRegionMode.Polite
            },
            verticalArrangement = Arrangement.spacedBy(Space.s2),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                val label = AppTheme.text.label.copy(color = colors.text)
                BasicText(title, Modifier.weight(1f, fill = !short), style = label)
                BasicText(count, style = AppTheme.text.count.copy(color = colors.text))
            }
            if (!short && textScale < TextScales.large) MetaLine(asked)
        }
    }
    val buttons = listOfNotNull(back, next).map { act ->
        @Composable { at: Modifier ->
            Button(act.label, act.onClick, at, ButtonKind.Secondary, act.icon, enabled = enabled || act === back)
        }
    }
    if (short) {
        FlowRow(
            card,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Space.s4),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            words()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalArrangement = Arrangement.spacedBy(Space.s4),
            ) { buttons.forEach { it(Modifier) } }
        }
        return
    }
    Column(card, verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        words()
        if (textScale >= TextScales.mid) {
            buttons.forEach { it(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) { buttons.forEach { it(Modifier.weight(1f)) } }
        }
    }
}
