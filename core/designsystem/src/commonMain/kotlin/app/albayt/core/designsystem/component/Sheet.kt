package app.albayt.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * A sheet's body (design v8 §6): `surface`, radius `xl` on the top corners, the grab handle (`grab` wide,
 * `lineStrong`), padding `sheetPadding`. The handle's height is not in the tokens; it uses `space.4`
 * (docs/design-requests.md §9).
 */
@Composable
fun SheetSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.colors.surface, RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl))
            .padding(horizontal = Layout.sheetPadding)
            .padding(bottom = Layout.sheetPadding),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = Space.s8), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = Size.grab, height = Space.s4)
                    .background(AppTheme.colors.lineStrong, RoundedCornerShape(Radius.pill)),
            )
        }
        content()
    }
}

/**
 * A modal sheet over `scrim` (design v8 §2, §5): it slides up at `sheet` with `decelerate` and leaves with
 * `accelerate`; with [reducedMotion] it cross-fades at `fast` instead. Tapping the scrim calls [onDismiss].
 */
@Composable
fun ModalSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    /** Without a scrim the page stays live under the sheet (tapping another ayah moves the selection). */
    scrim: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enter = if (reducedMotion) {
        fadeIn(tween(Durations.fast))
    } else {
        slideInVertically(tween(Durations.sheet, easing = Easings.decelerate)) { it }
    }
    val exit = if (reducedMotion) {
        fadeOut(tween(Durations.fast))
    } else {
        slideOutVertically(tween(Durations.sheet, easing = Easings.accelerate)) { it }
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
            enter = fadeIn(tween(Durations.fast)),
            exit = fadeOut(tween(Durations.fast)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppTheme.colors.scrim)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(visible, enter = enter, exit = exit) {
            // The sheet takes every touch on it, so nothing falls through to the page beneath.
            SheetSurface(Modifier.pointerInput(Unit) { detectTapGestures { } }, content = content)
        }
    }
}

/** One action of the [AyahBar]: its icon and what it says aloud. */
data class AyahBarAction(val icon: AppIcon, val label: String, val onClick: () -> Unit)

/** One action of the [AyahSheet]: its icon, its label and what it does. */
data class AyahAction(val icon: AppIcon, val label: String, val onClick: () -> Unit, val primary: Boolean = false)

/**
 * The ayah sheet (design v8 §6, C3; ADR 0018: word tap is off, so this is what tapping an ayah opens). The [title]
 * («البقرة ، الآية ١٥٢») in `subhead`, the [doors] line in `meta` («في بابين: …»), five [actions] in one row (the
 * first, استمع, is the only filled tile), and the [ask] link («اسأل عنها في المجتمع») under a hairline.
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
    doors: String? = null,
) {
    require(actions.size in 1..ACTIONS) { "The ayah sheet has up to $ACTIONS actions (design v8 §6)" }
    val colors = AppTheme.colors
    // The content only: ModalSheet (or SheetSurface) draws the sheet around it, with its one grab handle.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            BasicText(
                title,
                style = AppTheme.text.subhead.copy(color = colors.text),
                modifier = Modifier.semantics { heading() },
            )
            if (doors != null) BasicText(doors, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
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
                    .heightIn(min = Size.touchMin)
                    .tappable(RoundedCornerShape(Radius.m), Role.Button, ask.onClick),
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ask.icon, contentDescription = null, tint = colors.accent, size = Size.iconM)
                BasicText(ask.label, style = AppTheme.text.label.copy(color = colors.accent))
            }
        }
    }
}

@Composable
private fun ActionTile(action: AyahAction, filled: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.m)
    val (fill, content) = if (filled) colors.accent to colors.onAccent else colors.surfaceSunk to colors.text
    Column(
        modifier = modifier
            .heightIn(min = Size.settingsRowMin)
            .background(fill, shape)
            .tappable(shape, Role.Button, action.onClick)
            .padding(vertical = Space.s8, horizontal = Space.s2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterVertically),
    ) {
        Icon(action.icon, contentDescription = null, tint = content, size = Size.iconM)
        BasicText(
            action.label,
            style = AppTheme.text.label.copy(color = content, textAlign = TextAlign.Center),
            maxLines = 1,
        )
    }
}

private const val ACTIONS = 5
