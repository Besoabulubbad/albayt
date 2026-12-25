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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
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
 *   [scrolls] off, and gives that list its room.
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
                content()
            }
        }
        actions?.invoke(this)
    }
}

/**
 * A modal sheet over `scrim`: it slides up at `base` with `standard` and leaves with `leaving`; with
 * [reducedMotion] it only appears and goes (every duration is 0, design answers §25). Tapping the scrim calls
 * [onDismiss].
 *
 * The rules for its size (design answers, "Sizes"; the board's Z5) hold for every sheet:
 * - It is never taller than `share.sheetMaxHeight` of its room, so the page under it always shows. What is taller
 *   scrolls inside it, and its [actions] stay at its bottom ([SheetSurface]).
 * - It is at most `size.sheetMaxWidth` wide, in the middle. Its scrim covers the whole width, the empty sides of
 *   the page's column too ([PageColumn]), and reaches the top of the screen, behind the phone's status bar
 *   ([LocalStripAbovePage]).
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
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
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
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(visible, enter = enter, exit = exit) {
            BoxWithConstraints(
                Modifier.fillMaxHeight(Shares.sheetMaxHeight),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SheetSurface(
                    // The sheet takes every touch on it, so nothing falls through to the page beneath.
                    modifier = Modifier.widthIn(max = Size.sheetMaxWidth).pointerInput(Unit) { detectTapGestures { } },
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
        if (title != null) {
            BasicText(
                title,
                style = AppTheme.text.title.copy(color = colors.text),
                modifier = Modifier.semantics { heading() },
            )
        }
        BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/** One action of the [AyahBar]: its icon and what it says aloud. */
data class AyahBarAction(val icon: AppIcon, val label: String, val onClick: () -> Unit)

/** One action of the [AyahSheet]: its icon, its label and what it does. */
data class AyahAction(val icon: AppIcon, val label: String, val onClick: () -> Unit, val primary: Boolean = false)

/**
 * The ayah sheet (design v8 §6, C3; ADR 0018: word tap is off, so this is what tapping an ayah opens). The [title]
 * («البقرة ، الآية ١٥٢») in `subhead`, five [actions] in one row (the first, استمع, is the only filled tile), and the
 * [ask] link («اسأل عنها في المجتمع») under a hairline.
 *
 * Tiles are 56 high in the design; the tokens have no 56 for tiles, so `settingsRowMin` (56) is used
 * (docs/design-requests.md §9).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahSheet(
    title: String,
    actions: List<AyahAction>,
    ask: AyahAction?,
    modifier: Modifier = Modifier,
) {
    require(actions.size in 1..ACTIONS) { "The ayah sheet has up to $ACTIONS actions (design v8 §6)" }
    val colors = AppTheme.colors
    // The content only: ModalSheet (or SheetSurface) draws the sheet around it, with its one grab handle.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        // One row of five when they fit; with large text the tiles wrap to a second row rather than break a word
        // («استمع» never becomes «استم / ع»): each tile is at least as wide as the longest label.
        val measurer = rememberTextMeasurer()
        val labelStyle = AppTheme.text.label
        val widest = with(LocalDensity.current) {
            actions.maxOf { measurer.measure(it.label, labelStyle, maxLines = 1).size.width }.toDp()
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalArrangement = Arrangement.spacedBy(Space.s8),
            maxItemsInEachRow = ACTIONS,
        ) {
            actions.forEach { action ->
                ActionTile(
                    action = action,
                    filled = action.primary,
                    modifier = Modifier.weight(1f).widthIn(min = widest + Space.s8 + Space.s8),
                )
            }
        }
        if (ask != null) {
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Size.tapTarget)
                    .tappable(RoundedCornerShape(Radius.inner), Role.Button, ask.onClick),
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ask.icon, contentDescription = null, tint = colors.accentInk, size = Size.icon)
                BasicText(ask.label, style = AppTheme.text.label.copy(color = colors.accentInk))
            }
        }
    }
}

@Composable
private fun ActionTile(action: AyahAction, filled: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.inner)
    val (fill, content) = if (filled) colors.accent to colors.onAccent else colors.surface2 to colors.text
    Column(
        modifier = modifier
            .heightIn(min = Measure.rowTall)
            .background(fill, shape)
            .tappable(shape, Role.Button, action.onClick, ink = content)
            .padding(vertical = Space.s8, horizontal = Space.s2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterVertically),
    ) {
        Icon(action.icon, contentDescription = null, tint = content, size = Size.icon)
        BasicText(
            action.label,
            style = AppTheme.text.label.copy(color = content, textAlign = TextAlign.Center),
            maxLines = 1,
        )
    }
}

private const val ACTIONS = 5
