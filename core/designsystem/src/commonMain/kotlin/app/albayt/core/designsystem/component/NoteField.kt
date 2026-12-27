package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * A field of several lines (the board's tall `.field`, as A5 draws «رسالتك»): radius `bar`, a `line` outline and no
 * fill, at least 132 high, 12 above and below its words and 14 at their sides; while it is in use the outline is
 * `accentInk` at 1.5. What is typed is `text` in `field`, from the field's top; the [placeholder] is `textMuted`. It
 * grows with what is typed, and a press anywhere in it puts the caret in it.
 *
 * Under it, 4 below and 4 in from its sides (the board's `t-cap` under the field of A5), in `caption`: at the start
 * the [note], which says why the field takes no more when it is [refusing]; at the end the [count] («٣٨ / ١٠٠٠»).
 * A screen reader is told a refusing field is wrong, in the note's words, and hears a new note when it comes; the
 * count is not announced as it changes.
 *
 * [oneLine], it is the lower field of one line of words that may wrap (O8's announcement line): at least 84 high,
 * and the keyboard's own key is "done", which calls [onDone].
 *
 * The caller keeps the words to their length: a key the caller does not take changes nothing.
 */
@Composable
fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    refusing: Boolean = false,
    count: String? = null,
    focusRequester: FocusRequester? = null,
    oneLine: Boolean = false,
    onDone: () -> Unit = {},
) {
    IsWrittenOn()
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.bar)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val field = focusRequester ?: remember { FocusRequester() }
    // As a field of plain words keeps its caret, with one difference: words that are there when the field first
    // shows have the caret after them, so typing goes on from their end and not from their start.
    var held by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = held.copy(text = value)
    SideEffect { if (shown.selection != held.selection || shown.composition != held.composition) held = shown }
    var last by remember(value) { mutableStateOf(value) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        BasicTextField(
            value = shown,
            onValueChange = { typed ->
                held = typed
                val changed = last != typed.text
                last = typed.text
                if (changed) onValueChange(typed.text)
            },
            textStyle = AppTheme.text.field.copy(color = colors.text),
            cursorBrush = SolidColor(colors.accentInk),
            interactionSource = interaction,
            keyboardOptions = if (oneLine) KeyboardOptions(imeAction = ImeAction.Done) else KeyboardOptions.Default,
            keyboardActions = if (oneLine) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (oneLine) BoardMeasure.lineField else BoardMeasure.tallField)
                .border(
                    width = if (focused) Border.strong else Border.hairline,
                    color = if (focused) colors.accentInk else colors.line,
                    shape = shape,
                )
                .focusRequester(field)
                .semantics {
                    contentDescription = placeholder
                    if (note != null && refusing) error(note)
                },
            decorationBox = { words ->
                Box(Modifier.padding(horizontal = Measure.fieldPadding, vertical = Space.s12)) {
                    Placeholder(placeholder.takeIf { value.isEmpty() })
                    words()
                }
            },
        )
        if (note != null || count != null) UnderTheField(note, count)
    }
}

/** The words that stand in the field while nothing is typed in it. */
@Composable
private fun Placeholder(words: String?) {
    if (words != null) BasicText(words, style = AppTheme.text.field.copy(color = AppTheme.colors.textMuted))
}

/** What the field may hold, or why it takes no more, and how much of it is written. */
@Composable
private fun UnderTheField(note: String?, count: String?) {
    val colors = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        BasicText(
            note.orEmpty(),
            style = AppTheme.text.caption.copy(color = colors.textMuted),
            // A new reason is said when it comes, without moving the reader off the field.
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (count != null) BasicText(count, style = AppTheme.text.caption.copy(color = colors.textMuted))
    }
}
