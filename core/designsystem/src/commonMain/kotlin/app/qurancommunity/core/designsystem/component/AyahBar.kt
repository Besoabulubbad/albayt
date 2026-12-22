package app.qurancommunity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.icon.Icon
import app.qurancommunity.core.designsystem.tokens.Border
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space

/**
 * The selected ayahs' actions in one small bar (owner, 2026-12-04; replaces the ayah sheet for the common actions):
 * [play] first, as a filled circle, then [actions] (save, share, copy, more). It sits beside the selection, never over
 * it ([AyahBarPopup]).
 */
@Composable
fun AyahBar(play: AyahBarAction, actions: List<AyahBarAction>, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier
            .background(colors.surface, shape)
            .border(Border.hairline, colors.lineStrong, shape)
            .padding(horizontal = Space.s4, vertical = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TouchTarget(Modifier.tappable(CircleShape, Role.Button, play.onClick)) {
            Box(Modifier.size(Size.miniPlayButton).background(colors.accent, CircleShape), Alignment.Center) {
                Icon(play.icon, play.label, colors.onAccent, Size.iconS)
            }
        }
        actions.forEach { IconButton(it.icon, it.label, it.onClick, tint = colors.text) }
    }
}

/**
 * Shows [content] (the [AyahBar]) beside [anchor], the selection's bounds in the window: above it, or below it when
 * there is no room above it in [page] (the page's bounds in the window). Taps elsewhere reach the page; Back calls
 * [onDismiss].
 */
@Composable
fun AyahBarPopup(
    anchor: Rect,
    page: Rect,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = onDismiss,
    )
    val gap = with(LocalDensity.current) { Space.s8.toPx() }
    val provider = remember(anchor, page, gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = ayahBarPosition(anchor, page, gap, windowSize.width, popupContentSize)
        }
    }
    Popup(popupPositionProvider = provider, properties = PopupProperties(focusable = false)) { content() }
}

/**
 * Where the bar goes (window pixels): centred on [anchor]; above it when that is on the [page], else below it. Over the
 * anchor only when it fills the page: then at the page's foot.
 */
internal fun ayahBarPosition(
    anchor: Rect,
    page: Rect,
    gap: Float,
    windowWidth: Int,
    bar: IntSize,
): IntOffset {
    val width = bar.width.toFloat()
    val height = bar.height.toFloat()
    val x = (anchor.center.x - width / 2).coerceIn(gap, (windowWidth - width - gap).coerceAtLeast(gap))
    val above = anchor.top - height - gap
    val y = if (above >= page.top) above else (anchor.bottom + gap).coerceAtMost(page.bottom - height - gap)
    return IntOffset(x.toInt(), y.toInt())
}
