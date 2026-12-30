package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * What a message is written in (the board's `.cmp`; L4a, L3j, S5), at the foot of a chat: [start], what the page has
 * beside it (the hand, a microphone); the field, 44 high; and the round button of 44 that sends, in `accent`.
 *
 * - **It grows with what is typed,** to five lines, and to three from large text (150%); after that it scrolls. What
 *   stands beside it stays at its foot.
 * - **It sends** by the button and by the keyboard's own key. With no [onSend] there is nothing to send, or it cannot
 *   be: the button is off, and what is typed stays.
 * - **Under it,** in `caption`: at the start a [note] («أغلق القارئ المحادثة»), which a screen reader hears when it
 *   comes; at the end the [count], once there is one («٢٨٠ / ٣٠٠»), which it does not.
 *
 * - **Over it** stands what the page puts there ([above]): the message that is answered ([ChatReplying]), the people
 *   whose name is being written ([ChatNames]).
 * - **It takes the focus** when [focus] becomes another thing that is not nothing (a message chosen to be answered):
 *   whoever chose it goes on writing, and need not press the field first.
 *
 * The caller keeps the words to their length and to one paragraph. With [onPress] nothing is typed in it: a press on it
 * opens what must come first (a visitor's way in).
 */
@Composable
fun ChatField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    send: String,
    onSend: (() -> Unit)?,
    modifier: Modifier = Modifier,
    note: String? = null,
    count: String? = null,
    onPress: (() -> Unit)? = null,
    start: (@Composable () -> Unit)? = null,
    above: (@Composable () -> Unit)? = null,
    focus: Any? = null,
) = ChatFoot(modifier) {
    above?.invoke()
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.Bottom) {
        start?.invoke()
        if (onPress != null) {
            Pressed(placeholder, onPress, Modifier.weight(1f))
        } else {
            Written(value, onValueChange, placeholder, onSend, focus, Modifier.weight(1f))
        }
        SendButton(send, onSend)
    }
    if (note != null || count != null) UnderTheField(note, count)
}

/**
 * Over the field while a message is answered (ours; the board draws none): a thin line, [title] («ردّ على سارة») in
 * `captionStrong` and one line of the answered [words] in `caption`, and at the end the ✕ that lets it go, 48 to
 * touch, which a screen reader hears as [cancel]. It is heard when it comes.
 */
@Composable
fun ChatReplying(title: String, words: String, cancel: String, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val text = AppTheme.text
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.fillMaxHeight().padding(vertical = Space.s6).width(Border.strong).background(colors.line))
        Column(
            Modifier.weight(1f).clearAndSetSemantics {
                contentDescription = title + META_SEPARATOR + words
                liveRegion = LiveRegionMode.Polite
            },
        ) {
            BasicText(
                title,
                style = text.captionStrong.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                words,
                style = text.caption.copy(color = colors.textMuted).inItsDirection(words),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier
                .size(Size.tapTarget)
                .semantics { contentDescription = cancel }
                .tappable(CircleShape, Role.Button, onCancel),
            Alignment.Center,
        ) { Icon(AppIcon.Close, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall) }
    }
}

/**
 * Over the field while a name is written after «@» (ours): the people it may be, in a row that scrolls, each their
 * circle of 32 and their name in `label` inside a thin pill, 48 to touch. A press puts the name into the words.
 */
@Composable
fun ChatNames(people: List<ChatName>, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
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

/**
 * What stands in the field's place for a person who may not write (L6c: «أوقف المشرف الكتابة لك حتى نهاية البث»): one
 * line in `meta`, which a screen reader hears when it comes.
 */
@Composable
fun ChatFieldGone(text: String, modifier: Modifier = Modifier) = ChatFoot(modifier) {
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s12)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** The foot of a chat, parted from its messages by a hairline. */
@Composable
private fun ChatFoot(modifier: Modifier, content: @Composable () -> Unit) =
    Column(modifier.fillMaxWidth().background(AppTheme.colors.bg)) {
        Divider()
        Column(
            Modifier.fillMaxWidth().padding(start = Space.s12, end = Space.s12, top = Space.s8, bottom = Space.s12),
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) { content() }
    }

/** The field as it looks with nothing typed in it, and a button. */
@Composable
private fun Pressed(placeholder: String, onPress: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Measure.button / 2)
    TouchTarget(modifier.tappable(shape, Role.Button, onPress)) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Measure.button)
                .border(Border.hairline, colors.line, shape)
                .padding(horizontal = Measure.fieldPadding, vertical = Space.s10),
            contentAlignment = Alignment.CenterStart,
        ) { BasicText(placeholder, style = AppTheme.text.field.copy(color = colors.textMuted), maxLines = 1) }
    }
}

@Composable
private fun Written(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSend: (() -> Unit)?,
    focus: Any?,
    modifier: Modifier,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val toIt = remember { FocusRequester() }
    // What it was when the field came is nothing new: a page that is come back to does not raise the keyboard.
    var known by remember { mutableStateOf(focus) }
    LaunchedEffect(focus) {
        if (focus != null && focus != known) toIt.requestFocus()
        known = focus
    }
    val focused by interaction.collectIsFocusedAsState()
    val style = AppTheme.text.field
    // As tall as what stands beside it can be touched: so that they share their middle while it is one line.
    Box(modifier.heightIn(min = Size.tapTarget), contentAlignment = Alignment.Center) {
        WrittenWords(
            value = value,
            onValueChange = onValueChange,
            interaction = interaction,
            keyboard = KeyboardOptions(imeAction = ImeAction.Send),
            onKey = KeyboardActions(onSend = { onSend?.invoke() }),
            style = style.inItsDirection(value),
            maxLines = if (LocalDensity.current.fontScale >= TextScales.large) FEWER_LINES else LINES,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Measure.button)
                .focusRequester(toIt)
                .border(
                    width = if (focused) Border.strong else Border.hairline,
                    color = if (focused) colors.accentInk else colors.line,
                    // A pill while it is one line, and as round when it is more.
                    shape = RoundedCornerShape(Measure.button / 2),
                )
                .onPreviewKeyEvent { event ->
                    // The key of a keyboard of its own sends as the phone's does: a message is one paragraph.
                    val sends = event.key == Key.Enter || event.key == Key.NumPadEnter
                    if (sends && event.type == KeyEventType.KeyDown) onSend?.invoke()
                    sends
                }
                .semantics { contentDescription = placeholder },
            decoration = { words ->
                Box(
                    Modifier.padding(horizontal = Measure.fieldPadding, vertical = Space.s10),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        BasicText(placeholder, style = style.copy(color = colors.textMuted), maxLines = 1)
                    }
                    words()
                }
            },
        )
    }
}

@Composable
private fun SendButton(label: String, onSend: (() -> Unit)?) {
    val colors = AppTheme.colors
    val (fill, ink) = if (onSend != null) colors.accent to colors.onAccent else colors.surface to colors.textMuted
    val press = if (onSend != null) {
        Modifier.semantics { contentDescription = label }
            .tappable(CircleShape, Role.Button, onSend, ink = colors.onAccent)
    } else {
        Modifier.semantics {
            contentDescription = label
            role = Role.Button
            disabled()
        }
    }
    TouchTarget(press) {
        Box(
            Modifier.size(Measure.button).background(fill, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(AppIcon.Send, contentDescription = null, tint = ink, size = Size.iconMedium) }
    }
}

private const val LINES = 5
private const val FEWER_LINES = 3
