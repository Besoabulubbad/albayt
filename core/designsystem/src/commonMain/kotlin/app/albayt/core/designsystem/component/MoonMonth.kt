package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import kotlin.math.ceil
import kotlin.math.max

/**
 * One night in a [MonthGrid]: its [number] as people read it, its moon ([lit], [waxing]), the [label] of a night
 * that has a name («البدر»), whether it is [tonight], and what a screen reader hears for it ([spoken]).
 */
data class MonthCell(
    val number: String,
    val lit: Float,
    val waxing: Boolean,
    val spoken: String,
    val label: String? = null,
    val tonight: Boolean = false,
)

/**
 * Every night of a month with its moon (the board's `.mgrid`, H5): six in a row, four from large text (150%), 2
 * apart and 14 from the screen's sides. A cell is at least 64 high with radius `inner`: the moon at 30, the night's
 * number in `meta`, and its name in `caption` where it has one. Tonight has an `accentInk` outline at 1.5 on
 * `surface`; the night chosen, [selected], is on `surface` too. Night 1 is at the start, so on the right in Arabic.
 * The moons are drawn without their light, which would run into the numbers.
 */
@Composable
fun MonthGrid(
    cells: List<MonthCell>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    southernSky: Boolean = false,
) {
    val columns = if (LocalDensity.current.fontScale >= TextScales.large) COLUMNS_LARGE_TEXT else COLUMNS
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.s14),
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        cells.chunked(columns).forEachIndexed { row, nights ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
                nights.forEachIndexed { column, cell ->
                    val index = row * columns + column
                    MonthCellBox(cell, index == selected, southernSky, { onSelect(index) }, Modifier.weight(1f))
                }
                // The last row keeps the others' columns.
                repeat(columns - nights.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MonthCellBox(
    cell: MonthCell,
    selected: Boolean,
    southernSky: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.inner)
    Column(
        modifier = modifier
            .heightIn(min = BoardMeasure.monthCell)
            .background(if (cell.tonight || selected) colors.surface else Color.Transparent, shape)
            .border(Border.strong, if (cell.tonight) colors.accentInk else Color.Transparent, shape)
            // The press stands before the words: words that clear what is under them would take the press with it.
            .tappable(shape, Role.Button, onClick)
            .clearAndSetSemantics {
                contentDescription = cell.spoken
                this.selected = selected
            }
            .padding(top = Space.s8, bottom = Space.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        MoonPhase(cell.lit, cell.waxing, BoardMeasure.monthMoon, southernSky = southernSky, light = false)
        BasicText(
            cell.number,
            style = AppTheme.text.meta.copy(color = colors.text),
            modifier = Modifier.padding(top = Space.s2),
        )
        // A night without a name keeps the line's room, so every cell is as tall as its neighbours.
        BasicText(
            cell.label.orEmpty(),
            style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            maxLines = 1,
        )
    }
}

/**
 * The card of the night chosen in a [MonthGrid] (H5): its [title] in `subhead`, a [line] under it in `meta`, and
 * its [facts] in `label` side by side, wrapping. It keeps 16 from the screen's sides. A screen reader is told when
 * it changes, since it changes with a tap elsewhere.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightCard(title: String, modifier: Modifier = Modifier, line: String? = null, facts: List<String> = emptyList()) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        if (line != null) {
            BasicText(
                line,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                modifier = Modifier.padding(top = Space.s2),
            )
        }
        if (facts.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = Space.s8),
                horizontalArrangement = Arrangement.spacedBy(Space.s16),
                verticalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                facts.forEach { fact -> BasicText(fact, style = AppTheme.text.label.copy(color = colors.text)) }
            }
        }
    }
}

/**
 * One fact on a row (the board's `.row.fct`, H6): at least 44 high, its [name] in `meta` at the start and its
 * [value] in `label` at the end. It sits in a [RowList], split from its neighbours by the caller's [Divider]. A
 * screen reader hears the two as one.
 */
@Composable
fun FactRow(name: String, value: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = BoardMeasure.factRow)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(name, style = AppTheme.text.meta.copy(color = colors.textMuted), modifier = Modifier.weight(1f))
        BasicText(value, style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.End))
    }
}

/** The words a [CrescentHorizon] carries, from the caller's strings. */
data class HorizonWords(
    /** Over the drawing: «الأفق الغربي عند غروب الشمس ، ٥:٤٨ م». */
    val title: String,
    /** Under the point the sun sets at: «مغرب الشمس ، ٢٤٤°». */
    val sunset: String,
    /** Beside the moon: «الهلال». */
    val crescent: String,
    /** A height on the scale: «٥°». */
    val degrees: (Int) -> String,
)

/**
 * The western horizon at sunset, to scale (the board's H6): the horizon, the sun half down at the point it sets at,
 * and the crescent at its real height ([altitude], in degrees) and its real place beside that point ([beside], in
 * degrees along the horizon, negative to the left), turned the way its lit edge faces ([tilt], degrees clockwise
 * from straight up). Dashed lines mark every 5° of height, as far up as the crescent needs and at least to 10°.
 *
 * - One degree is the same length up and along, so the picture is the sky as it will be seen.
 * - The sky is not mirrored in right-to-left layouts: left is left.
 * - The drawing grows and shrinks with the width it is given. Its words follow the text size up to 130%.
 * - It says nothing to a screen reader: the facts under it say all of it in words.
 */
@Composable
fun CrescentHorizon(
    altitude: Float,
    beside: Float,
    tilt: Float,
    words: HorizonWords,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The words in the drawing stop growing at 130%: beyond it they would leave no room for the sky.
    val held = (TextScales.mid / density.fontScale).coerceAtMost(1f)
    val quiet = AppTheme.text.caption.let { it.copy(color = colors.textMuted, fontSize = it.fontSize * held) }
    val top = max(LEAST_TOP, ceil((altitude + MOON / UNITS_PER_DEGREE) / STEP).toInt() * STEP).coerceAtMost(MOST_TOP)
    val height = ABOVE + top * UNITS_PER_DEGREE + BELOW
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(start = Space.s6, end = Space.s6, top = Space.s10, bottom = Space.s6),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            words.title,
            style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            modifier = Modifier.padding(bottom = Space.s2),
        )
        val labels = remember(words, top) { (STEP..top step STEP).associateWith(words.degrees) }
        Canvas(Modifier.fillMaxWidth().aspectRatio(WIDTH / height).clearAndSetSemantics {}) {
            val unit = size.width / WIDTH
            val horizon = (ABOVE + top * UNITS_PER_DEGREE) * unit
            val sky = Sky(unit, horizon, colors, measurer, quiet)
            labels.forEach { (degrees, label) -> sky.heightLine(this, degrees, label) }
            // The crescent to the left of the sunset point is the northern evening; to its right, the southern one.
            val sunsetAt = (if (beside <= 0f) SUNSET_X else WIDTH - SUNSET_X) * unit
            sky.sun(this, sunsetAt, words.sunset)
            sky.crescent(this, sunsetAt, altitude, beside, tilt, words.crescent)
        }
    }
}

/** The parts of a [CrescentHorizon], drawn in the board's own units ([unit] is one of its 328 across). */
private class Sky(
    private val unit: Float,
    private val horizon: Float,
    private val colors: AppPalette,
    private val measurer: TextMeasurer,
    private val quiet: TextStyle,
) {
    /** A dashed line at [degrees] of height, with its label at the start of the drawing. */
    fun heightLine(scope: DrawScope, degrees: Int, label: String) = with(scope) {
        val y = horizon - degrees * UNITS_PER_DEGREE * unit
        drawLine(
            colors.lineSoft,
            Offset(EDGE * unit, y),
            Offset((WIDTH - EDGE) * unit, y),
            strokeWidth = Border.hairline.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH * unit, GAP * unit)),
        )
        val text = measurer.measure(label, quiet)
        drawText(text, topLeft = Offset(LABEL_X * unit - text.size.width / 2f, y - text.size.height - unit))
    }

    /** The sun half down on the horizon at [at], the horizon itself, and the words under the sunset point. */
    fun sun(scope: DrawScope, at: Float, label: String) = with(scope) {
        val radius = SUN * unit
        drawArc(
            color = FixedColors.moonSun,
            startAngle = HALF_TURN,
            sweepAngle = HALF_TURN,
            useCenter = true,
            topLeft = Offset(at - radius, horizon - radius),
            size = Size(2 * radius, 2 * radius),
            alpha = SUN_ALPHA,
        )
        drawLine(
            colors.line,
            Offset(HORIZON_EDGE * unit, horizon),
            Offset((WIDTH - HORIZON_EDGE) * unit, horizon),
            strokeWidth = Border.strong.toPx(),
        )
        val text = measurer.measure(label, quiet)
        val left = (at - text.size.width / 2f).coerceIn(0f, size.width - text.size.width)
        drawText(text, topLeft = Offset(left, horizon + UNDER * unit))
    }

    /** The crescent at its height and its place beside the sunset point, with the line down to the horizon. */
    @Suppress("LongParameterList") // the crescent's three numbers, where the sun sets, and its word
    fun crescent(scope: DrawScope, sunsetAt: Float, altitude: Float, beside: Float, tilt: Float, label: String) =
        with(scope) {
            val radius = MOON * unit
            val centre = Offset(
                (sunsetAt + beside * UNITS_PER_DEGREE * unit).coerceIn(2 * radius, size.width - 2 * radius),
                horizon - altitude * UNITS_PER_DEGREE * unit,
            )
            if (centre.y + radius < horizon) {
                drawLine(
                    colors.line,
                    Offset(centre.x, centre.y + radius + GAP_UNDER_MOON * unit),
                    Offset(centre.x, horizon),
                    strokeWidth = Border.hairline.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH * unit, DROP_GAP * unit)),
                )
            }
            drawCircle(FixedColors.moonDark, radius, centre)
            drawCircle(colors.line, radius, centre, style = Stroke(Border.hairline.toPx()))
            // The crescent is drawn thicker than it is, to be seen at this size; its facing is the real one.
            rotate(tilt - QUARTER_TURN, centre) {
                drawPath(litShape(centre, radius, DRAWN_LIT, litOnRight = true), FixedColors.moonLit)
            }
            val text = measurer.measure(label, quiet.copy(color = colors.text))
            val leftOfMoon = centre.x - radius - LABEL_GAP * unit - text.size.width
            val left = if (leftOfMoon >= 0f) leftOfMoon else centre.x + radius + LABEL_GAP * unit
            drawText(text, topLeft = Offset(left, centre.y - text.size.height / 2f))
        }
}

private const val COLUMNS = 6
private const val COLUMNS_LARGE_TEXT = 4

// The horizon, in the units of the board's drawing: 328 across, and 9 to a degree both ways.
private const val WIDTH = 328f
private const val UNITS_PER_DEGREE = 9f
private const val ABOVE = 28f
private const val BELOW = 32f
private const val STEP = 5
private const val LEAST_TOP = 10
private const val MOST_TOP = 30
private const val SUNSET_X = 190f
private const val EDGE = 14f
private const val HORIZON_EDGE = 8f
private const val LABEL_X = 26f
private const val DASH = 2f
private const val GAP = 5f
private const val DROP_GAP = 3f
private const val GAP_UNDER_MOON = 3f
private const val SUN = 15f
private const val SUN_ALPHA = 0.85f
private const val MOON = 12f
private const val DRAWN_LIT = 0.14f
private const val UNDER = 6f
private const val LABEL_GAP = 8f
private const val HALF_TURN = 180f
private const val QUARTER_TURN = 90f
