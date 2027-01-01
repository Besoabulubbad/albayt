package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The labels a [SearchField] speaks, from the caller's strings. [name] is the field's own, where a page has several
 * with one placeholder; with none, the placeholder names it.
 */
data class SearchFieldLabels(val clear: String, val options: String? = null, val name: String? = null)

/**
 * The search field (the board's `.field`): 48 high, a `pill` with a `line` outline and no fill; while it is in use
 * the outline is `accentInk` at 1.5. The search icon leads; what is typed is `text`, the [placeholder] `textMuted`;
 * a clear button appears when there is text, and the options icon when [onOptions] is given. The placeholder keeps
 * to one line and is cut with an ellipsis where the field is too narrow for it.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    labels: SearchFieldLabels,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    onOptions: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    IsWrittenOn()
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = LocalFocusManager.current
    val field = focusRequester ?: remember { FocusRequester() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.field)
            .border(
                width = if (focused) Border.strong else Border.hairline,
                color = if (focused) colors.accentInk else colors.line,
                shape = shape,
            )
            .padding(start = Measure.fieldPadding, end = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Search, contentDescription = null, tint = colors.textMuted, size = Size.icon)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            // The field says its name, which is these words unless it has one of its own.
            if (value.isEmpty()) FieldHint(placeholder, Modifier.clearAndSetSemantics { })
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = AppTheme.text.field.copy(color = colors.text).inItsDirection(value),
                cursorBrush = SolidColor(colors.accentInk),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focus.clearFocus() // the keyboard makes room for the results
                        onSearch?.invoke()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(field)
                    .padding(vertical = Space.s8)
                    .semantics { contentDescription = labels.name ?: placeholder },
            )
        }
        if (value.isNotEmpty()) {
            val clear: () -> Unit = {
                onValueChange("")
                field.requestFocus() // clearing is for typing something else
            }
            IconButton(AppIcon.Close, labels.clear, clear, tint = colors.textMuted)
        }
        if (onOptions != null && labels.options != null) {
            // A short hairline sets the options apart from the field.
            Box(Modifier.width(Border.hairline).height(Size.iconLarge).background(colors.lineSoft))
            IconButton(AppIcon.SearchOptions, labels.options, onOptions)
        }
    }
}

/**
 * The search field as a way in: the same look as [SearchField], but a button. Tapping it opens search with the
 * keyboard up.
 */
@Composable
fun SearchEntry(placeholder: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.field)
            .border(Border.hairline, colors.line, shape)
            .tappable(shape, Role.Button, onClick)
            .padding(horizontal = Measure.fieldPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Search, contentDescription = null, tint = colors.textMuted, size = Size.icon)
        FieldHint(placeholder, Modifier.weight(1f))
    }
}

/** A field's hint: in `field` and `textMuted`, on one line, cut with an ellipsis (design answers, "Sizes"). */
@Composable
private fun FieldHint(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.field.copy(color = AppTheme.colors.textMuted),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
