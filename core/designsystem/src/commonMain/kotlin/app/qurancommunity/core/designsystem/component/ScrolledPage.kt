package app.qurancommunity.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import app.qurancommunity.core.designsystem.tokens.Durations
import app.qurancommunity.core.designsystem.tokens.Easings
import kotlin.math.roundToInt

/**
 * A page that fills a wide screen's width and is scrolled down to be read (a phone on its side; owner, 2026-12-22).
 * [top] stays free above the first line, for a bar over the page; [foot] follows the last line.
 */
class ScrolledPage(val top: Dp, val foot: @Composable () -> Unit)

/** Where a line is on its page, in pixels. */
internal data class LineSpan(val top: Float, val height: Float)

/**
 * Scrolls [content] under [page]'s free space. When [focus] (the line of the verse a jump landed on, or of the ayah
 * being recited) changes and is out of sight, it is brought just under that space.
 */
@Composable
internal fun PageScroll(page: ScrolledPage, viewport: Int, focus: LineSpan?, content: @Composable () -> Unit) {
    val state = rememberScrollState()
    val top = with(LocalDensity.current) { page.top.toPx() }
    LaunchedEffect(focus, viewport) {
        if (focus == null) return@LaunchedEffect
        val seen = focus.top >= state.value && top + focus.top + focus.height <= state.value + viewport
        if (!seen) state.animateScrollTo((focus.top - focus.height * LINE_ABOVE).roundToInt().coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize().verticalScroll(state)) {
        Spacer(Modifier.height(page.top))
        content()
        page.foot()
    }
}

/** How much of the line above shows when a line is brought into sight, so the reader sees where it is. */
private const val LINE_ABOVE = 0.25f

/** Whether a bar over a scrolled page shows: gone while reading down, back as soon as the reader scrolls up. */
@Stable
class BarOverPage : NestedScrollConnection {
    var shown by mutableStateOf(true)
        private set

    fun show() {
        shown = true
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed.y < 0f) shown = false
        if (consumed.y > 0f || available.y > 0f) shown = true
        return Offset.Zero
    }
}

/** Slides [content], a bar at the top of the screen, in and out with [shown]. */
@Composable
fun SlidingTopBar(shown: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = slideInVertically(tween(Durations.standard, easing = Easings.decelerate)) { -it },
        exit = slideOutVertically(tween(Durations.standard, easing = Easings.accelerate)) { -it },
    ) { content() }
}
