package app.albayt.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import app.albayt.core.designsystem.AppTheme

/**
 * The words of a field, whatever is drawn around them ([decoration]): [value] is the caller's, and the caret is the
 * field's own. It keeps its caret as a field of plain words does, with one difference: words that are there when the
 * field first shows have the caret after them, so typing goes on from their end and not from their start. A key the
 * caller does not take changes nothing.
 *
 * The page or the sheet around it is told that it is written on ([IsWrittenOn]).
 */
@Composable
internal fun WrittenWords(
    value: String,
    onValueChange: (String) -> Unit,
    interaction: MutableInteractionSource,
    keyboard: KeyboardOptions,
    onKey: KeyboardActions,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTheme.text.field,
    maxLines: Int = Int.MAX_VALUE,
    decoration: @Composable (words: @Composable () -> Unit) -> Unit = { it() },
) {
    IsWrittenOn()
    val colors = AppTheme.colors
    var held by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // Words that come from outside while the caret stood after the last of what was there (a name that was chosen
    // from a list) have it after their last too: whoever wrote goes on writing.
    val wasAtTheEnd = held.selection.collapsed && held.selection.end == held.text.length
    val shown = if (held.text != value && wasAtTheEnd) {
        held.copy(text = value, selection = TextRange(value.length))
    } else {
        held.copy(text = value)
    }
    SideEffect { if (shown.selection != held.selection || shown.composition != held.composition) held = shown }
    var last by remember(value) { mutableStateOf(value) }
    BasicTextField(
        value = shown,
        onValueChange = { typed ->
            held = typed
            val changed = last != typed.text
            last = typed.text
            if (changed) onValueChange(typed.text)
        },
        singleLine = maxLines == 1,
        maxLines = maxLines,
        textStyle = style.copy(color = colors.text).inItsDirection(value),
        cursorBrush = SolidColor(colors.accentInk),
        interactionSource = interaction,
        keyboardOptions = keyboard,
        keyboardActions = onKey,
        modifier = modifier,
        decorationBox = decoration,
    )
}
