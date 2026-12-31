package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardTimes
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import kotlinx.coroutines.delay

// The live's pieces that ذِكر shows (design v10 W2, W2b, W2c, W2d, S0, E3): the live's card, the card of the live
// to come with its «ذكّرني», the line a warning is said in, the reciter's own line, and the shapes that stand while
// the schedule is on its way. Each shows what it is given and decides nothing: which live is on air, who may enter
// and what a press does are the caller's, and the service's behind it.

/** One of a card's buttons: its words, what a press does, and the icon before the words where the board has one. */
@Immutable
class LiveAct(val label: String, val onClick: () -> Unit, val icon: AppIcon? = null)

/**
 * The live's card (the board's `.lcard`; W2, W2c, W2d): a `surface` card of radius `card`, 12 inside.
 *
 * - **Its head** is one line: [reciter] in `meta` at the start («القارئ: …»; null for a reciter who has chosen no
 *   name, and the place is then empty), and at the end how many listen, [listeners] in `label` after the icon of
 *   people. A screen reader hears the count as [listenersSaid], which says what the number counts.
 * - **[title]** in `subhead`, 8 under the head, then [line] in `meta`: what was announced (W2), or what is heard now
 *   (W2d). [lineOnAir], the four bars of a sound stand after the line, as W2d draws them: something is heard.
 *   [lineRoom] is every other line that may take its place while the card stands: the card keeps the room of the
 *   tallest, so that its buttons do not move under a finger that has just pressed one.
 * - **Under a hairline, its ways in:** [listen] as an outlined button that keeps its own width, with its icon, and
 *   [join] as the card's main button, which takes the rest (W2's «استمع» and «ادخل البث»; W2d's «أوقف» and «افتح
 *   البث»). From mid text (130%) the two stand one over the other, each as wide as the card.
 * - **With no way in,** [note] stands in the buttons' place, in `meta`: a card never draws a button that leads
 *   nowhere. With neither, the card ends at its line, and the hairline is not drawn. With one way in and another
 *   that is not there yet, [note] stands under the button, 8 from it, and says so. Under the two of them it is why
 *   what a press asked for did not come, and with [noteIsNews] a screen reader says it by itself when it comes.
 * - **A screen reader** hears the head, the title and the line as one thing, and the buttons apart.
 */
@Composable
fun LiveCard(
    reciter: String?,
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    lineOnAir: Boolean = false,
    lineRoom: List<String> = emptyList(),
    listeners: String? = null,
    listenersSaid: String? = null,
    listen: LiveAct? = null,
    join: LiveAct? = null,
    note: String? = null,
    noteIsNews: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding),
    ) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
            LiveCardHead(reciter, listeners, listenersSaid)
            BasicText(
                title,
                style = AppTheme.text.subhead.copy(color = colors.text),
                modifier = Modifier.padding(top = Space.s8, bottom = Space.s2),
            )
            if (line != null || lineRoom.isNotEmpty()) {
                Box {
                    // Measured and not drawn: the room of the tallest is the line's.
                    lineRoom.forEach { CardLine(it, onAir = true, Modifier.alpha(0f).clearAndSetSemantics {}) }
                    if (line != null) CardLine(line, onAir = lineOnAir)
                }
            }
        }
        if (listen != null || join != null || note != null) Divider(Modifier.padding(vertical = Space.s10))
        val acts = listen != null || join != null
        if (acts) LiveCardActs(listen, join)
        if (note != null) {
            BasicText(
                note,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                // Under a button, the line keeps the room two of the card's buttons keep from each other.
                modifier = (if (acts) Modifier.padding(top = Space.s8) else Modifier)
                    .semantics { if (noteIsNews) liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** The card's head: who recites, and at its end how many listen. */
@Composable
private fun LiveCardHead(reciter: String?, listeners: String?, listenersSaid: String?) {
    val colors = AppTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            reciter.orEmpty(),
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.weight(1f),
        )
        if (listeners != null) {
            Icon(AppIcon.Listeners, contentDescription = null, tint = colors.text, size = Size.iconSmall)
            BasicText(
                listeners,
                style = AppTheme.text.label.copy(color = colors.text),
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(listenersSaid ?: listeners) },
            )
        }
    }
}

/** The line under a live's title, with the four bars of a sound after it while something is heard. */
@Composable
private fun CardLine(line: String, onAir: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            line,
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onAir) OnAirBars()
    }
}

/** The card's two buttons: side by side, the outlined one at its own width; one over the other from mid text. */
@Composable
private fun LiveCardActs(listen: LiveAct?, join: LiveAct?) {
    val stacked = LocalDensity.current.fontScale >= TextScales.mid
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            if (join != null) Button(join.label, join.onClick, Modifier.fillMaxWidth(), icon = join.icon)
            if (listen != null) {
                Button(listen.label, listen.onClick, Modifier.fillMaxWidth(), ButtonKind.Secondary, listen.icon)
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            if (listen != null) Button(listen.label, listen.onClick, kind = ButtonKind.Secondary, icon = listen.icon)
            if (join != null) Button(join.label, join.onClick, Modifier.weight(1f), icon = join.icon)
        }
    }
}

/**
 * A button that holds a choice (the card of the live to come, W2b's «ذكّرني»): a pill as wide as its place, 44
 * visible and 48 to touch.
 *
 * - **Off:** the outlined button (`.btn2`), [icon] before [label].
 * - **On:** a `text` fill with `bg` words and a check before them, as the board draws what is chosen (a chip that
 *   is on, the hand that is raised): being on never rests on colour alone. [label] is then the words that say it is
 *   on, and [undoes] tells a screen reader what a press does («ألغِ التذكير»).
 * - **Busy** ([enabled] off): the disabled look, and a press does nothing; a screen reader is told it cannot be
 *   used now.
 */
@Composable
fun ChoiceButton(
    label: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    undoes: String? = null,
    enabled: Boolean = true,
) {
    if (!on || !enabled) {
        Button(label, onClick, modifier.fillMaxWidth(), ButtonKind.Secondary, icon, enabled)
        return
    }
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Measure.button)
                .background(colors.text, shape)
                .tappable(shape, Role.Button, onClick, ink = colors.bg, does = undoes)
                .padding(horizontal = Measure.buttonPadding, vertical = Space.s8),
            horizontalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.Done, contentDescription = null, tint = colors.bg, size = Size.iconSmall)
            BasicText(label, style = AppTheme.text.button.copy(color = colors.bg, textAlign = TextAlign.Center))
        }
    }
}

/**
 * The card of a live that is to come (the board's W2b, «البث القادم»): a `surface` card with [title] in `subhead`,
 * [line] in `meta` (when, how long from now, and who recites), and 10 under them whatever the caller puts in
 * [action]: the choice «ذكّرني» ([ChoiceButton]). A screen reader hears the title as a heading, then the line.
 */
@Composable
fun ComingLiveCard(
    title: String,
    line: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding),
    ) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
        if (action != null) {
            Spacer(Modifier.height(Space.s10))
            action()
        }
    }
}

/**
 * Grey blocks in the shape of ذِكر's live part while the schedule is on its way (design answers §24): a block where
 * the section's title comes, then a card with three blocks for its lines. They stand still, and a screen reader is
 * given nothing of them. The caller shows them only once the wait has lasted ([rememberLoadingBlocksShown]).
 */
@Composable
fun LiveBlocks(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        LoadingBlock(Modifier.padding(horizontal = Space.s20, vertical = Space.s12).fillMaxWidth(BLOCK_TITLE))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.screenGutter)
                .background(AppTheme.colors.surface, RoundedCornerShape(Radius.card))
                .padding(Space.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Space.s10),
        ) {
            LoadingBlock(Modifier.fillMaxWidth(BLOCK_HEAD))
            LoadingBlock(Modifier.fillMaxWidth(BLOCK_NAME))
            LoadingBlock(Modifier.fillMaxWidth(BLOCK_LINE))
        }
    }
}

/**
 * A warning in a line (the board's `.warnl`; L6b's «انقطع اتصال القارئ ، ننتظر عودته», M8): an `accentTint` fill of
 * radius `option`, 10 above and below and 12 at its sides, the warning's mark and [text] in `label`, both in
 * `onAccentTint`. It is words only and offers nothing to press. Like a card, the caller gives it its sides.
 */
@Composable
fun WarningLine(text: String, modifier: Modifier = Modifier, icon: AppIcon = AppIcon.Warning) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.accentTint, RoundedCornerShape(Radius.option))
            .padding(horizontal = Space.s12, vertical = Space.s10),
        horizontalArrangement = Arrangement.spacedBy(Space.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.onAccentTint, size = Size.icon)
        BasicText(text, style = AppTheme.text.label.copy(color = colors.onAccentTint), modifier = Modifier.weight(1f))
    }
}

/**
 * A warning that lasts and has its own way out (the board's T7, on the same `.warnl`): the mark at the top, [title]
 * in `label` over [text] in `meta`, both in `onAccentTint`, and 8 under them one filled chip, [action] («افتح
 * الإعدادات»). It stands on the page for as long as its cause does and goes by itself; it is never a sheet.
 */
@Composable
fun WarningNote(
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon = AppIcon.Warning,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.accentTint, RoundedCornerShape(Radius.option))
            .padding(horizontal = Space.s12, vertical = Space.s10),
        horizontalArrangement = Arrangement.spacedBy(Space.s10),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = colors.onAccentTint, size = Size.icon)
        Column(Modifier.weight(1f)) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                BasicText(title, style = AppTheme.text.label.copy(color = colors.onAccentTint))
                BasicText(text, style = AppTheme.text.meta.copy(color = colors.onAccentTint))
            }
            Chip(
                action,
                selected = true,
                onClick = onAction,
                modifier = Modifier.padding(top = Space.s2),
                action = true,
            )
        }
    }
}

/**
 * The line only a reciter has on ذِكر (the board's `.strip`; S0): an outlined box of radius `option`, at least 56
 * high, 10 above and below and 12 at its sides: [icon], [title] in `label` over [line] in `meta`, and the one
 * button [action] at its end, in the accent («بث جديد», «ابدأ»). [strong], its outline is `accentInk` at 1.5, as S0
 * draws it; otherwise a hairline of `lineSoft`. From large text (150%) the button goes under the words, as wide as
 * the box (the board's `.big .strip:has(>.btn)`).
 */
@Composable
fun ReciterStrip(
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    icon: AppIcon = AppIcon.Reciter,
    action: LiveAct? = null,
    strong: Boolean = true,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.option)
    val under = action != null && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = STRIP)
            .border(
                width = if (strong) Border.strong else Border.hairline,
                color = if (strong) colors.accentInk else colors.lineSoft,
                shape = shape,
            )
            .padding(horizontal = Space.s12, vertical = Space.s10),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.text, size = Size.icon)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
                if (line != null) BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
            if (action != null && !under) Button(action.label, action.onClick, icon = action.icon)
        }
        if (action != null && under) Button(action.label, action.onClick, Modifier.fillMaxWidth(), icon = action.icon)
    }
}

/**
 * A stepper (the board's `.stp`; S1): a value between two round buttons, less at its start and more at its end, in
 * an outlined box of radius 16 with 8 inside. The value is [value] in `title`, with [line] under it in `meta` where
 * there is one, both in the middle. Each button is a circle of 44 with a hairline around it, the minus and the plus
 * the board draws, and a whole target; one that has nowhere to go ([onLess] or [onMore] null) is drawn muted and
 * cannot be pressed. A press moves the value by one; a button that is held repeats, faster the longer it is held,
 * until the finger lifts or the value reaches its end.
 *
 * A screen reader hears the value as one thing with what it is ([said], «الحزب ٣»), and each button by what a press
 * does ([lessLabel], [moreLabel]): the two marks alone say nothing.
 */
@Composable
fun Stepper(
    value: String,
    onLess: (() -> Unit)?,
    onMore: (() -> Unit)?,
    lessLabel: String,
    moreLabel: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    said: String? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(Border.hairline, colors.lineSoft, RoundedCornerShape(Radius.option))
            .padding(Space.s8),
        horizontalArrangement = Arrangement.spacedBy(STEP_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(AppIcon.Remove, lessLabel, onLess)
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) {
                if (said != null) text = AnnotatedString(said)
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(value, style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center))
            if (line != null) {
                BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
            }
        }
        StepButton(AppIcon.Add, moreLabel, onMore)
    }
}

/**
 * One of a stepper's two buttons (the board's `.ib` with a hairline): a circle of 44 inside a whole target.
 *
 * - **A press moves the value by one.** So does a screen reader's activation, always.
 * - **Held, it repeats:** after a short wait (`stepHoldWait`) the value moves by itself, and the longer the finger
 *   stays the faster it goes, each wait a share of the one before down to the shortest (`stepRepeatFastest`), so
 *   that the last of 114 surahs is a few seconds away. It stops when the finger lifts or leaves the button, and
 *   when the value reaches its end. The lift that ends a hold is not one press more.
 * - **With nowhere to go** ([onClick] null) it is muted, still named, and off: neither a press nor a hold does
 *   anything.
 */
@Composable
private fun StepButton(icon: AppIcon, label: String, onClick: (() -> Unit)?) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val tint = if (onClick != null) colors.text else colors.textMuted
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val step by rememberUpdatedState(onClick)
    val hold = remember { Hold() }
    LaunchedEffect(pressed) {
        // A hold that ended with no press after it (the finger left, or the value came to its end) is over all the
        // same: the next press is a press.
        hold.moved = false
        if (!pressed) return@LaunchedEffect
        delay(BoardTimes.stepHoldWait)
        var wait = BoardTimes.stepRepeatFirst
        while (true) {
            val move = step ?: break
            hold.moved = true
            move()
            delay(wait)
            wait = maxOf(BoardTimes.stepRepeatFastest, wait * BoardTimes.STEP_QUICKENS)
        }
    }
    val press = Modifier.tappable(
        shape = shape,
        role = Role.Button,
        // The press that ends a hold has already moved the value as far as it was held.
        onClick = { if (hold.moved) hold.moved = false else step?.invoke() },
        enabled = onClick != null,
        interaction = interaction,
        ink = tint,
    )
    TouchTarget(press.semantics { contentDescription = label }) {
        Box(
            Modifier.sizeIn(
                minWidth = STEP_BUTTON,
                minHeight = STEP_BUTTON,
            ).border(Border.hairline, colors.lineSoft, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, size = STEP_ICON)
        }
    }
}

/** Whether the hold under way has moved the value by itself. It is read at the lift, and draws nothing. */
private class Hold {
    var moved = false
}

/** How the round button of a live's bottom row looks (the board's `.hb`, `.hb.on`, `.hb.mic`). */
enum class RoundActLook {
    /** A `line` outline and no fill: the hand, before it is raised; the chat. */
    Plain,

    /** A `text` fill with the icon in `bg`: the hand is raised. */
    On,

    /** An `accent` fill with the icon in `onAccent`: this person's microphone is open. */
    Mic,
}

/**
 * The round button of a live's bottom row (the board's `.hb`; L3a's hand, L3g's raised hand, L4c's microphone, the
 * chat's button): a circle of 48 with [icon] at `iconLarge`, in one of three looks ([RoundActLook]).
 *
 * - **[mark]** stands at its top corner on the end side, a little outside it (`.hbk`): a small `accent` disc of 20
 *   with a ring of `bg`, holding a check ([RoundMark.Check]: the request was sent) or a count ([RoundMark.Count]:
 *   messages not read yet).
 * - **A screen reader** hears [label], and [state] as its state («مرفوعة», «مفتوح», «٣ رسائل جديدة»): the look and
 *   the mark are never the only way to know.
 * - **Off** ([enabled] is false; L6, L6a: "the buttons off") it is a disabled button as K1 draws one, with no mark: a
 *   `surface` fill, a `lineSoft` outline and the icon in `textMuted`. A screen reader hears that it is off.
 */
@Composable
fun RoundAct(
    icon: AppIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: RoundActLook = RoundActLook.Plain,
    mark: RoundMark? = null,
    state: String? = null,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val (fill, ink, outline) = when {
        !enabled -> Triple(colors.surface, colors.textMuted, colors.lineSoft)
        look == RoundActLook.On -> Triple(colors.text, colors.bg, colors.text)
        look == RoundActLook.Mic -> Triple(colors.accent, colors.onAccent, colors.accent)
        else -> Triple(Color.Transparent, colors.text, colors.line)
    }
    val press = if (enabled) {
        Modifier.tappable(shape, Role.Button, onClick, ink = ink)
    } else {
        Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            disabled()
        }
    }
    Layout(
        content = {
            Box(
                Modifier
                    .sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget)
                    .background(fill, shape)
                    .border(Border.hairline, outline, shape)
                    .semantics { if (state != null) stateDescription = state }
                    .then(press),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = ink, size = Size.iconLarge)
            }
            if (mark != null && enabled) RoundMarkDisc(mark)
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val button = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val disc = measurables.getOrNull(1)?.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val out = MARK_OUTSIDE.roundToPx()
        layout(button.width, button.height) {
            button.placeRelative(0, 0)
            // The end side's top corner, a little outside the circle, as the board draws it.
            disc?.placeRelative(button.width - disc.width + out, -out)
        }
    }
}

/** What stands at the corner of a [RoundAct]. */
sealed interface RoundMark {
    /** A check: what the button asks for was sent (a hand that is raised). */
    data object Check : RoundMark

    /** A count, already in the page's digits. */
    data class Count(val text: String) : RoundMark
}

@Composable
private fun RoundMarkDisc(mark: RoundMark) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Box(
        Modifier
            .clearAndSetSemantics { }
            .background(colors.bg, shape)
            .padding(Border.ring)
            .sizeIn(minWidth = Measure.badge, minHeight = Measure.badge)
            .background(colors.accent, shape)
            .padding(horizontal = Space.s4),
        contentAlignment = Alignment.Center,
    ) {
        when (mark) {
            RoundMark.Check ->
                Icon(AppIcon.Done, contentDescription = null, tint = colors.onAccent, size = Size.iconMini)
            is RoundMark.Count -> BasicText(
                mark.text,
                style = AppTheme.text.captionStrong.copy(color = colors.onAccent, fontSize = heldSize(MARK_DIGITS)),
                maxLines = 1,
            )
        }
    }
}

/**
 * The bottom row of a live (the board's `.bb`): the round button at the start and the wide one beside it, 8 apart,
 * 16 from the screen's sides, 6 above and 14 below. From large text (150%) they stand one over the other, the wide
 * one first, and the round one under it at the start: but not in a room as wide as a phone on its side, which has the
 * width for both and no height to give. With no [wide] one the round button stands in its own place, and
 * the row is as tall as it is with both.
 */
@Composable
fun LiveBottomRow(
    round: @Composable () -> Unit,
    wide: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val frame = modifier.fillMaxWidth().liveBottomRow()
    if (wide == null) {
        Box(frame) { round() }
        return
    }
    val large = LocalDensity.current.fontScale >= TextScales.large
    BoxWithConstraints(frame) {
        if (large && maxWidth < SIDE_BY_SIDE) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { wide() }
                round()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                round()
                Box(Modifier.weight(1f), propagateMinConstraints = true) { wide() }
            }
        }
    }
}

/** `.bb`: 16 from the screen's sides, 6 above and 14 below. */
internal fun Modifier.liveBottomRow(): Modifier =
    padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s6, bottom = Space.s14)

/**
 * In a room this wide, a phone on its side, what large text puts one under the other stands side by side: there is the
 * width for both and no height to give.
 */
internal val SIDE_BY_SIDE: Dp = 480.dp

/** `.strip`: the reciter's line is at least this tall. */
private val STRIP: Dp = 56.dp

// The board's `.stp` and its two `.ib`: 14 between its three parts, a circle of 44, a mark of 20.
private val STEP_GAP: Dp = 14.dp
private val STEP_BUTTON: Dp = 44.dp
private val STEP_ICON: Dp = 20.dp

/** `.hbk`: the mark's disc stands this far outside the button's corner. */
private val MARK_OUTSIDE: Dp = 4.dp

/** `.hbk`: its digits are 11 and do not grow with the text, so that they stay inside their disc. */
private const val MARK_DIGITS = 11f

/** The shares of the card's width its loading blocks take: the section's title, the head, the title, the line. */
private const val BLOCK_TITLE = 0.3f
private const val BLOCK_HEAD = 0.45f
private const val BLOCK_NAME = 0.6f
private const val BLOCK_LINE = 0.8f
