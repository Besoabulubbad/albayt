package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Shares
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Where a [Dial] stands, which gives its size and its drawing. */
enum class DialSize {
    /** The radio's own page (the board's R1): 176 across, its button about 74. */
    Page,

    /** The widget (G1): 76 across. */
    Widget,

    /** The radio's card on the ذِكر page (W2c): 64 across. */
    Card,
}

/** What a [Dial] shows. The caller says which; the dial decides nothing. */
enum class DialState {
    /** Nothing plays: the button is the play. */
    Stopped,

    /** The station is heard: the button is the two bars, as the board draws it. */
    Playing,

    /** The wish is to play and no sound comes yet: the two bars, with a ring turning around the button. */
    Loading,

    /** The station cannot be reached (no connection): the whole dial is faded and its button does nothing. */
    Off,
}

/**
 * What a [Dial]'s button says aloud, from the caller's strings: [play] and [stop] name what a press does, [loading]
 * is its state while no sound comes, and [off] its state while the station cannot be reached.
 */
data class DialLabels(val play: String, val stop: String, val loading: String, val off: String)

/**
 * The radio's dial (design v10 R1, W2c, G1; `ICONS.md`: "drawn for the app"): a thin ring with ticks inside it, one
 * mark in `accent`, and in its middle the one round button that plays or stops, in `text`.
 *
 * - **Its button** is the only part that answers a touch. It is its own target, never smaller than 48: at the
 *   card's size the disc is 37 inside a target of 48. Its glyph is what a press does: the play, or the two bars
 *   while the station plays or is being fetched. (The board draws the two bars on R1 and the card, and a square on
 *   the iPhone's lock screen; which it is to be is still open, the map of stage 4, point 22.)
 * - **Loading:** a ring turns around the button, a gap away from it, as around the play button of the player bar
 *   and the dock (design request 4 of round 4, "meanwhile"), and a screen reader hears [DialLabels.loading] as the
 *   button's state. With [still], or when the theme says that less motion was asked for ([LocalReducedMotion]), the
 *   ring does not turn. Nothing else on the dial ever moves.
 * - **Off:** the whole dial at `share.faded`, with the play and without its accent mark (E3); the button is not
 *   pressable and says [DialLabels.off].
 * - **A screen reader** meets the button alone. The ring, the ticks and the mark are a drawing and say nothing; the
 *   mark stands where the board draws it and marks nothing (point 24).
 * - **Text size:** the dial holds no words, so it keeps its size at every text size. **Direction:** it is a
 *   drawing, not an arrow, and is the same in both directions.
 *
 * The board draws the dial two ways. R1, the widget and E3 share one rule: 36 ticks, every third one long, an
 * accent dot, a button of 0.42 of the dial. The card of W2c, and of the six other frames that show the ذِكر page
 * with a connection, has 24 ticks with every sixth long, one thick accent tick, and a larger button (37 of 64).
 * The card follows W2c, the frame the board marks "build now"; from E3 it takes what E3 alone shows, the dial off.
 */
@Composable
fun Dial(
    state: DialState,
    labels: DialLabels,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: DialSize = DialSize.Page,
    still: Boolean = false,
) {
    val colors = AppTheme.colors
    val drawing = size.drawing()
    val loading = state == DialState.Loading
    val off = state == DialState.Off
    // The glyph is cut out of the button in the colour of the ground the dial stands on: the card's or the page's.
    val ground = if (size == DialSize.Card) colors.surface else colors.bg
    val ring = if (size == DialSize.Card) colors.line else colors.lineSoft
    val loadingRing = drawing.button + Border.ring * RING_PARTS
    Box(
        modifier.size(drawing.diameter).alpha(if (off) Shares.faded else 1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            // `size` here is the drawing's own room, not the dial's size above.
            val edge = this.size.minDimension / 2
            drawCircle(ring, radius = edge - RING_INSET.toPx(), style = Stroke(Border.hairline.toPx()))
            // While the ring turns around the button, no tick reaches into its room.
            ticks(drawing, colors.line, clear = if (loading) loadingRing.toPx() / 2 else 0f)
            if (!off) mark(drawing, colors.accent)
        }
        val rest = still || LocalReducedMotion.current
        DialButton(state, labels, drawing, DialInks(colors.text, ground), onClick, loadingRing, rest)
    }
}

/** The button's two colours: its [disc], and the [glyph] on it. */
private class DialInks(val disc: Color, val glyph: Color)

@Composable
private fun DialButton(
    state: DialState,
    labels: DialLabels,
    drawing: DialDrawing,
    inks: DialInks,
    onClick: () -> Unit,
    loadingRing: Dp,
    still: Boolean,
) {
    val bars = state == DialState.Playing || state == DialState.Loading
    TouchTarget(
        Modifier
            .semantics {
                contentDescription = if (bars) labels.stop else labels.play
                when (state) {
                    DialState.Loading -> stateDescription = labels.loading
                    DialState.Off -> stateDescription = labels.off
                    DialState.Stopped, DialState.Playing -> Unit
                }
            }
            .tappable(CircleShape, Role.Button, onClick, enabled = state != DialState.Off),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (state == DialState.Loading) TurningRing(still = still, diameter = loadingRing, line = Border.ring)
            Canvas(Modifier.size(drawing.button)) {
                drawCircle(inks.disc)
                glyph(bars, inks.glyph, drawing.glyph.toPx())
            }
        }
    }
}

/** The ticks, from [DialDrawing.tickInset] inwards, clockwise from three o'clock; none reaches inside [clear]. */
private fun DrawScope.ticks(drawing: DialDrawing, color: Color, clear: Float) {
    val outer = size.minDimension / 2 - drawing.tickInset.toPx()
    val width = Border.hairline.toPx()
    repeat(drawing.ticks) { index ->
        val long = index % drawing.longEvery == 0
        val inner = maxOf(outer - (if (long) LONG_TICK else SHORT_TICK).toPx(), clear)
        val angle = FULL_TURN * index / drawing.ticks
        drawLine(color, around(outer, angle), around(inner, angle), width)
    }
}

/** The one mark in `accent`: a dot inside the ring (R1, G1), or one tick drawn thick (W2c). */
private fun DrawScope.mark(drawing: DialDrawing, accent: Color) {
    val edge = size.minDimension / 2
    when (val mark = drawing.mark) {
        is DialMark.Dot -> drawCircle(accent, mark.radius.toPx(), around(edge - DOT_INSET.toPx(), DOT_ANGLE))
        is DialMark.Tick -> {
            val outer = edge - drawing.tickInset.toPx()
            val angle = FULL_TURN * mark.index / drawing.ticks
            drawLine(accent, around(outer, angle), around(outer - SHORT_TICK.toPx(), angle), mark.width.toPx())
        }
    }
}

/** The play, or the two bars, filled, in the board's own box of 24 drawn [box] wide in the middle of the button. */
internal fun DrawScope.glyph(bars: Boolean, color: Color, box: Float) {
    val unit = box / GLYPH_BOX
    val corner = Offset((size.width - box) / 2, (size.height - box) / 2)
    fun at(x: Float, y: Float) = Offset(corner.x + x * unit, corner.y + y * unit)
    if (bars) {
        val bar = Size(BAR * unit, (GLYPH_BOTTOM - GLYPH_TOP) * unit)
        drawRect(color, at(GLYPH_START, GLYPH_TOP), bar)
        drawRect(color, at(SECOND_BAR, GLYPH_TOP), bar)
    } else {
        val play = Path().apply {
            at(GLYPH_START, GLYPH_TOP).let { moveTo(it.x, it.y) }
            at(PLAY_TIP, GLYPH_BOX / 2).let { lineTo(it.x, it.y) }
            at(GLYPH_START, GLYPH_BOTTOM).let { lineTo(it.x, it.y) }
            close()
        }
        drawPath(play, color)
    }
}

/** The point [distance] from the middle at [degrees], counted clockwise from three o'clock as the board's lines are. */
private fun DrawScope.around(distance: Float, degrees: Float): Offset {
    val angle = degrees * PI / HALF_TURN
    return Offset(center.x + distance * cos(angle).toFloat(), center.y + distance * sin(angle).toFloat())
}

/** The accent mark of a dial. */
private sealed interface DialMark {
    class Dot(val radius: Dp) : DialMark

    class Tick(val index: Int, val width: Dp) : DialMark
}

/** One of the board's drawings of the dial, in its own measures. */
private class DialDrawing(
    val diameter: Dp,
    val ticks: Int,
    val longEvery: Int,
    val tickInset: Dp,
    val button: Dp,
    val glyph: Dp,
    val mark: DialMark,
)

private fun DialSize.drawing(): DialDrawing = when (this) {
    DialSize.Page -> PageDial
    DialSize.Widget -> WidgetDial
    DialSize.Card -> CardDial
}

/** R1: 176 across; 36 ticks from 3 inside the edge; a dot of 4.9; a button of 73.9 with a glyph of 39.9. */
private val PageDial = DialDrawing(
    diameter = 176.dp,
    ticks = 36,
    longEvery = 3,
    tickInset = 3.dp,
    button = 74.dp,
    glyph = 40.dp,
    mark = DialMark.Dot(radius = 4.9.dp),
)

/** G1: R1's dial at 76; its dot is 3, its button 31.9 with a glyph of 17.2. */
private val WidgetDial = DialDrawing(
    diameter = 76.dp,
    ticks = 36,
    longEvery = 3,
    tickInset = 3.dp,
    button = 32.dp,
    glyph = 17.dp,
    mark = DialMark.Dot(radius = 3.dp),
)

/**
 * W2c's card: 64 across; 24 ticks from 6 inside the edge; the tick at eleven o'clock (the twentieth from three
 * o'clock) drawn 2.4 thick in `accent`; a button of 37.2 with a glyph of 16.
 */
private val CardDial = DialDrawing(
    diameter = 64.dp,
    ticks = 24,
    longEvery = 6,
    tickInset = 6.dp,
    button = 37.dp,
    glyph = 16.dp,
    mark = DialMark.Tick(index = 20, width = 2.4.dp),
)

/** Every drawing: the ring's line runs 1 inside the edge; a long tick is 6 and a short one 3. */
private val RING_INSET: Dp = 1.dp
private val LONG_TICK: Dp = 6.dp
private val SHORT_TICK: Dp = 3.dp

/** R1 and G1: the accent dot's middle is 5 inside the edge, up and to the right, 38.45° above three o'clock. */
private val DOT_INSET: Dp = 5.dp
private const val DOT_ANGLE = -38.45f

/** The glyphs in the board's box of 24: from 7 to 17 across and 4 to 20 down; each bar is 3.5 wide. */
private const val GLYPH_BOX = 24f
private const val GLYPH_START = 7f
private const val GLYPH_TOP = 4f
private const val GLYPH_BOTTOM = 20f
private const val BAR = 3.5f
private const val SECOND_BAR = 13.5f
private const val PLAY_TIP = 20f

/** A gap and a line on each side of the button, as around the play button of the player bar. */
private const val RING_PARTS = 4

private const val FULL_TURN = 360f
private const val HALF_TURN = 180f
