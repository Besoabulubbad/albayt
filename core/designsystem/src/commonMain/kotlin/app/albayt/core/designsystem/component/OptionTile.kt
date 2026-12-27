package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/** One of a few to choose from: its [name], a line [about] it, and whether it can be chosen ([enabled]). */
data class OptionTile(val name: String, val about: String? = null, val enabled: Boolean = true)

/**
 * A choice of one among a few, two by two (the board's `.opts` and `.opt`, L3e): each a box of at least 80 with its
 * name in `label`, a line under it in `caption`, and the radio circle at its end. Two that stand side by side are as
 * tall as the taller. From large text (150%) they stand in one column.
 *
 * - **Chosen**, a box has the outline and the dot of [OptionBox]'s.
 * - **Not to be chosen** ([OptionTile.enabled] false): its name in `textMuted`, and it does not answer a touch.
 * - **A screen reader** hears one group of radio buttons, each by its name and its line.
 */
@Composable
fun OptionTiles(options: List<OptionTile>, chosen: Int?, onChoose: (Int) -> Unit, modifier: Modifier = Modifier) {
    val across = if (LocalDensity.current.fontScale >= TextScales.large) 1 else 2
    Column(
        modifier.fillMaxWidth().padding(vertical = Space.s12).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        options.indices.chunked(across).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                row.forEach { at ->
                    Tile(options[at], at == chosen, { onChoose(at) }, Modifier.weight(1f).fillMaxHeight())
                }
                // An odd one keeps its own width.
                if (row.size < across) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Tile(option: OptionTile, chosen: Boolean, onChoose: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.option)
    Row(
        modifier
            .heightIn(min = TILE)
            .border(
                width = if (chosen) Border.strong else Border.hairline,
                color = if (chosen) colors.accentInk else colors.lineSoft,
                shape = shape,
            )
            .semantics { selected = chosen }
            .tappable(shape, Role.RadioButton, onChoose, enabled = option.enabled)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
            val ink = if (option.enabled) colors.text else colors.textMuted
            BasicText(option.name, style = AppTheme.text.label.copy(color = ink))
            option.about?.let { BasicText(it, style = AppTheme.text.caption.copy(color = colors.textMuted)) }
        }
        RadioCircle(chosen)
    }
}

/**
 * The end of a sheet that sends something (L3e): [cancel] at the start, no wider than it needs from 96 on, and [send]
 * over the rest; off until there is something to send. From large text (150%) they stand one over the other, [send]
 * first.
 */
@Composable
fun SheetSend(cancel: String, onCancel: () -> Unit, send: String, onSend: () -> Unit, ready: Boolean) {
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            Button(send, onSend, Modifier.fillMaxWidth(), enabled = ready)
            Button(cancel, onCancel, Modifier.fillMaxWidth(), ButtonKind.Secondary)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            Button(cancel, onCancel, Modifier.widthIn(min = CANCEL), ButtonKind.Secondary)
            Button(send, onSend, Modifier.weight(1f), enabled = ready)
        }
    }
}

/** `.opt`: at least this tall. */
private val TILE: Dp = 80.dp

/** The board's «إلغاء» in L3e, 96 wide. */
private val CANCEL: Dp = 96.dp
