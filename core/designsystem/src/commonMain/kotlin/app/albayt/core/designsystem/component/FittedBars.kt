package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.tokens.TextScales
import kotlin.math.roundToInt

/** Whether what is drawn here is a bar around a page that is fitted to its height ([BarsOfAFittedPage]). */
internal val LocalBarsHold = staticCompositionLocalOf { false }

/**
 * The bars around a Mushaf page that is [fitted] to its height (the answers, round 4, point 9): the bars give way,
 * not the page. Inside, a bar is as tall as it is at 100%, and its words grow with the person's text size only as
 * far as that height holds, to 130% (`textScale.mid`) at most. Every button keeps its whole target and its spoken
 * name. So the page has the same room at every text size.
 *
 * Bars whose height comes from their targets hold larger words as they are. Bars whose height comes from their
 * words give of the room around the words ([BarWords]).
 *
 * Around a page that is scrolled (a phone on its side) nothing is held: [fitted] is false there, and the bars
 * follow the text size like the rest of the app.
 */
@Composable
fun BarsOfAFittedPage(fitted: Boolean = true, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val held = remember(density, fitted) {
        if (fitted && density.fontScale > TextScales.mid) Density(density.density, TextScales.mid) else density
    }
    CompositionLocalProvider(LocalDensity provides held, LocalBarsHold provides fitted, content = content)
}

/**
 * Words of a bar with room [above] and [below] them, each of [words] one line of the bar at its style.
 *
 * Around a fitted page ([BarsOfAFittedPage]) the whole is as tall as it is at 100%: larger words take of the room
 * around them, above and below in the measure the two have, and grow no further than that room holds. They are
 * tried from the largest size down, a tenth at a time, and the largest that keeps the height is drawn. Where the
 * words need a line more than [words] names (a long title on a narrow phone), nothing is cut: the bar is as tall as
 * those lines make it at 100%, and the words are as large as that height holds.
 *
 * Anywhere else it is the plain room, and the bar grows with its words.
 */
@Composable
fun BarWords(
    words: List<TextStyle>,
    modifier: Modifier = Modifier,
    above: Dp = 0.dp,
    below: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    if (!LocalBarsHold.current || density.fontScale <= TextScales.min) {
        Box(modifier.padding(top = above, bottom = below)) { content() }
        return
    }
    val measurer = rememberTextMeasurer()
    // What the words take at 100%, as they are measured there: a line is as tall as its style says.
    val lines = remember(words, density.density) {
        val plain = Density(density.density, TextScales.min)
        words.sumOf { measurer.measure(" ", it, density = plain).size.height }
    }
    val sizes = remember(density.fontScale) { sizesDownFrom(density.fontScale) }
    SubcomposeLayout(modifier) { constraints ->
        val room = above.roundToPx() + below.roundToPx()
        val loose = constraints.copy(minHeight = 0)

        // A size is tried on words that are only measured: they are never placed, and say nothing to a screen reader.
        fun tried(size: Float): Int = subcompose(size) {
            CompositionLocalProvider(LocalDensity provides Density(density.density, size)) {
                Box(Modifier.clearAndSetSemantics {}) { content() }
            }
        }.single().measure(loose).height
        var holds = lines + room
        var size = sizes.first()
        var fits = false
        val heights = mutableMapOf<Float, Int>()
        // Most often the largest size fits the room, and no other is laid out.
        for (next in sizes) {
            heights[next] = tried(next)
            if (heights.getValue(next) <= holds) {
                size = next
                fits = true
                break
            }
        }
        if (!fits) {
            // Nothing held down to 100%: the words need more lines there, and that is the bar's height.
            holds = heights.getValue(sizes.last()) + room
            size = sizes.first { heights.getValue(it) <= holds }
        }
        val drawn = subcompose(DRAWN) {
            CompositionLocalProvider(LocalDensity provides Density(density.density, size)) { Box { content() } }
        }.single().measure(loose)
        val height = maxOf(holds, drawn.height)
        val free = height - drawn.height
        val top = if (room == 0) 0 else (free * above.toPx() / (above + below).toPx()).roundToInt()
        layout(drawn.width, height) { drawn.placeRelative(0, top) }
    }
}

/** The slot of the words that are drawn, beside the slots of the sizes that were tried. */
private const val DRAWN = "drawn"

/** The text sizes a bar's words are tried at, from [most] down to 100% a tenth at a time. */
private fun sizesDownFrom(most: Float): List<Float> = buildList {
    var steps = 0
    while (most - steps * SIZE_STEP > TextScales.min) {
        add(most - steps * SIZE_STEP)
        steps++
    }
    add(TextScales.min)
}

private const val SIZE_STEP = 0.1f
