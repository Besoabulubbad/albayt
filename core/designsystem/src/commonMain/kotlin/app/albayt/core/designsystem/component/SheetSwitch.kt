package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The title of a sheet that is one switch (S3d): [title] in `subhead`, under it in `meta` how it stands ([toggle]'s
 * own words), and the switch at the end. It stands at the sheet's edge with no list around it, and is pressed whole.
 */
@Composable
fun SheetSwitch(title: String, toggle: RowTrailing.Toggle, modifier: Modifier = Modifier) = Row(
    modifier
        .fillMaxWidth()
        .heightIn(min = Size.tapTarget)
        .toggles(toggle, RoundedCornerShape(Radius.small)),
    horizontalArrangement = Arrangement.spacedBy(Space.s8),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        BasicText(title, style = AppTheme.text.subhead.copy(color = AppTheme.colors.text))
        BasicText(
            if (toggle.checked) toggle.onLabel else toggle.offLabel,
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        )
    }
    RowEnd(toggle)
}

/**
 * The head of a sheet that stays open beside a page still in use (L3j): what the sheet is, in `subhead`, and at its end
 * the × that closes it, in `textMuted` and a whole 48 target. Such a sheet is not over in one press as others are, and
 * whoever cannot drag, or does not know that the page beside it closes it, has a plain way out. [close] is what a
 * screen reader hears.
 */
@Composable
fun SheetHead(title: String, close: String, onClose: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Space.s8),
    verticalAlignment = Alignment.CenterVertically,
) {
    BasicText(
        title,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.weight(1f).semantics { heading() },
    )
    IconButton(AppIcon.Close, close, onClose, tint = AppTheme.colors.textMuted)
}
