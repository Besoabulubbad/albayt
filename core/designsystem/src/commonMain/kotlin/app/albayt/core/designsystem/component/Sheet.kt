package app.albayt.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.sheet_close
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil

/**
 * Whether the screen a sheet stands on is short (design answers, "Sizes": under `size.shortHeightBelow`, a phone on
 * its side). A sheet tells its content: one that keeps a part in place over a list of its own lets the whole of it
 * scroll then.
 */
val LocalShortScreen = compositionLocalOf { false }

/**
 * A sheet's body (the board's `.sheet`): `bg`, radius `sheet` on the top corners, a `lineSoft` line along its top,
 * the grab handle (36 × 4, `lineSoft`), 16 inside. It floats over the scrim with the third shadow.
 *
 * - When its [content] is taller than the room the sheet is given, the content scrolls inside the sheet (design
 *   answers, "Sizes"; the board's Z5). A sheet whose content holds a list that scrolls by itself says so with
 *   [scrolls] off, and that list has the room the actions leave, however long it is.
 * - Its [actions], the sheet's main button and what stands with it, stay at its bottom and never scroll away.
 * - [short] is what its content is told of the screen ([LocalShortScreen]).
 */
@Composable
fun SheetSurface(
    modifier: Modifier = Modifier,
    scrolls: Boolean = true,
    short: Boolean = false,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .elevated(Elevations.level3, shape)
            .background(AppTheme.colors.bg, shape)
            .border(Border.hairline, AppTheme.colors.lineSoft, shape)
            .padding(horizontal = Space.s16)
            .padding(top = Space.s8, bottom = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = Measure.grabWidth, height = Measure.grabHeight)
                    .background(AppTheme.colors.lineSoft, RoundedCornerShape(Radius.pill)),
            )
        }
        CompositionLocalProvider(LocalShortScreen provides short) {
            if (scrolls) {
                // As tall as what it holds, and no taller than what the grab handle and the actions leave it.
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Space.s12),
                    content = content,
                )
            } else {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(Space.s12),
                    content = content,
                )
            }
        }
        actions?.invoke(this)
    }
}

/**
 * A modal sheet over `scrim`: it slides up at `base` with `standard` and leaves with `leaving`; with
 * [reducedMotion] it only appears and goes (every duration is 0, design answers §25). Tapping the scrim calls
 * [onDismiss]; a screen reader meets it after the sheet, as «أغلق».
 *
 * The rules for its size (design answers, "Sizes"; the board's Z5) hold for every sheet:
 * - It is never taller than `share.sheetMaxHeight` of its room, so the page under it always shows. What is taller
 *   scrolls inside it, and its [actions] stay at its bottom ([SheetSurface]).
 * - It is at most `size.sheetMaxWidth` wide, in the middle. Its scrim covers the whole width, the empty sides of
 *   the page's column too ([PageColumn]), and reaches the top of the screen, behind the phone's status bar
 *   ([LocalStripAbovePage]).
 * - With a field in it, it stands on the keyboard, and the room above the keyboard is its room ([KeyboardRoom]);
 *   the page under it and the scrim stay as they are. As it closes it puts its keyboard away at once.
 */
@Composable
fun ModalSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    /** Without a scrim the page stays live under the sheet (tapping another ayah moves the selection). */
    scrim: Boolean = true,
    scrolls: Boolean = true,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enter = if (reducedMotion) {
        fadeIn(snap())
    } else {
        slideInVertically(tween(Durations.base, easing = Easings.standard)) { it }
    }
    val exit = if (reducedMotion) {
        fadeOut(snap())
    } else {
        slideOutVertically(tween(Durations.base, easing = Easings.leaving)) { it }
    }
    // Back (and the iOS swipe) closes the open sheet, not the screen under it.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onDismiss,
    )
    val focus = LocalFocusManager.current
    var written by remember { mutableStateOf(false) }
    LaunchedEffect(visible) { if (!visible && written) focus.clearFocus() }
    val close = stringResource(Res.string.sheet_close)
    Box(modifier.fillMaxSize().semantics { isTraversalGroup = true }, contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible && scrim,
            modifier = Modifier.reachingPastThePage(LocalColumnSides.current, LocalStripAbovePage.current),
            enter = fadeIn(if (reducedMotion) snap() else tween(Durations.fast)),
            exit = fadeOut(if (reducedMotion) snap() else tween(Durations.fast)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppTheme.colors.scrim)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                    // After the sheet, whose own parts are at 0.
                    .semantics {
                        contentDescription = close
                        traversalIndex = 1f
                    },
            )
        }
        AnimatedVisibility(visible, Modifier.onFocusChanged { written = it.hasFocus }, enter = enter, exit = exit) {
            KeyboardRoom(contentAlignment = Alignment.BottomCenter) {
                BoxWithConstraints(
                    Modifier.fillMaxHeight(Shares.sheetMaxHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    SheetSurface(
                        // The sheet takes every touch on it, so nothing falls through to the page beneath.
                        modifier = Modifier
                            .widthIn(max = Size.sheetMaxWidth)
                            .pointerInput(Unit) { detectTapGestures { } },
                        scrolls = scrolls,
                        // This room is the sheet's share of the screen, so the screen is short when it is under that
                        // share of the short height.
                        short = maxHeight < Size.shortHeightBelow * Shares.sheetMaxHeight,
                        actions = actions,
                        content = content,
                    )
                }
            }
        }
    }
}

/**
 * [value], or the last one there was: what a sheet showed stays in it while it leaves. A [ModalSheet] draws what it is
 * told now also on its way down, so one that is of a person or a message is given it through this.
 */
@Composable
fun <T : Any> lastOf(value: T?): T? {
    val kept = remember { arrayOfNulls<Any>(1) }
    if (value != null) kept[0] = value
    @Suppress("UNCHECKED_CAST")
    return kept[0] as T?
}

/**
 * Lays the scrim out over what is around the page as well as over the page: the empty [sides] of the page's column,
 * and the strip [above] the page, behind the phone's status bar. So the whole screen behind a sheet is dimmed, not
 * the page alone under a strip left light, and a tap anywhere beside the sheet closes it.
 */
private fun Modifier.reachingPastThePage(sides: Dp, above: Dp): Modifier = if (sides > 0.dp || above > 0.dp) {
    layout { measurable, constraints ->
        val side = ceil(sides.toPx()).toInt()
        val over = ceil(above.toPx()).toInt()
        val wider = if (constraints.hasBoundedWidth) constraints.maxWidth + 2 * side else constraints.maxWidth
        val taller = if (constraints.hasBoundedHeight) constraints.maxHeight + over else constraints.maxHeight
        val placeable = measurable.measure(constraints.copy(maxWidth = wider, maxHeight = taller))
        // It takes the page's room in the layout, and is drawn from the screen's edges.
        val width = (placeable.width - 2 * side).coerceAtLeast(0)
        val height = (placeable.height - over).coerceAtLeast(0)
        layout(width, height) { if (placeable.width > 0) placeable.place(-side, -over) }
    }
} else {
    this
}

/**
 * The words of a sheet or of a quiet page (the board's U3): an optional [title] in `title`, and [text] in `meta`
 * under it. The title is a heading for screen readers.
 */
@Composable
fun SheetText(text: String, modifier: Modifier = Modifier, title: String? = null) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        if (title != null) SheetTitle(title)
        BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/**
 * The head of a part of a sheet (L3c's «على المنصة» with «٩ من ٩»): [title] in `subhead`, a heading to a screen
 * reader, and at the line's end what is counted there, in `meta`. It takes the sheet's own sides.
 */
@Composable
fun SheetPart(title: String, modifier: Modifier = Modifier, value: String? = null) {
    val colors = AppTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (value != null) BasicText(value, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/**
 * The label over a control of a sheet (R3's «مؤقت النوم» over its segments), in `label`, a heading to a screen
 * reader, with the short [note] that goes with it in `meta`, muted (the time left).
 *
 * The note stands at the end of the label's line. Where the two no longer share a line, 8 apart, it moves under the
 * label, at the line's start, and neither is cut (the design's answers of 30 December 2026, "The radio's sheet with
 * one switch").
 */
@Composable
fun SheetLabel(label: String, modifier: Modifier = Modifier, note: String? = null) {
    val colors = AppTheme.colors
    Layout(
        content = {
            BasicText(
                label,
                style = AppTheme.text.label.copy(color = colors.text),
                modifier = Modifier.semantics { heading() },
            )
            if (note != null) BasicText(note, style = AppTheme.text.meta.copy(color = colors.textMuted))
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = Space.s8.roundToPx()
        val wanted = measurables.sumOf { it.maxIntrinsicWidth(Constraints.Infinity) } + gap * (measurables.size - 1)
        val shared = wanted <= constraints.maxWidth
        val placed = measurables.map { it.measure(loose) }
        val under = Space.s2.roundToPx()
        val height = if (shared) placed.maxOf { it.height } else placed.sumOf { it.height } + under
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else wanted
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            val first = placed.first()
            val second = placed.getOrNull(1)
            if (shared) {
                // In the middle of the line's height, rounded as a row rounds it.
                val middle = Alignment.CenterVertically
                first.placeRelative(0, middle.align(first.height, height))
                second?.placeRelative(width - second.width, middle.align(second.height, height))
            } else {
                first.placeRelative(0, 0)
                second?.placeRelative(0, first.height + under)
            }
        }
    }
}

/**
 * One fact at a sheet's foot, apart from what is over it (L3c's «١٬٤٢٠ يستمعون»): [icon] at 14 and [text] in `meta`,
 * muted, in the middle of the sheet. Words only.
 */
@Composable
fun SheetFact(text: String, icon: AppIcon, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
        BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/**
 * The two answers of a sheet that asks before something is done (the board's X1: «اسمح» over «ليس الآن»): the main
 * button, then the outlined one, each as wide as the sheet and 8 apart. It is given as a sheet's `actions`, so the
 * two stay at the sheet's bottom while its words scroll (Z5).
 */
@Composable
fun SheetAnswers(
    first: String,
    onFirst: () -> Unit,
    second: String,
    onSecond: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(top = Space.s4), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        Button(first, onFirst, Modifier.fillMaxWidth())
        Button(second, onSecond, Modifier.fillMaxWidth(), ButtonKind.Secondary)
    }
}

/**
 * What a sheet is, alone over what fills it (L3j): in `title`, a heading. With a [value] that stands at the line's end,
 * in `meta` (M5: «في البث», «٩ من ٩»).
 */
@Composable
fun SheetTitle(title: String, modifier: Modifier = Modifier, value: String? = null) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Space.s8),
    verticalAlignment = Alignment.CenterVertically,
) {
    BasicText(
        title,
        style = AppTheme.text.title.copy(color = AppTheme.colors.text),
        modifier = Modifier.weight(1f).semantics { heading() },
    )
    if (value != null) BasicText(value, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
}

/**
 * The head of a sheet that is one list (the board's `t-sub` in M7): [title] in `subhead`, a heading, with the hairline
 * that also splits the rows under it.
 */
@Composable
fun SheetListHead(title: String, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    BasicText(
        title,
        style = AppTheme.text.subhead.copy(color = AppTheme.colors.text),
        modifier = Modifier.semantics { heading() },
    )
    Divider()
}

/**
 * One part of a sheet that has several (the board's M5): its [title] in `label`, a heading, close over what it holds
 * ([content], a card of rows), and under that a [note] in `caption`, where there is something to say of it. [value] is
 * what is chosen in it now, at the end of the title's line (G8).
 */
@Composable
fun SheetPart(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    value: String? = null,
    content: @Composable () -> Unit,
) = Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s6)) {
    val sides = Modifier.padding(horizontal = Space.s2)
    SheetLabel(title, sides, note = value)
    content()
    if (note != null) {
        BasicText(note, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted), modifier = sides)
    }
}

/** One action of the [AyahBar]: its icon and what it says aloud. */
data class AyahBarAction(val icon: AppIcon, val label: String, val onClick: () -> Unit)
