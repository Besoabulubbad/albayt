package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Space
import org.jetbrains.compose.resources.stringResource

/**
 * What was reported of one person, as whoever runs the live has it (design v10 M7, the board's `.repi`): the circle at
 * 32, the name in `label` with their [role]'s tag and a [tag] of what was reported after it, the [words] of the message
 * as they were written, and under them the [acts], what one press does about it, in chips that go on to a second line
 * where one does not hold them.
 *
 * - **One who was reported without a message** has no [words]: the tag says what it is.
 * - **The words are the person's own,** as in the chat: nothing in them is a verse, and no address can be pressed.
 * - **A screen reader** hears who, what was reported and the words as one, and then each act with whose it is.
 *
 * Rows are split by the caller's [Divider] and add no sides of their own: the sheet's are around them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportRow(
    name: String,
    tag: String,
    acts: List<ToolAct>,
    modifier: Modifier = Modifier,
    words: String? = null,
    picture: Int? = null,
    role: PersonRole? = null,
) = Column(modifier.fillMaxWidth().padding(top = Space.s10, bottom = Space.s4)) {
    val colors = AppTheme.colors
    val said = listOfNotNull(name, role?.let { stringResource(it.word) }, tag, words)
    val heard = heardTogether(said)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = heard },
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        PersonCircle(name, picture = picture, size = PersonCircleSize.Small)
        Column(Modifier.weight(1f)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s6),
                verticalArrangement = Arrangement.spacedBy(Space.s2),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(name, style = AppTheme.text.label.copy(color = colors.text))
                if (role != null) RoleTag(role)
                Tag(tag)
            }
            if (words != null) {
                BasicText(
                    words,
                    style = AppTheme.text.field.copy(color = colors.text).inItsDirection(words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    // Each is 32 to see and 48 to press: the 8 over it and 8 of the 12 under it are its own.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s6)) { acts.forEach { ToolChip(it, tight = false) } }
}
