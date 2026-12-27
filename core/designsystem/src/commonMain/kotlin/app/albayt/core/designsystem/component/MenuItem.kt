package app.albayt.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon

/**
 * One row of a [MenuSheet]: its icon, its words with what comes of it under them ([text], in `meta`), and what
 * choosing it does. A menu whose choices do not all have an icon in the design's set (design/v10/ICONS.md) gives none
 * of them one ([icon] null), so its words stand in line.
 */
data class MenuItem(val icon: AppIcon?, val label: String, val text: String? = null, val onClick: () -> Unit)

/**
 * The menu behind a ⋮ button, as the board draws the one menu it draws (L4e, a message's): a sheet over the scrim
 * with one list, a row for each of its [items], the icon (if it has one) in `textMuted` and the words in `label`.
 * Rows are split by the list's hairline. Tapping the scrim, or Back, calls [onDismiss]; the caller closes the menu
 * when a row is chosen. [title], in `subhead`, says what the menu is of, and [note], in `caption` under the list, what
 * holds of all of it (M6).
 */
@Composable
fun MenuSheet(
    visible: Boolean,
    items: List<MenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    title: String? = null,
    note: String? = null,
) {
    ModalSheet(visible, onDismiss, modifier, reducedMotion) { MenuList(items, title, note) }
}

/** What a [MenuSheet] holds, for a sheet that has more to ask once a row of it was chosen. */
@Composable
fun MenuList(items: List<MenuItem>, title: String? = null, note: String? = null) {
    if (title != null) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
    }
    RowList(inSheet = true) {
        items.forEachIndexed { index, item ->
            if (index > 0) Divider()
            ListRow(item.label, subtitle = item.text, icon = item.icon, onClick = item.onClick)
        }
    }
    if (note != null) BasicText(note, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
}
