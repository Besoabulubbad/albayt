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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * An ayah that was asked about, as the reciter's list has it (design v10 S6): the ayah's [number] in its small box,
 * where it is ([place]) in `label` over what was asked of it by subject ([asked]) in `meta`, and at the end [count] in
 * `count`, with a check once it was shown to the listeners ([done]). A press shows it to them. From large text (150%)
 * the box gives its room to the words, which say the number too.
 *
 * A screen reader hears the row as one button, in the screen's own words ([said]). Nobody who asked is named anywhere.
 */
@Composable
fun AskedRow(
    number: String,
    place: String,
    asked: String,
    count: String,
    said: String,
    done: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.small)
    val press = if (onClick == null) {
        Modifier
    } else {
        Modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            // The press is the outer of the two: what clears the row's own words must not clear its button.
            .then(press)
            .clearAndSetSemantics { contentDescription = said }
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalDensity.current.fontScale < TextScales.large) {
            Box(
                Modifier
                    .sizeIn(minWidth = BoardMeasure.numberBoxWidth, minHeight = BoardMeasure.numberBoxHeight)
                    .background(colors.bg, shape)
                    .border(Border.hairline, colors.lineSoft, shape)
                    .padding(horizontal = Space.s4),
                contentAlignment = Alignment.Center,
            ) { BasicText(number, style = AppTheme.text.metaStrong.copy(color = colors.text)) }
        }
        Column(Modifier.weight(1f)) {
            BasicText(place, style = AppTheme.text.label.copy(color = colors.text))
            MetaLine(asked)
        }
        BasicText(count, style = AppTheme.text.count.copy(color = colors.text))
        // Its room is kept, so that the numbers stand under one another.
        Box(Modifier.size(Size.iconMedium)) {
            if (done) Icon(AppIcon.Done, contentDescription = null, tint = colors.textMuted, size = Size.iconMedium)
        }
    }
}
