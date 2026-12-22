package app.qurancommunity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.icon.AppIcon
import app.qurancommunity.core.designsystem.icon.Icon
import app.qurancommunity.core.designsystem.tokens.Border
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space

/** A chip in a row of choices: its label, whether it is on, and what it does. */
data class ChipChoice(val label: String, val selected: Boolean, val onClick: () -> Unit)

/** A text link: «ابحث بالجذر». */
data class TextLink(val label: String, val onClick: () -> Unit)

/**
 * What smart search did (design v8 §6 SmartLine, SEARCH-ENGINE §3.2): one line on `accentTint` with the bulb icon
 * («لم نجد العبارة كما كتبتها، فعرضنا الآيات التي فيها الكلمتان معًا…»), then the chips for this step and the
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
                .background(colors.accentTint, RoundedCornerShape(Radius.l))
                .padding(Space.s16),
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            Icon(AppIcon.Reflect, null, colors.accent, Size.iconM)
            BasicText(text, style = AppTheme.text.bodyS.copy(color = colors.text), modifier = Modifier.weight(1f))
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
 * A row of the Quran index (C1): the number in a `surfaceSunk` circle, the name in `subhead`, the details in `meta`
 * («مكية ، ٧ آيات ، الصفحة ١»), and play on the end side. The same row lists juz and hizb.
 */
@Composable
fun IndexRow(
    number: String,
    title: String,
    details: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    play: VersePlay? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.settingsRowMin)
            .tappable(RoundedCornerShape(Radius.m), Role.Button, onClick)
            .padding(horizontal = Space.s4, vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .defaultMinSize(Size.avatar, Size.avatar)
                .background(colors.surfaceSunk, CircleShape)
                .padding(Space.s4)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            BasicText(number, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        }
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            BasicText(title, style = AppTheme.text.subhead.copy(color = colors.text))
            if (details != null) BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        if (play != null) {
            IconButton(AppIcon.Play, play.label, play.onClick, tint = colors.accent)
        } else {
            // A list that opens a page (الضياء's stations, A5) ends with the chevron.
            Icon(AppIcon.Forward, null, colors.iconQuiet, Size.iconM)
        }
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
            .heightIn(min = Size.rowMin)
            .tappable(RoundedCornerShape(Radius.m), Role.Button, onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (recent) AppIcon.Pending else AppIcon.Search, null, colors.iconQuiet, Size.iconM)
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

/**
 * A checkbox (the verse picker's results, B8): `iconM` square, `lineStrong` border off, `accent` with a check on. The
 * design draws none; this follows the Switch's colours (docs/design-requests.md §9). [label] is what it selects.
 */
@Composable
fun Checkbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Space.s4)
    TouchTarget(
        modifier
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { contentDescription = label },
    ) {
        Box(
            modifier = Modifier
                .size(Size.iconM)
                .background(if (checked) colors.accent else colors.surface, shape)
                .then(if (checked) Modifier else Modifier.border(Border.focus, colors.lineStrong, shape)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(AppIcon.Done, null, colors.onAccent, Size.iconS)
        }
    }
}

/**
 * An onboarding step (design v8 §6 OnboardingStep): the icon in a 64 `accentTint` circle, the title in `titleL`, the
 * body in `bodyS` `textMuted`, the progress dots (the active one 24 wide), «n من ٤», and the actions at the bottom
 * («تخطَّ» on steps 2 to 4, passed as [skip]).
 */
@Composable
fun OnboardingStep(
    icon: AppIcon,
    title: String,
    body: String,
    progress: OnboardingProgress,
    next: TextLink,
    modifier: Modifier = Modifier,
    skip: TextLink? = null,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s16),
    ) {
        Box(Modifier.size(Space.s40 + Space.s24).background(colors.accentTint, CircleShape), Alignment.Center) {
            Icon(icon, null, colors.accent, Size.iconL)
        }
        BasicText(
            title,
            style = AppTheme.text.titleL.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(body, style = AppTheme.text.bodyS.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PagerDots(progress.count, progress.current, dotWidth = Space.s24)
            BasicText(progress.label, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        Button(next.label, next.onClick, Modifier.fillMaxWidth())
        if (skip != null) Button(skip.label, skip.onClick, Modifier.fillMaxWidth(), kind = ButtonKind.Text)
    }
}

/** Where onboarding is: [current] of [count] (0-based), said as [label] («٢ من ٤»). */
data class OnboardingProgress(val current: Int, val count: Int, val label: String)

/**
 * A video in الفيديوهات (design v8 §6 VideoRow): the [thumbnail] (`thumbW × thumbH`, radius `s`, drawn by the caller
 * from the network) with its duration on `inverse`, the title in `subhead` and the type in `meta`.
 */
@Composable
fun VideoRow(
    title: String,
    type: String,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: @Composable () -> Unit = {},
) {
    val colors = AppTheme.colors
    val thumbShape = RoundedCornerShape(Radius.s)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tappable(RoundedCornerShape(Radius.m), Role.Button, onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(Size.thumbW).heightIn(min = Size.thumbH).background(colors.surfaceSunk, thumbShape),
            contentAlignment = Alignment.BottomEnd,
        ) {
            thumbnail()
            BasicText(
                duration,
                style = AppTheme.text.caption.copy(color = colors.onInverse),
                modifier = Modifier
                    .padding(Space.s4)
                    .background(colors.inverse, RoundedCornerShape(Space.s4))
                    .padding(horizontal = Space.s4),
            )
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = AppTheme.text.subhead.copy(color = colors.text), maxLines = 2)
            BasicText(type, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
    }
}
