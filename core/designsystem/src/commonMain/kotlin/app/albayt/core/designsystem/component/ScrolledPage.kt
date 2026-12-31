package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * A page that fills its width and is scrolled down to be read where it is taller than its room (a phone on its side;
 * owner, 2026-12-22). [top] stays free above the page, for a bar over it; [head] is the page's own line over its first
 * line, and [foot] follows its last line. Both scroll with the page.
 *
 * [upright]: the page of an upright phone whose room is not its own to keep, since what stands under it comes and goes
 * (a live's reciter). Its height is its width's alone, so nothing that takes from its room makes its letters smaller,
 * draws its words apart or moves them. Its lines stand as close as the printed page's own, to have the most of them in
 * sight; in a room taller than the page, [foot] stands at the room's bottom.
 *
 * [toShown]: the page opens at the ayah that is shown ([PrintedLine.Words.shown]), as it does at one that is lit.
 */
class ScrolledPage(
    val top: Dp,
    val head: @Composable () -> Unit = {},
    val upright: Boolean = false,
    val toShown: Boolean = false,
    val foot: @Composable () -> Unit,
) {
    /** This page with [head] over its first line. */
    fun headed(head: @Composable () -> Unit) = ScrolledPage(top, head, upright, toShown, foot)
}

/** Where a line is on its page, in pixels. */
internal data class LineSpan(val top: Float, val height: Float)

/** What a page is brought to: [first], a line, and how many lines from it on are to be in sight with it. */
internal data class PageFocus(val first: LineSpan, val lines: Int = 1)

/**
 * Scrolls [content] under [page]'s free space and its head. When [focus] (the line of the verse a jump landed on, or
 * of the ayah being recited; or a shown ayah, whole) changes and is not all in sight, it is brought just under that
 * space.
 *
 * [nudged], the line of a word its reader was nudged at, is brought into sight as it comes, with the line before it
 * whole over it: what tells him of it may lie over the top of the page. When it goes nothing moves, since he reads on
 * from there.
 */
@Composable
internal fun PageScroll(
    page: ScrolledPage,
    viewport: Int,
    focus: PageFocus?,
    nudged: LineSpan? = null,
    content: @Composable () -> Unit,
) {
    val state = rememberScrollState()
    val top = with(LocalDensity.current) { page.top.toPx() }
    // How far the page's first line is under the free space: the height of its head, once that has been laid out.
    var head by remember { mutableStateOf<Int?>(null) }
    val still = LocalReducedMotion.current
    // An upright page stays where it is when its room changes, and where its reader has moved it to: only another line
    // in focus moves it, and not the same one lit again, after a while or when he comes back to the page.
    var broughtTo by rememberSaveable { mutableStateOf<Float?>(null) }
    LaunchedEffect(focus, if (page.upright) null else viewport) {
        val first = focus?.first
        if (first == null || page.upright && first.top == broughtTo) return@LaunchedEffect
        broughtTo = first.top
        val line = snapshotFlow { head }.filterNotNull().first() + first.top
        val seen = line >= state.value && top + line + first.height * focus.lines <= state.value + viewport
        if (!seen) state.bringTo((line - first.height * LINE_ABOVE).roundToInt().coerceAtLeast(0), still)
    }
    LaunchedEffect(nudged) {
        val called = nudged ?: return@LaunchedEffect
        val line = snapshotFlow { head }.filterNotNull().first() + called.top
        val before = (line - called.height).roundToInt().coerceAtLeast(0)
        if (before < state.value || top + line + called.height > state.value + viewport) state.bringTo(before, still)
    }
    val room = with(LocalDensity.current) { viewport.toDp() }
    Column(Modifier.fillMaxSize().verticalScroll(state)) {
        Column(
            Modifier.fillMaxWidth().then(if (page.upright) Modifier.heightIn(min = room) else Modifier),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Spacer(Modifier.height(page.top))
                Box(Modifier.onSizeChanged { head = it.height }) { page.head() }
                content()
            }
            Column { page.foot() }
        }
    }
}

/** How much of the line above shows when a line is brought into sight, so the reader sees where it is. */
private const val LINE_ABOVE = 0.25f
