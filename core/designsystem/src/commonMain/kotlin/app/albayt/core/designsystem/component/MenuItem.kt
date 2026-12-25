package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.icon.AppIcon

/**
 * One row of a [MenuSheet]: its icon, its words, and what choosing it does. A menu whose choices do not all have an
 * icon in the design's set (design/v10/ICONS.md) gives none of them one ([icon] null), so its words stand in line.
 */
data class MenuItem(val icon: AppIcon?, val label: String, val onClick: () -> Unit)

/**
 * The menu behind a ⋮ button, as the board draws the one menu it draws (L4e, a message's): a sheet over the scrim
 * with one list, a row for each of its [items], the icon (if it has one) in `textMuted` and the words in `label`.
 * Rows are split by the list's hairline. Tapping the scrim, or Back, calls [onDismiss]; the caller closes the menu
 * when a row is chosen.
 */
@Composable
fun MenuSheet(
    visible: Boolean,
    items: List<MenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    ModalSheet(visible, onDismiss, modifier, reducedMotion) {
        RowList(inSheet = true) {
            items.forEachIndexed { index, item ->
                if (index > 0) Divider()
                ListRow(item.label, icon = item.icon, onClick = item.onClick)
            }
        }
    }
}
