package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.ChatLimits
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * Over the field while a message is answered (L4g): the box the answered message has in the list ([AnsweredBox]),
 * the field's width, with [title] («ردّ على يوسف») beside the picture of [name] and one line of the answered [words];
 * and beside it the ✕ that lets the answer go and keeps what was typed, 48 to touch, which a screen reader hears as
 * [cancel]. The box is heard when it comes.
 */
@Composable
fun ChatReplying(
    name: String,
    title: String,
    words: String,
    cancel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    picture: Int? = null,
) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Space.s4),
    verticalAlignment = Alignment.CenterVertically,
) {
    val heard = heardTogether(listOf(title, words))
    AnsweredBox(
        Answered(words, name, title, picture),
        Modifier.weight(1f),
        inside = Modifier.clearAndSetSemantics {
            contentDescription = heard
            liveRegion = LiveRegionMode.Polite
        },
    )
    Box(
        Modifier
            .size(Size.tapTarget)
            .semantics { contentDescription = cancel }
            .tappable(CircleShape, Role.Button, onCancel),
        Alignment.Center,
    ) { Icon(AppIcon.Close, contentDescription = null, tint = AppTheme.colors.textMuted, size = Size.icon) }
}

/**
 * Over the field while a name is written after «@» (L4h): the people it may be, as a short list. Rows of 48
 * (`measure.row`): the circle of 32, the whole name in `label`, and at the row's end the tag of one who runs the
 * live. As many rows as [ChatLimits.namesShown] are seen at once, and the rest scroll. A press puts the name into the
 * words; a screen reader hears each row as [ChatName.said] («اذكر أحمد»).
 *
 * On a short screen (under `size.shortHeightBelow` of height, a phone on its side) fewer than two rows would fit
 * between the page's bar and the keyboard: there it is one row of pills that scrolls sideways.
 */
@Composable
fun ChatNames(people: List<ChatName>, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    if (onAShortScreen()) {
        NamePills(people, onPick, modifier)
    } else {
        // A row grows with the text, and the list with its rows.
        val most = Measure.row * ChatLimits.namesShown * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(modifier.fillMaxWidth().heightIn(max = most).verticalScroll(rememberScrollState())) {
            people.forEach { person -> NameRow(person) { onPick(person.key) } }
        }
    }
}

/**
 * Whether the screen is short (under `size.shortHeightBelow` of height, a phone on its side): the chat then has the
 * width and lacks the height, and gives nothing a line of its own that can stand beside another.
 */
@Composable
internal fun onAShortScreen(): Boolean =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < Size.shortHeightBelow

@Composable
private fun NameRow(person: ChatName, onPick: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = Measure.row)
        .tappable(RoundedCornerShape(Radius.small), Role.Button, onPick)
        .clearAndSetSemantics { contentDescription = person.said }
        .padding(horizontal = Space.s4, vertical = Space.s4),
    horizontalArrangement = Arrangement.spacedBy(Space.s10),
    verticalAlignment = Alignment.CenterVertically,
) {
    PersonCircle(person.name, picture = person.picture, size = PersonCircleSize.Small)
    BasicText(
        person.name,
        style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        modifier = Modifier.weight(1f),
    )
    if (person.role != null) RoleTag(person.role)
}

/** The same people where a list has no room: each their circle and their name in a thin pill, 48 to touch. */
@Composable
private fun NamePills(people: List<ChatName>, onPick: (String) -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        people.forEach { person ->
            TouchTarget(
                Modifier
                    .tappable(shape, Role.Button, { onPick(person.key) })
                    .clearAndSetSemantics { contentDescription = person.said },
            ) {
                Row(
                    Modifier
                        .border(Border.hairline, colors.line, shape)
                        .padding(start = Space.s4, end = Space.s12, top = Space.s4, bottom = Space.s4),
                    horizontalArrangement = Arrangement.spacedBy(Space.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PersonCircle(person.name, picture = person.picture, size = PersonCircleSize.Small)
                    BasicText(person.name, style = AppTheme.text.label.copy(color = colors.text), maxLines = 1)
                }
            }
        }
    }
}
