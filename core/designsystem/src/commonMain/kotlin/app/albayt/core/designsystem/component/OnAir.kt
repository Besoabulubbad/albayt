package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import kotlinx.coroutines.delay

/**
 * The on-air dot by itself (the board's `.dot.pulse`): 8 across, in `accent`, beside the words that say what is on
 * air (R1's line, the head of the radio's card). It pulses once every 1.6 s. With [still], or when the theme says
 * that less motion was asked for ([LocalReducedMotion]), it is a still dot. Decorative: the words beside it say that
 * something is on air.
 */
@Composable
fun OnAirDot(modifier: Modifier = Modifier, still: Boolean = false) {
    val pulses = !still && !LocalReducedMotion.current
    var shows by remember(pulses) { mutableFloatStateOf(1f) }
    if (pulses) {
        // In steps, and not with every frame the screen can draw: a dot that is on for hours would otherwise have the
        // phone draw sixty times a second for as long. On a dot this small the steps are not seen.
        LaunchedEffect(Unit) {
            var step = 0
            while (true) {
                // On every second beat of a voice: a page that draws one of the two draws the other with it.
                delay(untilTheBeat(withFrameMillis { it }, PULSE_STEP))
                step = (step + 1) % (Durations.onAirPulse / PULSE_STEP.toInt())
                val turn = step * PULSE_STEP / (Durations.onAirPulse / 2f)
                shows = 1f - (1f - PULSE_LOW) * (if (turn <= 1f) turn else 2f - turn)
            }
        }
    }
    val accent = AppTheme.colors.accent
    Box(modifier.size(Measure.dot).graphicsLayer { alpha = shows }.background(accent, CircleShape))
}

/**
 * «مباشر» with the on-air dot (the board's `.livepill`): a `lineSoft` outline, the dot in `accent`, the word in
 * `meta` at weight 500. The dot pulses once every 1.6 s; with [still] (reduced motion) it is a still dot.
 *
 * [off], it says that nothing is heard now (`.livepill.off`; L6a's «انقطع الاتصال»): a `surface2` fill, the word in
 * `textMuted`, and no dot. The two differ by the dot and by their words, not by colour alone.
 */
@Composable
fun OnAirPill(label: String, modifier: Modifier = Modifier, still: Boolean = false, off: Boolean = false) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = modifier
            .then(if (off) Modifier.background(colors.surface2, shape) else Modifier)
            .border(Border.hairline, colors.lineSoft, shape)
            .padding(horizontal = Space.s10, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!off) OnAirDot(still = still)
        BasicText(
            text = label,
            style = AppTheme.text.meta.copy(
                color = if (off) colors.textMuted else colors.text,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

/**
 * The four small bars of a sound (the board's R2, and L3a's beside who is heard): 22 by 12, in `accent`, standing on
 * one line at four heights. The board draws them still, and so are they at the end of a station that is chosen.
 *
 * With [loudness] they are the voice that is heard (0 to 1, as it was measured; they ease it themselves, [easedVoice]):
 * four dots of `measure.voiceBarRest` in silence, the board's own drawing at the middle of a voice, and at the loudest
 * the tallest of them `measure.voiceBar` (K7), which is over their own room: nothing around them moves. It is read
 * where the bars are drawn and nowhere else, so a change of it draws these four again and composes nothing. With
 * reduced motion they are the board's.
 *
 * Decorative: the words beside them say what is heard.
 */
@Composable
fun OnAirBars(modifier: Modifier = Modifier, loudness: (() -> Float)? = null) {
    val accent = AppTheme.colors.accent
    val voice = if (loudness == null || LocalReducedMotion.current) null else easedVoice(loudness)
    Canvas(modifier.size(BARS_WIDTH, BARS_HEIGHT).graphicsLayer()) {
        val unit = size.height / BARS_BOX
        val round = CornerRadius(BAR_WIDTH / 2 * unit)
        val level = voice?.invoke() ?: MIDDLE_OF_A_VOICE
        val loudest = Measure.voiceBar.toPx() / unit
        BAR_HEIGHTS.forEachIndexed { index, drawn ->
            val height = barHeight(drawn, level, loudest)
            drawRoundRect(
                color = accent,
                topLeft = Offset((BAR_FIRST + index * BAR_PITCH) * unit, (BARS_BOX - height) * unit),
                size = Size(BAR_WIDTH * unit, height * unit),
                cornerRadius = round,
            )
        }
    }
}

/**
 * How tall a bar the board draws [drawn] tall stands at [loudness]: as wide as it is in silence, which is a dot; as
 * drawn at the middle of a voice; and at its loudest as much taller as takes the tallest of the four to [loudest],
 * each by its own share, so that the four are bars of a voice still and not one block.
 */
internal fun barHeight(drawn: Float, loudness: Float, loudest: Float): Float {
    val level = loudness.coerceIn(0f, 1f)
    val upper = level - MIDDLE_OF_A_VOICE
    return if (upper <= 0f) {
        BAR_WIDTH + (drawn - BAR_WIDTH) * (level / MIDDLE_OF_A_VOICE)
    } else {
        drawn + drawn * (loudest / BARS_BOX - 1f) * (upper / (1f - MIDDLE_OF_A_VOICE))
    }
}

/** The loudness at which the bars are the board's drawing of them. */
private const val MIDDLE_OF_A_VOICE = 0.5f

/** The on-air dot's pulse goes in steps of this, in milliseconds: twelve and a half in a second. */
private const val PULSE_STEP = 2 * VOICE_BEAT

/** How faint the on-air dot gets at the low point of its pulse (the board's `@keyframes pl`). */
private const val PULSE_LOW = 0.3f

/** R2: the room the four bars take. */
private val BARS_WIDTH: Dp = 22.dp
internal val BARS_HEIGHT: Dp = 12.dp

/** R2's drawing, in its own box of 22 by 12: each bar is 3 wide, the first 1 from the side, one every 5. */
private const val BARS_BOX = 12f
private const val BAR_WIDTH = 3f
private const val BAR_FIRST = 1f
private const val BAR_PITCH = 5f
private val BAR_HEIGHTS = listOf(5f, 11f, 7f, 12f)
