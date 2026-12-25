package app.albayt.core.designsystem.component

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings

/**
 * How one page gives way to the next (owner, 24 December 2026; docs/specs/screens.md, "One page gives way to the
 * next"). The page that leaves goes first and quickly; the one that arrives then settles in with a short move. The
 * two are never seen through each other, and the whole change takes `motion.slow`, the design's time for a page.
 *
 * A deeper page lies towards the end of the line (the left, in Arabic): it comes from there and goes back there.
 * With reduced motion nothing moves and nothing fades.
 *
 * Each call gives a new transform: the navigation's display asks for one at every change.
 */
@Immutable
class PageChange internal constructor(private val endwards: Int, private val still: Boolean) {
    /** To a deeper page. */
    fun forward(): ContentTransform =
        if (still) {
            none()
        } else {
            (fadeIn(arriving()) + slideInHorizontally(arriving()) { endwards }) togetherWith fadeOut(leaving())
        }

    /** Back to the page before. */
    fun back(): ContentTransform =
        if (still) {
            none()
        } else {
            fadeIn(arriving()) togetherWith (fadeOut(leaving()) + slideOutHorizontally(leaving()) { endwards })
        }

    /**
     * Back under the finger (Android's back gesture, the iPhone's swipe from the edge): the page before is there at
     * once, underneath, and the page on top goes evenly as the finger moves, so that a person sees where they are
     * going and can change their mind.
     */
    fun backByHand(): ContentTransform =
        if (still) {
            none()
        } else {
            fadeIn(snap()) togetherWith (fadeOut(byHand()) + slideOutHorizontally(byHand()) { endwards })
        }
}

/** The app's [PageChange] for this screen's density and direction. */
@Composable
fun rememberPageChange(reducedMotion: Boolean): PageChange {
    val step = with(LocalDensity.current) { BoardMeasure.pageStep.roundToPx() }
    val direction = LocalLayoutDirection.current
    return remember(step, direction, reducedMotion) { PageChange(endwards(step, direction), reducedMotion) }
}

/** [step] towards the end of the line: to the left where the line runs from the right. */
internal fun endwards(step: Int, direction: LayoutDirection): Int =
    if (direction == LayoutDirection.Rtl) -step else step

private fun none(): ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/** The leaving page is gone in `fast`; the arriving one waits for that, then takes `base`: `slow` in all. */
private fun <T> leaving(): FiniteAnimationSpec<T> = tween(Durations.fast, easing = Easings.leaving)

private fun <T> arriving(): FiniteAnimationSpec<T> =
    tween(Durations.base, delayMillis = Durations.fast, easing = Easings.standard)

/** Under the finger the page follows evenly, over the whole of `slow`. */
private fun <T> byHand(): FiniteAnimationSpec<T> = tween(Durations.slow, easing = LinearEasing)
