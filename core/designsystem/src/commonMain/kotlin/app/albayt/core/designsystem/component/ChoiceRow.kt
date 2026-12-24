package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Space

/**
 * A row that holds a choice (the board's rows of Q5 and Q10, «التنزيل عبر»): its [title] in `label` on the start
 * side, and a [SegmentedControl] at its end, 170 wide at 100% text, wider with larger text or longer words.
 *
 * Where the two do not fit on one line (a narrow phone, large text), the choice goes under the title and fills the
 * row, as a row's button goes under its words.
 */
@Composable
fun ChoiceRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            BasicText(title, style = AppTheme.text.label.copy(color = AppTheme.colors.text))
            SegmentedControl(options, selected, onSelect)
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
    ) { (words, choice), constraints ->
        val width = constraints.maxWidth
        val gap = Space.rowPartsGap.roundToPx()
        // The board's 170 is for its words at 100%: the choice grows with the text, and with longer words.
        val least = (BoardMeasure.rowChoice * fontScale).roundToPx()
        val wanted = maxOf(least, choice.maxIntrinsicWidth(Constraints.Infinity))
        val beside = words.maxIntrinsicWidth(Constraints.Infinity) + gap + wanted <= width
        if (beside) {
            val control = choice.measure(Constraints.fixedWidth(wanted))
            val name = words.measure(Constraints(maxWidth = width - gap - wanted))
            val height = maxOf(control.height, name.height, constraints.minHeight)
            layout(width, height) {
                name.placeRelative(0, (height - name.height) / 2)
                control.placeRelative(width - wanted, (height - control.height) / 2)
            }
        } else {
            val name = words.measure(Constraints(maxWidth = width))
            val control = choice.measure(Constraints.fixedWidth(width))
            val under = name.height + Space.s8.roundToPx()
            layout(width, under + control.height) {
                name.placeRelative(0, 0)
                control.placeRelative(0, under)
            }
        }
    }
}
