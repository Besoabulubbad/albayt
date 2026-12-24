package app.albayt.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.albayt.core.designsystem.tokens.BoardTimes
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest

/**
 * A bar that hides and returns (the reader's top bar; design answers, B.6, and the board's Q2 and Z2). [content] fades
 * out and in with [shown], in `motion.base`; with [reducedMotion] it goes and comes at once.
 *
 * - **It takes no room of its own.** It lies over its place, and the caller keeps that place free whether the bar
 *   shows or not, so nothing under it moves when it goes.
 * - **Hidden is hidden at once:** from the moment [shown] is false, while it still fades, nothing in it can be
 *   pressed, focused or read. When it is gone, a touch on its place reaches what is under it.
 * - **Only its controls take a touch.** A touch on the bar between them reaches what is under it, as it does on the
 *   bar the reader had: a page under the bar is still scrolled from there.
 */
@Composable
fun HidingBar(
    shown: Boolean,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = fadeIn(if (reducedMotion) snap() else tween(Durations.base, easing = Easings.standard)),
        exit = fadeOut(if (reducedMotion) snap() else tween(Durations.base, easing = Easings.leaving)),
    ) {
        val leaving = if (shown) Modifier else Modifier.clearAndSetSemantics { }.focusProperties { canFocus = false }
        Box(leaving) {
            content()
            // Over the controls while the bar fades out, so a press meant for the page does not land on one.
            if (!shown) Box(Modifier.matchParentSize().takingTaps())
        }
    }
}

/**
 * The ground of a screen whose bar hides by itself (the reader; design answers, B.6). It holds the whole screen as
 * [content] and takes no touch from it.
 *
 * - **[onRest]** is called once nothing on it was touched for the design's 4 seconds, while [resting] (the bar shows
 *   and nothing holds it). Every touch starts the wait again, and it does not run while a finger is down.
 * - **[onTap]** is a tap that nothing on it took: the paper around the page's words and between them, the line over
 *   the page, the page bar, the place of a hidden bar. A tap is a finger that came down and went up where it was: one
 *   that moved, as when a page cannot be scrolled any further, is not a tap.
 */
@Composable
fun BarGround(
    resting: Boolean,
    onRest: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val rested by rememberUpdatedState(onRest)
    val tapped by rememberUpdatedState(onTap)
    // Whether a finger is down, told again with every touch. It is kept out of what is drawn: a finger that moves
    // draws nothing again.
    val touches = remember {
        MutableSharedFlow<Boolean>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST).apply { tryEmit(false) }
    }
    LaunchedEffect(resting) {
        if (!resting) return@LaunchedEffect
        touches.collectLatest { down ->
            if (down) return@collectLatest
            delay(BoardTimes.barsRest)
            rested()
        }
    }
    Box(
        modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // Seen before anything on the ground takes it, and left to it.
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        touches.tryEmit(event.changes.any { it.pressed })
                    }
                }
            }
            .pointerInput(Unit) { detectStillTaps { tapped() } },
        content = content,
    )
}

/** Tells of each tap that nothing took: one finger, down and up within the touch slop of where it came down. */
private suspend fun PointerInputScope.detectStillTaps(onTap: () -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    while (true) {
        val event = awaitPointerEvent()
        val finger = event.changes.singleOrNull { it.id == down.id } ?: return@awaitEachGesture
        val moved = (finger.position - down.position).getDistance() > viewConfiguration.touchSlop
        if (finger.isConsumed || moved || event.changes.size > 1) return@awaitEachGesture
        if (finger.changedToUp()) {
            finger.consume()
            onTap()
            return@awaitEachGesture
        }
    }
}

/** Takes the taps on it, so they do not reach what is under it. */
internal fun Modifier.takingTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }
