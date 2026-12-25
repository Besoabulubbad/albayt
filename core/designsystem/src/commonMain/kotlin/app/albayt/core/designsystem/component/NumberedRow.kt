package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * A row that is one numbered sentence (the board's `.row` with `.anum`; the six rules of A7): [number] in a small
 * box at the start, level with the sentence's first line, and [text] in `body`. It is a row of a [RowList], split
 * from the next by the caller's [Divider].
 *
 * The box is `bg` with a hairline of `lineSoft`, radius `small`, at least 36 wide and 28 high, its number in
 * `metaStrong`. The number grows with the text, and the box with it. A screen reader hears the row as one: the
 * number, then the sentence.
 */
@Composable
fun NumberedRow(number: String, text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.small)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = BoardMeasure.numberBoxWidth, minHeight = BoardMeasure.numberBoxHeight)
                .background(colors.bg, shape)
                .border(Border.hairline, colors.lineSoft, shape)
                .padding(horizontal = Space.s4),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(number, style = AppTheme.text.metaStrong.copy(color = colors.text))
        }
        BasicText(text, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
    }
}
