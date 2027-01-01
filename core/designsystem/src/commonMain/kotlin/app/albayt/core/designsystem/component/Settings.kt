package app.albayt.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import kotlin.math.roundToInt
import app.albayt.core.designsystem.tokens.Size as Sizes

/**
 * A slider over a few steps (the board's `.sld`, «حجم الخط»): a `surface2` track 4 high, filled in `text` from its
 * start to a round `text` thumb of 20, in a target 48 high. A tap or a drag moves the thumb to the nearest of
 * [steps] places. [label] is what it changes and [valueText] the chosen value, both spoken; a screen reader moves it
 * a step at a time. With [stops] each place is marked on the track (G8).
 */
@Composable
fun StepSlider(
    steps: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    stops: Boolean = false,
) {
    require(steps >= 2) { "A slider needs two places at least" }
    val colors = AppTheme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val last = steps - 1
    val choose by rememberUpdatedState(onSelect)

    // The step under a point of the track: the start side is the first step, on either reading direction.
    fun stepAt(x: Float, width: Float): Int {
        val along = if (rtl) width - x else x
        return (along / width * last).roundToInt().coerceIn(0, last)
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.s6)
            .height(Sizes.tapTarget)
            .semantics {
                contentDescription = label
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..last.toFloat(), last - 1)
                setProgress { value ->
                    choose(value.roundToInt().coerceIn(0, last))
                    true
                }
            }
            .pointerInput(steps, rtl) { detectTapGestures { choose(stepAt(it.x, size.width.toFloat())) } }
            .pointerInput(steps, rtl) {
                detectHorizontalDragGestures { change, _ -> choose(stepAt(change.position.x, size.width.toFloat())) }
            },
    ) {
        val track = BoardMeasure.sliderTrack.toPx()
        val thumb = BoardMeasure.sliderThumb.toPx() / 2
        val top = (size.height - track) / 2
        val round = CornerRadius(track / 2)
        // The thumb's centre stays inside the track by its own half, so it never leaves the slider.
        val along = thumb + (size.width - 2 * thumb) * selected / last
        val x = if (rtl) size.width - along else along
        drawRoundRect(colors.surface2, Offset(0f, top), Size(size.width, track), round)
        val from = if (rtl) x else 0f
        val filled = if (rtl) size.width - x else x
        drawRoundRect(colors.text, Offset(from, top), Size(filled, track), round)
        drawCircle(colors.text, thumb, Offset(x, size.height / 2))
        if (stops) {
            repeat(steps) { step ->
                val at = (thumb + (size.width - 2 * thumb) * step / last).let { if (rtl) size.width - it else it }
                val under = if (step <= selected) colors.bg else colors.textMuted
                drawCircle(under, BoardMeasure.sliderStop.toPx() / 2, Offset(at, size.height / 2))
            }
        }
    }
}

/**
 * A turning ring (the board's `.spin`): something is being asked for and the answer is not here yet. A `lineSoft`
 * ring with a quarter of it in `text`, turning once every 1.6 s; with [still] (reduced motion) it does not turn.
 * Decorative: the words beside it say what is happening. Around the play button it is drawn larger ([diameter])
 * with the ring token's [line].
 */
@Composable
fun TurningRing(
    modifier: Modifier = Modifier,
    still: Boolean = false,
    diameter: Dp = BoardMeasure.ring,
    line: Dp = BoardMeasure.ringLine,
) {
    val colors = AppTheme.colors
    val turn = if (still) {
        0f
    } else {
        val turning = rememberInfiniteTransition()
        val degrees by turning.animateFloat(
            initialValue = 0f,
            targetValue = FULL_TURN,
            animationSpec = infiniteRepeatable(tween(Durations.onAirPulse, easing = LinearEasing)),
        )
        degrees
    }
    Canvas(modifier.size(diameter)) {
        val width = line.toPx()
        val inset = Offset(width / 2, width / 2)
        val box = Size(size.width - width, size.height - width)
        drawArc(colors.lineSoft, 0f, FULL_TURN, useCenter = false, topLeft = inset, size = box, style = Stroke(width))
        rotate(turn) {
            drawArc(
                color = colors.text,
                startAngle = TOP,
                sweepAngle = QUARTER,
                useCenter = false,
                topLeft = inset,
                size = box,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * The head of «عن البيت» (the board's A8): the mark on its tile of `accent`, [name] in `title` and [line] in `meta`
 * under it, centred.
 */
@Composable
fun MarkHead(name: String, line: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(BoardMeasure.markTile).background(colors.accent, RoundedCornerShape(Radius.bar)),
            contentAlignment = Alignment.Center,
        ) {
            BrandMark(BoardMeasure.markOnTile, colors.onAccent)
        }
        BasicText(
            name,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s8).semantics { heading() },
        )
        BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
    }
}

private const val FULL_TURN = 360f
private const val QUARTER = 90f

/** Twelve o'clock, where the board draws the ring's bright part starting. */
private const val TOP = -90f
