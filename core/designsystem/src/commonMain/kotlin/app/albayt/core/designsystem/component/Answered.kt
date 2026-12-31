package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * A message of the chat as another thing shows it: its [words], and whose it was ([name], their [picture]). With no
 * [name] it is here no more, and [words] says so. [title] is what stands beside the picture where that is more than
 * the name («ردّ على يوسف»). [mark]: the mark of an answer stands first. [head]: it is the head of the message's own
 * menu (L4e), which shows two lines of it in a rounder box.
 */
@Immutable
internal class Answered(
    val words: String,
    val name: String? = null,
    val title: String? = name,
    val picture: Int? = null,
    val mark: Boolean = true,
    val head: Boolean = false,
)

/**
 * The one box a message is shown in outside its own row (the board's `.rq`, K6): inside the message that answers it
 * (L4a), over the field while it is being answered (L4g), and at the head of its menu (L4e).
 *
 * On `surface`, corners 12 (`radius.inner`), 6 above and below and 10 at the sides. First the mark of an answer (14,
 * `textMuted`), the person's picture or letter at 20 (`measure.avatarMini`) and their name in `metaStrong`; under
 * them one line of the words in `meta`, `textMuted`, cut with an ellipsis. So it is 48 high, and can be touched
 * whole. One that is here no more is the mark and one muted line, with no picture.
 *
 * As a menu's head: corners 16, 10 above and below and 12 at the sides, no mark, and two lines of the words.
 *
 * [inside] is what the caller does with the box itself: a press, and what a screen reader hears of it.
 */
@Composable
internal fun AnsweredBox(answered: Answered, modifier: Modifier = Modifier, inside: Modifier = Modifier) {
    val colors = AppTheme.colors
    val text = AppTheme.text
    val shape = RoundedCornerShape(if (answered.head) Radius.option else Radius.inner)
    Column(
        modifier
            .background(colors.surface, shape)
            .then(inside)
            .padding(
                horizontal = if (answered.head) Space.s12 else Space.s10,
                vertical = if (answered.head) Space.s10 else Space.s6,
            ),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s6), verticalAlignment = Alignment.CenterVertically) {
            if (answered.mark) {
                Icon(AppIcon.Reply, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
            }
            if (answered.name != null) {
                PersonCircle(answered.name, picture = answered.picture, size = PersonCircleSize.Mini)
                BasicText(
                    answered.title ?: answered.name,
                    style = text.metaStrong.copy(color = colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                BasicText(answered.words, style = text.meta.copy(color = colors.textMuted), maxLines = 1)
            }
        }
        if (answered.name != null) {
            BasicText(
                answered.words,
                style = text.meta.copy(color = colors.textMuted).inItsDirection(answered.words),
                maxLines = if (answered.head) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
