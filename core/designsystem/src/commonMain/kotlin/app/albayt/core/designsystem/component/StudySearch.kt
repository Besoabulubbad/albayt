package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * One word of an advanced search (the board's `.card.wcd` in Q7): `surface`, radius `card`, 16 from the screen's
 * sides. Its [label] in `caption` («الكلمة»، «ومعها») over its [field], and under them its [rows], a [Divider]
 * between two. [remove], for a word that can be taken out of the search, stands at the label's end.
 */
@Composable
fun WordCard(
    label: String,
    modifier: Modifier = Modifier,
    remove: TextLink? = null,
    field: @Composable () -> Unit,
    rows: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .clip(shape)
            .background(colors.surface, shape),
    ) {
        Row(Modifier.padding(horizontal = Space.s14), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                label,
                style = AppTheme.text.caption.copy(color = colors.textMuted),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = Space.s12, bottom = Space.s6)
                    .semantics { heading() },
            )
            if (remove != null) Button(remove.label, remove.onClick, kind = ButtonKind.Text)
        }
        Column(Modifier.padding(horizontal = Space.s12)) { field() }
        Column(Modifier.padding(vertical = Space.s4), content = rows)
    }
}

/**
 * The heading of a part of a long list that opens under it (Q7c, «حسب السورة»): its [title] in `subhead`, how many it
 * holds ([count]) in `meta`, and a chevron that points down while it is closed and up while it is [open]. 48 high at
 * least, `lineSoft` under it from side to side.
 */
@Composable
fun GroupHead(title: String, count: String, open: Boolean, onTurn: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .semantics(mergeDescendants = true) {
                heading()
                // The phone says «open» or «closed» of it, in its own words.
                if (open) collapse { true.also { onTurn() } } else expand { true.also { onTurn() } }
            }
            .tappable(RectangleShape, Role.Button, onTurn, ringInside = true)
            .lineUnder(colors.lineSoft)
            .padding(horizontal = Space.screenGutter, vertical = Space.s6),
        horizontalArrangement = Arrangement.spacedBy(Space.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, style = AppTheme.text.subhead.copy(color = colors.text), modifier = Modifier.weight(1f))
        BasicText(count, style = AppTheme.text.meta.copy(color = colors.textMuted))
        Icon(
            if (open) AppIcon.Collapse else AppIcon.Expand,
            contentDescription = null,
            tint = colors.textMuted,
            size = Size.iconMedium,
        )
    }
}

/**
 * One way the Mushaf writes a word (the board's `.card.drw` in C2): its own [letters] in `title` and how many places
 * are written so ([count]) in `label`; under them a chip for each whole written word that holds them ([wholes]). The
 * letters are in the app's font: the printed word itself is seen in its ayah, one press away.
 */
@Composable
fun ShapeCard(letters: String, count: String, wholes: List<TextLink>, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(letters, style = AppTheme.text.title.copy(color = colors.text), modifier = Modifier.weight(1f))
            BasicText(count, style = AppTheme.text.label.copy(color = colors.textMuted))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s6)) {
            wholes.forEach { Chip(it.label, selected = false, onClick = it.onClick, action = true) }
        }
    }
}
