package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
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
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * A field for a short name of one line (the board's `.field`, as A4b draws it in a sheet): 48 high, a `pill` with a
 * `line` outline and no fill; while it is in use the outline is `accentInk` at 1.5. What is typed is `text`, the
 * [placeholder] `textMuted`.
 *
 * The [note] stands under it in `caption`, 6 below and 4 in from its sides (the board's `t-cap` under the field of
 * A4b): what the name may be, or, when the field is [refusing] the name typed, why it cannot be used. A screen
 * reader is then told the field is wrong, in the note's words, and hears a new note when it comes.
 *
 * The keyboard's own key is "done", and calls [onDone]. The caller keeps the name to its length: a key the caller
 * does not take changes nothing.
 */
@Composable
fun NameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    refusing: Boolean = false,
    onDone: () -> Unit = {},
    focusRequester: FocusRequester? = null,
) {
    IsWrittenOn()
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val field = focusRequester ?: remember { FocusRequester() }
    // As a field of plain words keeps its caret, with one difference: a name that is there when the field first
    // shows has the caret after it, so typing goes on from its end and not from its start.
    var held by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = held.copy(text = value)
    SideEffect { if (shown.selection != held.selection || shown.composition != held.composition) held = shown }
    var last by remember(value) { mutableStateOf(value) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s6)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Measure.field)
                .border(
                    width = if (focused) Border.strong else Border.hairline,
                    color = if (focused) colors.accentInk else colors.line,
                    shape = shape,
                )
                .padding(horizontal = Measure.fieldPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) BasicText(placeholder, style = AppTheme.text.field.copy(color = colors.textMuted))
            BasicTextField(
                value = shown,
                onValueChange = { typed ->
                    held = typed
                    val changed = last != typed.text
                    last = typed.text
                    if (changed) onValueChange(typed.text)
                },
                singleLine = true,
                textStyle = AppTheme.text.field.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accentInk),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(field)
                    .padding(vertical = Space.s8)
                    .semantics {
                        contentDescription = placeholder
                        if (note != null && refusing) error(note)
                    },
            )
        }
        if (note != null) {
            BasicText(
                note,
                style = AppTheme.text.caption.copy(color = colors.textMuted),
                modifier = Modifier
                    .padding(horizontal = Space.s4)
                    // A new reason is said when it comes, without moving the reader off the field.
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
