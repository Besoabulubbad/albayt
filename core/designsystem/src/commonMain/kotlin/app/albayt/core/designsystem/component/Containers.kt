package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * A card (the board's `.card`): a `surface` fill, radius `card`, 12 inside and 8 between its parts. No outline and no
 * shadow: the app is flat (design answers §25).
 */
@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.card)
    val click = if (onClick != null) Modifier.tappable(shape, Role.Button, onClick) else Modifier
    Column(
        modifier = modifier
            .background(AppTheme.colors.surface, shape)
            .then(click)
            .padding(Space.s12),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
        content = content,
    )
}

/**
 * A list of rows (the board's `.list`): a `surface` fill, radius `card`, nothing inside but its rows, which it cuts
 * to its shape. Rows are split by the caller's [Divider].
 *
 * - On a screen it keeps 16 from the sides; [inSheet], it takes the sheet's own sides and adds none (the board's
 *   `.sheet .list`).
 * - With a [scroll] its rows move inside its shape, for a list that may be taller than its room; the caller gives it
 *   that room (a weight, in a sheet).
 */
@Composable
fun RowList(
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
    scroll: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Radius.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (inSheet) Modifier else Modifier.padding(horizontal = Space.screenGutter))
            .clip(shape)
            .background(AppTheme.colors.surface)
            .then(if (scroll != null) Modifier.verticalScroll(scroll) else Modifier),
        content = content,
    )
}

/** What a [ListRow] shows on its end side. */
sealed interface RowTrailing {
    data object None : RowTrailing

    /** A chevron in `textMuted`: the row opens something. */
    data object Chevron : RowTrailing

    /** The mark of a link that leaves the app, in `textMuted`: the row opens a page in the phone's browser. */
    data object Leaves : RowTrailing

    /**
     * The row's one action as a chip («افحص الآن», «حدّث»): [filled] when it is what the row is for. From large text
     * it goes under the row's words.
     */
    data class Button(
        val label: String,
        val onClick: () -> Unit,
        val filled: Boolean = false,
        /** An icon before the chip's word (T0: the bell of «إشعار»). */
        val icon: AppIcon? = null,
        /** What a screen reader hears of the chip, where its word alone does not say what a press does. */
        val said: String? = null,
    ) : RowTrailing

    /**
     * How far something is, 0 to 1, as a bar at the row's end. The row's words say the number. [wide], it is the bar
     * of a download's row (the board's Q10); with [stop], the way to stop what is coming follows it.
     */
    data class Level(val fraction: Float, val wide: Boolean = false, val stop: Action? = null) : RowTrailing

    /**
     * How loud a voice is now, 0 to 1 as it was measured, in the bar of a level (the board's S2). The bar smooths it
     * itself ([easedVoice]) and reads it where it draws, so a voice that moves composes nothing. With less motion
     * asked for, the bar is whole while there is a voice and does not move. Decorative: the row's words say what it is.
     */
    class Voice(val level: () -> Float) : RowTrailing

    /** A still check mark in `text` (the board's Q10): what the row tells of is done. The row's words say so. */
    data object Check : RowTrailing

    /**
     * A still mark in `textMuted` (the board's T1): an [icon] that says how the row's thing stands (a bell, a clock),
     * or a small check before [text] in `meta` for what was done («الحزب ٢»). It is not pressed, and says nothing
     * to a screen reader beyond its [text]: the caller puts the rest in the row's words.
     */
    data class Mark(val icon: AppIcon, val text: String? = null) : RowTrailing

    /** How many of something the row opens (C1b), in `count`, and the chevron that says it opens. */
    data class Counted(val count: String) : RowTrailing

    /** What is chosen now ([value], in `label`), and the chevron of a row that opens the other choices (Q7). */
    data class Choice(val value: String) : RowTrailing

    /** A turning ring: the row is working, and its action is gone until it ends. */
    data class Busy(val still: Boolean = false) : RowTrailing

    /** A value in `meta`, e.g. the chosen reciter. */
    data class Value(val text: String) : RowTrailing

    /** A badge, e.g. a waiting count. */
    data class Badge(val text: String) : RowTrailing

    /**
     * A [Switch]; the row's title is its label. A row that also opens something (`onClick`: T4's rows, which open a
     * recitation's sheet) keeps the switch as a target of its own at its end, and the rest of the row opens. One that
     * cannot be turned now ([enabled] is false) stands faded, as it was left, and says that it is off.
     */
    data class Toggle(
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val onLabel: String,
        val offLabel: String,
        val enabled: Boolean = true,
    ) : RowTrailing

    /**
     * An [IconButton] with its spoken label. Its icon is the size of an icon inside a row (`iconMedium`), and it
     * takes 36 of the row's room, as the board draws it, inside its whole 48 target.
     */
    data class Action(val icon: AppIcon, val label: String, val onClick: () -> Unit) : RowTrailing

    /**
     * A bell (the board's rows of H10): the row can remind of what it tells. The whole row is its switch; the bell
     * is in `text` while it is on and in `textMuted` while it is off.
     */
    data class Bell(
        val on: Boolean,
        val onChange: (Boolean) -> Unit,
        val onLabel: String,
        val offLabel: String,
        /** The bell of a live's row (W2): on, it is in `accentInk`, as the board draws it there. */
        val inAccent: Boolean = false,
    ) : RowTrailing
}

@Composable
internal fun Modifier.toggles(toggle: RowTrailing.Toggle, shape: Shape): Modifier = this
    .semantics { stateDescription = if (toggle.checked) toggle.onLabel else toggle.offLabel }
    .tappable(shape, Role.Switch, { toggle.onCheckedChange(!toggle.checked) }, toggle.enabled, ringInside = true)

/** What a press on the whole row does: turns its switch or its bell, or opens what it leads to, or nothing. */
@Composable
private fun Modifier.pressedAsARow(trailing: RowTrailing, onClick: (() -> Unit)?): Modifier {
    // A row has no corner of its own: its wash fills it from edge to edge, and the list it sits in cuts it (K2).
    val shape = RectangleShape
    return when {
        // The whole row is the switch, not only its knob, unless the row opens something itself.
        trailing is RowTrailing.Toggle && onClick == null -> toggles(trailing, shape)
        trailing is RowTrailing.Bell -> toggles(trailing.asToggle(), shape)
        onClick != null -> tappable(shape, Role.Button, onClick, ringInside = true)
        // A row that is only read is heard as one: its title with what stands under it.
        else -> semantics(mergeDescendants = true) {}
    }
}

private fun RowTrailing.Bell.asToggle() = RowTrailing.Toggle(on, onChange, onLabel, offLabel)

/**
 * A list row (the board's `.row`): at least 48 high (56 when [settings]), 10 above and below and 12 at its sides, an
 * optional leading icon in `textMuted`, the title in `label`, an optional subtitle in `meta`, an optional [note]
 * under it in `caption` (the third line of a notable moment, H10), and a [trailing] part. Rows inside one list are
 * split by `lineSoft` (the caller's [Divider]). A subtitle that is the person's own words (a note's first line) is
 * kept to one line ([subtitleOnOneLine]) and cut with «…»; every other subtitle wraps. [strongTitle], the title is
 * in `subhead`, as the board writes the rows of a schedule (W2, W2b). [danger], its icon and title are the danger's.
 *
 * A row may also have a button at its [start], where its icon would be (O7: the mark that moves a subject): an
 * [IconButton] with its spoken label, in the room [RowTrailing.Action] takes at the other end.
 *
 * From large text (150%) a row's button goes under its words, at the row's end (design answers, sizes), and so do
 * the bar of a voice and what is chosen ([RowTrailing.Choice]).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: AppIcon? = null,
    trailing: RowTrailing = RowTrailing.None,
    settings: Boolean = false,
    note: String? = null,
    subtitleOnOneLine: Boolean = false,
    strongTitle: Boolean = false,
    start: RowTrailing.Action? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val (ink, iconInk) = if (danger) colors.danger to colors.danger else colors.text to colors.textMuted
    val under = trailing.goesUnder && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (settings) Measure.rowTall else Measure.row)
            .pressedAsARow(trailing, onClick)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (start != null) RowEnd(start)
            if (icon != null) Icon(icon, contentDescription = null, tint = iconInk, size = Size.icon)
            Column(Modifier.weight(1f)) {
                BasicText(title, style = rowTitle(strongTitle).copy(color = ink))
                if (subtitle != null) {
                    BasicText(
                        subtitle,
                        style = AppTheme.text.meta.copy(color = colors.textMuted),
                        maxLines = if (subtitleOnOneLine) 1 else Int.MAX_VALUE,
                        overflow = if (subtitleOnOneLine) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                }
                if (note != null) BasicText(note, style = AppTheme.text.caption.copy(color = colors.textMuted))
            }
            if (!under) RowEnd(trailing, apart = onClick != null, title = title)
        }
        if (under) {
            // A button brings its own room, and a bar has none.
            Box(if (trailing is RowTrailing.Voice) Modifier.padding(top = Space.s6) else Modifier) { RowEnd(trailing) }
        }
    }
}

/** Whether the end of a row goes under its words at large text. */
private val RowTrailing.goesUnder: Boolean
    get() = this is RowTrailing.Button || this is RowTrailing.Voice || this is RowTrailing.Choice

/**
 * The end of a row. [apart], a switch is a target of its own there, named by the row's [title]: the row itself
 * opens something.
 */
@Suppress("CyclomaticComplexMethod") // one line for each end a row can have: the list is the point
@Composable
internal fun RowEnd(trailing: RowTrailing, apart: Boolean = false, title: String? = null) {
    val colors = AppTheme.colors
    when (trailing) {
        RowTrailing.None -> Unit
        RowTrailing.Chevron, RowTrailing.Leaves -> MarkEnd(trailing.sign(), text = null)
        is RowTrailing.Button -> Chip(
            text = trailing.label,
            selected = trailing.filled,
            onClick = trailing.onClick,
            height = BoardMeasure.rowChip,
            icon = trailing.icon,
            action = true,
            said = trailing.said,
        )
        is RowTrailing.Level -> LevelEnd(trailing)
        is RowTrailing.Voice -> VoiceEnd(trailing)
        RowTrailing.Check -> Icon(AppIcon.Done, contentDescription = null, tint = colors.text, size = Size.icon)
        is RowTrailing.Busy -> TurningRing(still = trailing.still)
        is RowTrailing.Value -> BasicText(trailing.text, style = AppTheme.text.meta.copy(color = colors.textMuted))
        is RowTrailing.Badge -> Badge(trailing.text)
        is RowTrailing.Counted -> CountedEnd(trailing.count)
        is RowTrailing.Choice -> ChoiceEnd(trailing.value)
        is RowTrailing.Toggle -> ToggleEnd(trailing, apart, title)
        is RowTrailing.Mark -> MarkEnd(trailing.icon, trailing.text)
        is RowTrailing.Action -> IconButton(
            icon = trailing.icon,
            label = trailing.label,
            onClick = trailing.onClick,
            modifier = Modifier.takingRoom(BoardMeasure.rowButton),
            size = Size.iconMedium,
        )
        is RowTrailing.Bell ->
            Icon(AppIcon.Reminders, contentDescription = null, tint = trailing.tint(), size = Size.iconMedium)
    }
}

/** A count and the chevron after it, 12 apart. */
@Composable
private fun CountedEnd(count: String) = Row(
    horizontalArrangement = Arrangement.spacedBy(Space.s12),
    verticalAlignment = Alignment.CenterVertically,
) {
    BasicText(count, style = AppTheme.text.count.copy(color = AppTheme.colors.text))
    MarkEnd(AppIcon.Forward, text = null)
}

@Composable
private fun ChoiceEnd(value: String) = Row(
    horizontalArrangement = Arrangement.spacedBy(Space.s12),
    verticalAlignment = Alignment.CenterVertically,
) {
    BasicText(value, style = AppTheme.text.label.copy(color = AppTheme.colors.textMuted))
    MarkEnd(AppIcon.Forward, text = null)
}

/** A switch at a row's end: the row's own, or [apart], a target of its own that says the row's [title]. */
@Composable
private fun ToggleEnd(toggle: RowTrailing.Toggle, apart: Boolean, title: String?) {
    val faded = if (toggle.enabled) Modifier else Modifier.alpha(Shares.faded)
    if (apart) {
        TouchTarget(
            faded
                .toggles(toggle, CircleShape)
                .semantics { if (title != null) contentDescription = title },
        ) { SwitchTrack(toggle.checked) }
    } else {
        TouchTarget(faded) { SwitchTrack(toggle.checked) }
    }
}

/** The icon of a row that opens something: out of the app where it [RowTrailing.Leaves], else the chevron. */
private fun RowTrailing.sign(): AppIcon = if (this == RowTrailing.Leaves) AppIcon.OpenExternal else AppIcon.Forward

/**
 * A quiet mark at a row's end: an icon alone (the chevron, the way out of the app, a recitation's bell), or a
 * small one before its words («✓ الحزب ٢»).
 */
@Composable
private fun MarkEnd(icon: AppIcon, text: String?) {
    val colors = AppTheme.colors
    if (text == null) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, size = Size.iconMedium)
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
        BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/** A row's title: in `label`, or in `subhead` where the board writes a schedule's rows so (W2, W2b). */
@Composable
private fun rowTitle(strong: Boolean): TextStyle = if (strong) AppTheme.text.subhead else AppTheme.text.label

/** A bell is in `textMuted` while it is off; on, in `text`, or in `accentInk` on a live's row (W2). */
@Composable
private fun RowTrailing.Bell.tint(): Color {
    val colors = AppTheme.colors
    return when {
        !on -> colors.textMuted
        inAccent -> colors.accentInk
        else -> colors.text
    }
}

/** The bar of a row, and after it the way to stop what is coming, when the row has one. */
@Composable
private fun LevelEnd(level: RowTrailing.Level) {
    LevelBar(level.fraction, Modifier.width(if (level.wide) BoardMeasure.rowBar else BoardMeasure.lineBar))
    if (level.stop != null) RowEnd(level.stop)
}

/** The bar of a level, filled from its start by a voice. */
@Composable
private fun VoiceEnd(voice: RowTrailing.Voice) {
    val (track, fill) = AppTheme.colors.surface2 to AppTheme.colors.accent
    val still = LocalReducedMotion.current
    val shown = easedVoice(voice.level)
    Canvas(Modifier.size(BoardMeasure.voiceBar, BoardMeasure.levelBar).graphicsLayer()) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = round)
        val level = shown()
        if (level <= 0f) return@Canvas
        // Never narrower than it is tall: a quiet voice is a dot at the start.
        val width = if (still) size.width else maxOf(size.width * level, size.height)
        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
        drawRoundRect(fill, Offset(start, 0f), size.copy(width = width), round)
    }
}

/**
 * Gives a target the [room] the board draws for it and no more: the rest of its 48 lies over the row's own padding,
 * still inside the row, so a row with a button is as tall as one without (the board's Q10).
 */
internal fun Modifier.takingRoom(room: Dp): Modifier = layout { measurable, _ ->
    val target = measurable.measure(Constraints())
    val side = room.roundToPx()
    layout(side, side) { target.place((side - target.width) / 2, (side - target.height) / 2) }
}

/** The `lineSoft` hairline between rows of one card (the board's `.hr`). */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = Border.hairline).background(AppTheme.colors.lineSoft),
    )
}

/**
 * A section header (the board's `.sec`): 20 from the screen's sides, the title in `subhead` on the start side; on
 * the end side an optional link («الكل»), with [linkIcon] before its word where the board draws one (the plus of
 * «جديدة», Q1c), or a [value] in `label` («١٣٠٪»), or the pill that says something is on air now ([onAir]: W2's
 * «مباشر الآن», whose dot is held [still] where less motion was asked for). The title is a heading for screen
 * readers.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    link: String? = null,
    onLink: (() -> Unit)? = null,
    value: String? = null,
    linkIcon: AppIcon? = null,
    onAir: String? = null,
    still: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (link != null && onLink != null) Button(link, onLink, kind = ButtonKind.Text, icon = linkIcon)
        if (value != null) BasicText(value, style = AppTheme.text.label.copy(color = AppTheme.colors.textMuted))
        if (onAir != null) OnAirPill(onAir, still = still)
    }
}

/**
 * An empty state: an invitation, not an apology. An icon in a `surface` circle, the title in `subhead`, one line in
 * `meta`, and one outlined button.
 *
 * A failed page may have a second way on: the outlined button is the one that mends, and [back] stands under it, 8
 * away, as a button of words (`label`, `accentInk`, 48 to touch): «أعد المحاولة» over «اخرج» (the answers, round 5,
 * "A failed page with a second button").
 */
@Composable
fun EmptyState(
    title: String,
    body: String?,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    back: String? = null,
    onBack: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Space.screenGutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(Size.tapTarget).background(AppTheme.colors.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = AppTheme.colors.text, size = Size.iconLarge)
            }
        }
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
        )
        if (body != null) {
            BasicText(
                body,
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
            )
        }
        // An empty state with nothing to do (no results) has no button: never a dead control.
        if (action != null) Button(action, onAction, kind = ButtonKind.Secondary)
        if (back != null) Button(back, onBack, kind = ButtonKind.Text)
    }
}

/**
 * A line of confirmation (the board's `.toast`): a `text` fill with `bg` words in `chip`, radius `option`, with the
 * second shadow since it floats. An optional icon leads, and an optional action follows, underlined. From large text
 * (150%) the action goes under the words, at the line's end: but not in a room as wide as a phone on its side, which
 * has the width for both and no height to give. The caller shows it above the dock for four seconds.
 */
@Composable
fun Toast(
    text: String,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    if (action != null && LocalDensity.current.fontScale >= TextScales.large) {
        BoxWithConstraints(modifier) {
            ToastLine(text, Modifier, icon, action, onAction, under = maxWidth < SIDE_BY_SIDE)
        }
    } else {
        ToastLine(text, modifier, icon, action, onAction, under = false)
    }
}

@Composable
private fun ToastLine(
    text: String,
    modifier: Modifier,
    icon: AppIcon?,
    action: String?,
    onAction: (() -> Unit)?,
    under: Boolean,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.option)
    val does: (@Composable () -> Unit)? = if (action != null && onAction != null) {
        {
            TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onAction, ink = colors.bg)) {
                BasicText(
                    action,
                    style = AppTheme.text.label.copy(color = colors.bg, textDecoration = TextDecoration.Underline),
                )
            }
        }
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .elevated(Elevations.level2, shape)
            .background(colors.text, shape)
            .padding(horizontal = Space.s14),
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = colors.bg, size = Size.icon)
            BasicText(
                text,
                style = AppTheme.text.chip.copy(color = colors.bg),
                modifier = Modifier.weight(1f).padding(vertical = Space.s10),
            )
            if (!under) does?.invoke()
        }
        if (under) does?.invoke()
    }
}

/** A count (the board's `.badge`): a `text` pill, 20 high, with `bg` digits in `caption`. */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = Measure.badge, minHeight = Measure.badge)
            .background(AppTheme.colors.text, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s6),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = AppTheme.text.caption.copy(color = AppTheme.colors.bg))
    }
}
