package app.albayt.core.designsystem.component

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings

/**
 * Whether the person asked the phone for less motion (docs/guides/copy-and-accessibility.md §5). The theme hands it
 * down, so that a small movement inside a component (a switch's thumb, a chip filling, a press) is still without
 * every screen passing the answer along. Components that take `reducedMotion` themselves keep doing so.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * A movement that takes [millis] (a motion token), or none at all when less motion was asked for: then the value is
 * simply there.
 */
@Composable
internal fun <T> movement(millis: Int, easing: Easing = Easings.standard): FiniteAnimationSpec<T> =
    movement(millis, easing, LocalReducedMotion.current)

internal fun <T> movement(millis: Int, easing: Easing, still: Boolean): FiniteAnimationSpec<T> =
    if (still) snap() else tween(millis, easing = easing)

/**
 * Turns the pages to [page] by itself, as the reader does when the recitation crosses to the next page: a slide in
 * the design's time for "a page sliding", or at once when [still].
 */
suspend fun PagerState.turnTo(page: Int, still: Boolean) {
    if (still) {
        scrollToPage(page)
    } else {
        animateScrollToPage(page, animationSpec = movement(Durations.slow, Easings.standard, still = false))
    }
}

/** Brings [offset] into view the same way: in the design's time, or at once when [still]. */
internal suspend fun ScrollState.bringTo(offset: Int, still: Boolean) {
    if (still) {
        scrollTo(offset)
    } else {
        animateScrollTo(offset, movement(Durations.slow, Easings.standard, still = false))
    }
}
