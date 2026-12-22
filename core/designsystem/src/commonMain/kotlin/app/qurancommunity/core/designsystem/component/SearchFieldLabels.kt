package app.qurancommunity.core.designsystem.component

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.icon.Icon
import app.qurancommunity.core.designsystem.tokens.Border
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space

/** The labels a [SearchField] speaks, from the caller's strings. */
data class SearchFieldLabels(val clear: String, val options: String? = null)

/**
 * The search field (design v8 §6): `searchField` high, `pill`, `surface` with a `lineStrong` border, an `accent`
 * border while focused. The search icon leads; the text is `body`, the [placeholder] `textFaint`; a clear button
 * appears when there is text, and the options icon when [onOptions] is given (القرآن, «خيارات البحث»).
 *
 * The design gives the active border as 1.5; the tokens have no 1.5, so it is `border.focus`, decided by the
 * owner (docs/design-requests.md §9).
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
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = LocalFocusManager.current
    val field = focusRequester ?: remember { FocusRequester() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.searchField)
            .background(colors.surface, shape)
            .border(
                width = if (focused) Border.focus else Border.hairline,
                color = if (focused) colors.accent else colors.lineStrong,
                shape = shape,
            )
            .padding(start = Space.s12, end = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Search, contentDescription = null, tint = colors.iconQuiet, size = Size.iconM)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) BasicText(placeholder, style = AppTheme.text.body.copy(color = colors.textFaint))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = AppTheme.text.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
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
                    .semantics { contentDescription = placeholder },
            )
        }
        if (value.isNotEmpty()) {
            val clear: () -> Unit = {
                onValueChange("")
                field.requestFocus() // clearing is for typing something else
            }
            IconButton(AppIcon.Close, labels.clear, clear, tint = colors.iconQuiet)
        }
        if (onOptions != null && labels.options != null) {
            // C1, C4: a short hairline sets the options apart from the field.
            Box(Modifier.width(Border.hairline).height(Size.iconL).background(colors.line))
            IconButton(AppIcon.SearchOptions, labels.options, onOptions)
        }
    }
}

/**
 * The search field as a way in (design v8 A1: «ابحث في القرآن» on الذكر): the same look as [SearchField], but a
 * button. Tapping it opens search in القرآن with the keyboard up.
 */
@Composable
fun SearchEntry(placeholder: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.searchField)
            .background(colors.surface, shape)
            .border(Border.hairline, colors.lineStrong, shape)
            .tappable(shape, Role.Button, onClick)
            .padding(horizontal = Space.s12),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Search, contentDescription = null, tint = colors.iconQuiet, size = Size.iconM)
        BasicText(placeholder, style = AppTheme.text.body.copy(color = colors.textFaint))
    }
}
