package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * A row of the moderators' hub (design v8 §6 AdminRow, H1): the title in `subhead`, the description in `meta`, the
 * permission it needs in `caption` `textFaint`, an optional waiting count, and the chevron.
 */
@Composable
fun AdminRow(
    title: String,
    description: String,
    permission: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.settingsRowMin)
            .tappable(RoundedCornerShape(Radius.m), Role.Button, onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Space.s4, vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = AppTheme.text.subhead.copy(color = colors.text))
            BasicText(description, style = AppTheme.text.meta.copy(color = colors.textMuted))
            BasicText(permission, style = AppTheme.text.caption.copy(color = colors.textFaint))
        }
        if (count != null) Tag(count)
        Icon(AppIcon.Forward, null, colors.iconQuiet, Size.iconM)
    }
}

/** The review card's labels: «اقبل», «ارفض», «افتح سجل الكاتب». */
data class QueueActions(
    val accept: TextLink,
    val reject: TextLink,
    val authorLog: TextLink,
)

/**
 * A post waiting for review (design v8 §6 QueueCard, H2): the who-line with type, time and trust («ثقة: لا»), the
 * post as members would see it ([post]), then «اقبل» (primary), «ارفض» (secondary, `danger` text) and the link to
 * the author's log.
 */
@Composable
fun QueueCard(
    author: Author,
    meta: String,
    actions: QueueActions,
    modifier: Modifier = Modifier,
    post: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth()) {
        WhoLine(author, meta)
        post()
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            Button(actions.accept.label, actions.accept.onClick, Modifier.weight(1f))
            Button(actions.reject.label, actions.reject.onClick, Modifier.weight(1f), kind = ButtonKind.Danger)
        }
        Button(actions.authorLog.label, actions.authorLog.onClick, kind = ButtonKind.Text)
    }
}

/**
 * Chips that can each be on or off (the ReasonSheet's reasons, H2; «استبعد» in the advanced search sheet). Unlike
 * [FilterChips], several can be on.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiChips(choices: List<ChipChoice>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        choices.forEach { Chip(it.label, it.selected, it.onClick) }
    }
}

/**
 * A labelled text field (design v8 §6 FormField): the [label] in `meta` over a field on `surface` with a
 * `lineStrong` border (`accent` while focused), radius `m`, 44 high, or at least 72 when [multiLine].
 */
@Composable
fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    multiLine: Boolean = false,
    placeholder: String? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.m)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        BasicText(label, style = AppTheme.text.meta.copy(color = colors.textMuted))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (multiLine) Size.button + Size.chip - Space.s4 else Size.button)
                .background(colors.surface, shape)
                .border(Border.hairline, colors.lineStrong, shape)
                .padding(horizontal = Space.s12, vertical = Space.s8),
            contentAlignment = if (multiLine) Alignment.TopStart else Alignment.CenterStart,
        ) {
            if (value.isEmpty() && placeholder != null) {
                BasicText(placeholder, style = AppTheme.text.body.copy(color = colors.textFaint))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = !multiLine,
                textStyle = AppTheme.text.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
    }
}

/** What a stepper says: «أنقص» and «زد», and the value («٥»). */
data class StepperLabels(val decrease: String, val increase: String)

/**
 * − value + for point values (design v8 §6 Stepper, H8): two 32 circles with a `lineStrong` border and the value
 * between them. Each circle sits in a 48 target.
 */
@Composable
fun Stepper(
    label: String,
    value: String,
    labels: StepperLabels,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Size.rowMin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
        StepButton(AppIcon.Remove, labels.decrease, onDecrease)
        BasicText(
            value,
            style = AppTheme.text.subhead.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.defaultMinSize(minWidth = Size.touchMin).semantics { stateDescription = value },
        )
        StepButton(AppIcon.Add, labels.increase, onIncrease)
    }
}

@Composable
private fun StepButton(icon: AppIcon, label: String, onClick: () -> Unit) {
    TouchTarget(Modifier.tappable(CircleShape, Role.Button, onClick)) {
        Box(
            Modifier
                .defaultMinSize(Size.avatar, Size.avatar)
                .border(Border.hairline, AppTheme.colors.lineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, AppTheme.colors.text, Size.iconS)
        }
    }
}

/** A day in the day picker: its letter («ح») and its spoken name («الأحد»). */
data class Day(val letter: String, val name: String)

/**
 * Seven 32 circles for the days of a weekly live (design v8 §6 DayPicker, H4): selected days in `accent` with
 * `onAccent`, others with a `lineStrong` border. Several can be on; each is a 48 target, so on a narrow phone
 * (seven targets need 336 dp) the days wrap to a second line rather than shrink.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayPicker(days: List<Day>, selected: Set<Int>, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEachIndexed { index, day ->
            val on = index in selected
            TouchTarget(
                Modifier
                    .selectable(selected = on, role = Role.Checkbox, onClick = { onToggle(index) })
                    .semantics { contentDescription = day.name },
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(Size.avatar, Size.avatar)
                        .background(if (on) colors.accent else colors.surface, CircleShape)
                        .then(if (on) Modifier else Modifier.border(Border.hairline, colors.lineStrong, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        day.letter,
                        style = AppTheme.text.label.copy(color = if (on) colors.onAccent else colors.text),
                    )
                }
            }
        }
    }
}

/** One action in a menu sheet: its icon, its label, and whether it removes or punishes ([danger]). */
data class MenuAction(val icon: AppIcon, val label: String, val onClick: () -> Unit, val danger: Boolean = false)

/**
 * A sheet's list of actions: the ⋯ menu on a post («أبلغ») and the one-tap moderation menu on a live comment
 * (ثبّت، علّم كسؤال، احذف، اكتم ١٠ د; design v8 §6 LiveComment, H5). Destructive actions are in `danger`.
 */
@Composable
fun ActionMenu(actions: List<MenuAction>, modifier: Modifier = Modifier, title: String? = null) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            BasicText(
                title,
                style = AppTheme.text.subhead.copy(color = colors.text),
                modifier = Modifier.padding(bottom = Space.s8).semantics { heading() },
            )
        }
        actions.forEach { action ->
            val tint = if (action.danger) colors.danger else colors.text
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Size.rowMin)
                    .tappable(RoundedCornerShape(Radius.m), Role.Button, action.onClick)
                    .padding(horizontal = Space.s4),
                horizontalArrangement = Arrangement.spacedBy(Space.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(action.icon, null, tint, Size.iconM)
                BasicText(action.label, style = AppTheme.text.body.copy(color = tint))
            }
        }
    }
}

/**
 * A titled group in a sheet or form (the advanced search sheet's الكلمات، صيغ الكلمة، أين، استبعد، طابق التشكيل; C7):
 * the [title] in `subhead`, then the content.
 */
@Composable
fun FormSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/**
 * «السابقة» and «التالية» at the end of a station or a step (A6): the next one is primary; the previous one is
 * secondary, and faded where there is none.
 */
@Composable
fun StepNav(previous: TextLink, next: TextLink, modifier: Modifier = Modifier, hasPrevious: Boolean = true) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Button(previous.label, previous.onClick, kind = ButtonKind.Secondary, enabled = hasPrevious)
        Button(next.label, next.onClick)
    }
}
