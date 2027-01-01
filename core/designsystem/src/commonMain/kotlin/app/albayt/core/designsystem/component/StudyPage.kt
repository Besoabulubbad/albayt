package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The question a study asks (the board's `.qst` in Q9): [label] in `caption` over the person's own [question] in
 * `body`, 20 from the sides, and at the line's end the pencil that changes it, in `textMuted`, heard as [change].
 */
@Composable
fun StudyQuestion(
    label: String,
    question: String,
    change: TextLink,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Column(
        modifier.fillMaxWidth().padding(start = Space.s20, end = Space.s20, bottom = Space.s10),
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        BasicText(label, style = AppTheme.text.caption.copy(color = colors.textMuted))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            BasicText(question, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
            IconButton(
                icon = AppIcon.Question,
                label = change.label,
                onClick = change.onClick,
                modifier = Modifier.takingRoom(Size.icon),
                tint = colors.textMuted,
                size = Size.iconMedium,
            )
        }
    }
}

/**
 * The heading of a section of a study's ayahs (the board's `.sec.sh6` in Q9b): its [name] in `subhead`, [count] after
 * it in `label`, muted, and at the line's end its own ⋮, which the ayahs that stand in no section do not have.
 */
@Composable
fun StudySectionHeader(name: String, count: String, modifier: Modifier = Modifier, menu: TextLink? = null) {
    val colors = AppTheme.colors
    Row(
        modifier.fillMaxWidth().padding(start = Space.s20, end = Space.screenGutter, top = Space.s8, bottom = Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            Modifier.weight(1f).semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
        ) {
            BasicText(
                name,
                style = AppTheme.text.subhead.copy(color = colors.text),
                modifier = Modifier.alignByBaseline(),
            )
            BasicText(
                count,
                style = AppTheme.text.label.copy(color = colors.textMuted),
                modifier = Modifier.alignByBaseline(),
            )
        }
        if (menu != null) {
            IconButton(
                icon = AppIcon.Menu,
                label = menu.label,
                onClick = menu.onClick,
                modifier = Modifier.takingRoom(BoardMeasure.rowButton),
                tint = colors.textMuted,
                size = Size.iconMedium,
            )
        }
    }
}

/**
 * What a person concluded (the board's `.card.fnd` in Q9c): on `surface`, its own icon in `textMuted`, the [words] in
 * `body`, whole, and 4 under them in `meta` what it rests on, its day, and how often it was reworded ([about]). It is
 * never drawn like the Quran's text. A press opens it.
 */
@Composable
fun FindingCard(words: String, about: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth(), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            Icon(AppIcon.Finding, contentDescription = null, tint = colors.textMuted, size = Size.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                BasicText(words, style = AppTheme.text.body.copy(color = colors.text))
                BasicText(about, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
        }
    }
}

/**
 * The line under a finding's field (Q9d): when it was written and last changed ([written]) in `meta`, and at the line's
 * end, with its icon, the way to the wordings it had ([earlier]), once it had any: a target of 48. Where the two do not
 * stand on one line, as with large text, the second stands under the first.
 */
@Composable
fun WrittenLine(written: String, modifier: Modifier = Modifier, earlier: TextLink? = null) {
    val colors = AppTheme.colors
    FlowRow(
        modifier.fillMaxWidth().padding(horizontal = Space.s20),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            written,
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.padding(vertical = Space.s4),
        )
        if (earlier != null) {
            Row(
                Modifier
                    .heightIn(min = Size.tapTarget)
                    .tappable(RoundedCornerShape(Radius.inner), Role.Button, earlier.onClick),
                horizontalArrangement = Arrangement.spacedBy(Space.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcon.Wordings, contentDescription = null, tint = colors.text, size = Size.iconMini)
                BasicText(earlier.label, style = AppTheme.text.label.copy(color = colors.text))
            }
        }
    }
}

/**
 * A thing that is known, and what it is (the board's `.row.kv6` in C4): [label] in `label` at the start, [value] in
 * `subhead` at the end, heard as one. A value that does not stand beside its label goes under it.
 */
@Composable
fun KnownRow(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    FlowRow(
        modifier
            .fillMaxWidth()
            .heightIn(min = Size.tapTarget)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.s8)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, style = AppTheme.text.label.copy(color = colors.text))
        BasicText(value, style = AppTheme.text.subhead.copy(color = colors.text))
    }
}
