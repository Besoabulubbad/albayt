package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The selected ayahs' actions in one bar (the board's Q3, `.fbar`): a `text` fill with `bg` words, radius 18, with the
 * second shadow since it floats. Each action is its icon over its name. [play] comes first on a fill of `accent`,
 * the one thing the bar starts; then [actions]. A bar that starts nothing has no [play] (S3b: «اعرضها» and «أنا
 * هنا», on a page that is being recited). At large text the bar wraps to a second row. It sits beside the
 * selection, never over it ([AyahBarPopup]).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahBar(play: AyahBarAction?, actions: List<AyahBarAction>, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.bar)
    FlowRow(
        modifier = modifier
            .elevated(Elevations.level2, shape)
            .background(colors.text, shape)
            .padding(Space.s6),
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        if (play != null) BarButton(play, fill = colors.accent, content = colors.onAccent)
        actions.forEach { BarButton(it, fill = Color.Transparent, content = colors.bg) }
    }
}

/** One action of the bar: the icon over its name, at least 56 wide and 48 high. The name is what is spoken. */
@Composable
private fun BarButton(action: AyahBarAction, fill: Color, content: Color) {
    val shape = RoundedCornerShape(Radius.inner)
    Column(
        modifier = Modifier
            .sizeIn(minWidth = Measure.barButton, minHeight = Size.tapTarget)
            .background(fill, shape)
            .tappable(shape, Role.Button, action.onClick, ink = content)
            .padding(horizontal = Space.s4, vertical = Space.s6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s2, Alignment.CenterVertically),
    ) {
        Icon(action.icon, contentDescription = null, tint = content, size = Size.icon)
        BasicText(action.label, style = AppTheme.text.caption.copy(color = content), maxLines = 1)
    }
}

/**
 * Shows [content] (the [AyahBar]) beside [anchor], the selection's bounds in the window: above it, or below it when
 * there is no room above it in [page] (the page's bounds in the window). Taps elsewhere reach the page; Back calls
 * [onDismiss].
 *
 * The bar is a window of its own, and on Android a window takes its text size and its direction from the phone, not
 * from the app. So the app's own are handed to it: the bar's words follow «حجم النص» like every other word, and it
 * reads right to left wherever the app does. It is never wider than the page less 8 at each side, so at large text
 * it wraps to two rows (Q3) and keeps clear of the screen's edges.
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
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val gap = with(density) { Space.s8.toPx() }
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
    Popup(popupPositionProvider = provider, properties = PopupProperties(focusable = false)) {
        CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides direction) {
            val widest = with(density) { (page.width - 2 * gap).coerceAtLeast(0f).toDp() }
            Box(Modifier.widthIn(max = widest)) { content() }
        }
    }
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
