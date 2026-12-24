package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** A chip in a row of choices: its label, whether it is on, and what it does. */
data class ChipChoice(val label: String, val selected: Boolean, val onClick: () -> Unit)

/** A text link: «ابحث بالجذر». */
data class TextLink(val label: String, val onClick: () -> Unit)

/**
 * What smart search did (design v8 SmartLine; docs/specs/search-rules.md §5): one line on `accentTint` with the bulb
 * icon («لم نجد العبارة كما كتبتها، فعرضنا الآيات التي فيها الكلمتان معًا…»), then the chips for this step and the
 * narrower one («كل الصيغ ٤٢»، «كما كتبتها ٦») and the link to the next wider step. Never for a plain step-1 result.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartLine(text: String, steps: List<ChipChoice>, modifier: Modifier = Modifier, wider: TextLink? = null) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.accentTint, RoundedCornerShape(Radius.card))
                .padding(Space.s16),
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            Icon(AppIcon.Reflect, null, colors.accentInk, Size.icon)
            BasicText(text, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
        }
        if (steps.isNotEmpty() || wider != null) StepChips(steps, wider)
    }
}

/**
 * The step chips under the results header (C4: «كما كتبتها ٢»، «الكلمتان معًا ٤»), with the wider link on the end
 * side.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepChips(steps: List<ChipChoice>, wider: TextLink? = null, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEach { Chip(it.label, it.selected, it.onClick) }
        if (wider != null) {
            Spacer(Modifier.weight(1f))
            Button(wider.label, wider.onClick, kind = ButtonKind.Text)
        }
    }
}

/** The line above search results: the count («آيتان»، «١٢ موضعًا في ١٢ آية») and a note («تتحدّث وأنت تكتب»). */
@Composable
fun ResultsHeader(count: String, modifier: Modifier = Modifier, note: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            count,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (note != null) BasicText(note, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/**
 * A search suggestion (design v8 §6): the icon (`clock` for a recent search, kept on the device only), the phrase in
 * `subhead`, the count in `meta` («٨٩ آية»).
 */
@Composable
fun SuggestionRow(
    phrase: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
    recent: Boolean = false,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .tappable(RoundedCornerShape(Radius.inner), Role.Button, onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (recent) AppIcon.Pending else AppIcon.Search, null, colors.textMuted, Size.icon)
        BasicText(
            phrase,
            style = AppTheme.text.subhead.copy(color = colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count != null) BasicText(count, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}
