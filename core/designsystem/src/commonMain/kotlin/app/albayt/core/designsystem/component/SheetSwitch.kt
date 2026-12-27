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
import app.albayt.core.designsystem.AppTheme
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
