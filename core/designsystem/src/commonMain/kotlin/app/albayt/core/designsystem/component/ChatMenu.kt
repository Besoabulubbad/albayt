package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Space

/**
 * What the menu of a message holds (L4e, L4f, M6), for the sheet that a long press on it opens, and its ⋮.
 *
 * - **Its head is the message itself:** the writer's picture at 20, their [name] in `metaStrong` and two lines of
 *   their [words] in `meta`, in a box on `surface` with corners 16. The person sees what they act on, also when the
 *   sheet covers the list. A screen reader hears it as the sheet's heading.
 * - **[first] stands alone,** in a card of its own («ردّ», the nearest to the thumb). The other [items] are in a
 *   second card, 8 under it, each with what follows from it in its second line. No row is red.
 * - **[note]** under them, in `caption`: what holds of all of it («تُحذف كل الرسائل عند نهاية البث.»).
 *
 * The caller closes the sheet when a row is chosen. With no [first] (a visitor, who answers nothing) the head and the
 * second card are all there is.
 */
@Composable
fun ColumnScope.ChatMenuList(
    name: String,
    words: String,
    items: List<MenuItem>,
    picture: Int? = null,
    first: MenuItem? = null,
    note: String? = null,
) {
    val heard = heardTogether(listOf(name, words))
    AnsweredBox(
        Answered(words, name, picture = picture, mark = false, head = true),
        Modifier.fillMaxWidth(),
        inside = Modifier.clearAndSetSemantics {
            contentDescription = heard
            heading()
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        if (first != null) RowList(inSheet = true) { MenuRow(first) }
        if (items.isNotEmpty()) {
            RowList(inSheet = true) {
                items.forEachIndexed { index, item ->
                    if (index > 0) Divider()
                    MenuRow(item)
                }
            }
        }
    }
    if (note != null) BasicText(note, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
}

@Composable
private fun MenuRow(item: MenuItem) = ListRow(
    item.label,
    subtitle = item.text,
    icon = item.icon,
    onClick = item.onClick,
)
