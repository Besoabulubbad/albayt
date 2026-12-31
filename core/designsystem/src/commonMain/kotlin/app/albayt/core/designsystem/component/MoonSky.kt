package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * The drawings of the moon read against the sun and the stars (the board's H8 and H9). Each is drawn in the board's
 * own units, 328 across, and grows and shrinks with the width it is given. Their words follow the text size up to
 * 130%; the two drawings that are lines of words around a strip ([DayUpLine], [StarRoad]) grow taller with their
 * words, and words that would run into each other are moved apart. The sky is not mirrored in right-to-left
 * layouts. None says anything to a screen reader: the sentence under each says it in words.
 */

/** A card that holds a drawing with its title over it and its words under it (the board's `.card` on H8 and H9). */
@Composable
fun DrawingCard(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    text: String? = null,
    drawing: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(start = Space.s6, end = Space.s6, top = Space.s12, bottom = Space.s8),
    ) {
        val inner = Modifier.padding(horizontal = Space.s10)
        BasicText(
            title,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = inner.semantics { heading() },
        )
        if (note != null) {
            BasicText(
                note,
                style = AppTheme.text.caption.copy(color = colors.textMuted),
                modifier = inner,
            )
        }
        drawing()
        if (text != null) BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted), modifier = inner)
    }
}

/** The words of a drawing: `caption`, held at 130% of the text size, in [color]. */
@Composable
internal fun drawingText(color: Color): TextStyle {
    val held = (TextScales.mid / LocalDensity.current.fontScale).coerceAtMost(1f)
    return AppTheme.text.caption.let { it.copy(color = color, fontSize = it.fontSize * held) }
}

private fun DrawScope.words(measurer: TextMeasurer, text: String, style: TextStyle, centre: Float, top: Float) {
    val laid = measurer.measure(text, style)
    val left = (centre - laid.size.width / 2f).coerceIn(0f, (size.width - laid.size.width).coerceAtLeast(0f))
    drawText(laid, topLeft = Offset(left, top))
}

/**
 * Where words that share a line begin, so that none runs into another or out of the drawing: each is centred on its
 * place ([centres]) where there is room, and otherwise moved just far enough. In the order given.
 */
private fun spread(centres: List<Float>, widths: List<Float>, total: Float, gap: Float): List<Float> {
    val order = centres.indices.sortedBy { centres[it] }
    val lefts = FloatArray(centres.size)
    var edge = 0f
    order.forEach { index ->
        lefts[index] = (centres[index] - widths[index] / 2).coerceAtLeast(edge)
        edge = lefts[index] + widths[index] + gap
    }
    edge = total
    order.asReversed().forEach { index ->
        lefts[index] = lefts[index].coerceAtMost(edge - widths[index]).coerceAtLeast(0f)
        edge = lefts[index] - gap
    }
    return lefts.toList()
}

/** Words laid on one line of a drawing, moved apart where they would meet. */
private fun DrawScope.line(laid: List<TextLayoutResult>, centres: List<Float>, top: Float, gap: Float) {
    val lefts = spread(centres, laid.map { it.size.width.toFloat() }, size.width, gap)
    laid.forEachIndexed { index, words -> drawText(words, topLeft = Offset(lefts[index], top)) }
}

/**
 * A drawing as tall as its words need: [plan] lays it out for a width, [height] says how tall that came, and [draw]
 * draws it. The plan is made once to measure and once to draw.
 */
@Composable
private fun <P> PlannedDrawing(
    plan: (width: Float) -> P,
    height: (P) -> Float,
    modifier: Modifier = Modifier,
    draw: DrawScope.(P) -> Unit,
) {
    Spacer(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
            .layout { measurable, constraints ->
                val width = constraints.maxWidth
                val tall = ceil(height(plan(width.toFloat()))).toInt()
                val placeable = measurable.measure(Constraints.fixed(width, tall))
                layout(width, tall) { placeable.place(0, 0) }
            }
            .drawWithCache {
                val planned = plan(size.width)
                onDrawBehind { draw(planned) }
            },
    )
}

// ---- When each is up (H8)

/** A stretch of a day's line, as parts of the whole from its start (0) to its end (1). */
data class DaySpan(val from: Float, val until: Float)

/** A moment on a day's line, at [at] of the whole, with the word that names it («شروق القمر»). */
data class DayMark(val at: Float, val label: String)

/**
 * One line of a day, read from the right (the board's first drawing on H8): the sun's stretches above the horizon in
 * `moonSun` on a `surface2` track, the moon's in `moonLit` over it, a tick at every quarter, the moon's moments
 * named above and the sun's below, and [middle] under the middle of the line («منتصف الليل»).
 */
@Composable
fun DayUpLine(
    sun: List<DaySpan>,
    moon: List<DaySpan>,
    moonMarks: List<DayMark>,
    sunMarks: List<DayMark>,
    middle: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    PlannedDrawing(
        plan = { width -> DayPlan(width / WIDTH, measurer.measure(middle, quiet).size.height.toFloat()) },
        height = { it.height },
        modifier = modifier,
    ) { plan ->
        val unit = plan.unit

        // The day begins at the right, where an Arabic line begins.
        fun x(part: Float) = (DAY_END - DAY_LENGTH * part.coerceIn(0f, 1f)) * unit
        fun bar(span: DaySpan, top: Float, color: Color) {
            val right = x(span.from)
            val left = x(span.until)
            drawRoundRect(
                color,
                topLeft = Offset(left, top),
                size = Size(right - left, DAY_BAR * unit),
                cornerRadius = CornerRadius(DAY_BAR / 2 * unit),
            )
        }
        bar(DaySpan(0f, 1f), plan.sunBar, colors.surface2)
        sun.forEach { bar(it, plan.sunBar, FixedColors.moonSun) }
        moon.forEach { bar(it, plan.moonBar, FixedColors.moonLit) }
        for (quarter in 0..QUARTERS) {
            val at = x(quarter / QUARTERS.toFloat())
            drawLine(
                colors.line,
                Offset(at, plan.ticks),
                Offset(at, plan.ticks + DAY_TICK * unit),
                Border.hairline.toPx(),
            )
        }
        val gap = WORD_GAP * unit
        line(moonMarks.map { measurer.measure(it.label, quiet) }, moonMarks.map { x(it.at) }, 0f, gap)
        line(sunMarks.map { measurer.measure(it.label, quiet) }, sunMarks.map { x(it.at) }, plan.sunWords, gap)
        words(measurer, middle, quiet, x(HALF), plan.middle)
    }
}

/**
 * Where the lines of [DayUpLine] lie, from the top: the moon's words, its bar, the sun's bar, the ticks, the sun's
 * words and the middle's. At the board's own text size these are the board's places; larger words push what is
 * under them down.
 */
private class DayPlan(val unit: Float, line: Float) {
    val moonBar = maxOf(MOON_BAR_TOP * unit, line + WORD_GAP * unit / 2)
    val sunBar = moonBar + (SUN_BAR_TOP - MOON_BAR_TOP) * unit
    val ticks = sunBar + (TICK_TOP - SUN_BAR_TOP) * unit
    val sunWords = sunBar + (SUN_WORDS_TOP - SUN_BAR_TOP) * unit
    val middle = sunWords + maxOf((MIDDLE_TOP - SUN_WORDS_TOP) * unit, line)
    val height = middle + maxOf((DAY_HEIGHT - MIDDLE_TOP) * unit, line + WORD_GAP * unit / 2)
}

// ---- The sky from above (H8)

/** A point of the sky: its direction in degrees from north, clockwise, and its height in degrees. */
data class SkyPoint(val azimuth: Float, val altitude: Float)

/** One body's path across the sky from above: its points from rise to set, and the words at its highest. */
data class SkyTrack(val points: List<SkyPoint>, val top: String? = null)

/** The words around the sky from above: the four directions, and the names under it. */
data class SkyWords(
    val north: String,
    val south: String,
    val east: String,
    val west: String,
    val moon: String,
    val sun: String,
    val summerSun: String,
)

/**
 * The sky seen from above (the board's second drawing on H8): the circle is the horizon and its middle is the point
 * overhead, so a path near the middle is a high one. North is up and east is on the right. The [moon]'s path is in
 * `moonLit`, the [sun]'s in `moonSun`, and the sun's on the longest day ([summerSun]) dashed in `moonSummerSun`.
 * Dots on the circle mark where each rises and sets; a dot and its words mark the highest of each. Under the
 * drawing the three are named.
 */
@Composable
fun SkyFromAbove(moon: SkyTrack, sun: SkyTrack, summerSun: SkyTrack, words: SkyWords, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    val plain = drawingText(colors.text)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(WIDTH / SKY_HEIGHT).clearAndSetSemantics {}) {
            val unit = size.width / WIDTH
            val centre = Offset(SKY_X * unit, SKY_Y * unit)
            val radius = SKY_RADIUS * unit
            fun place(point: SkyPoint): Offset {
                val away = radius * (QUARTER_TURN - point.altitude.coerceIn(0f, QUARTER_TURN)) / QUARTER_TURN
                val turn = point.azimuth * RADIANS
                return Offset(centre.x + away * sin(turn), centre.y - away * cos(turn))
            }
            drawCircle(colors.bg, radius, centre)
            drawCircle(colors.line, radius, centre, style = Stroke(Border.hairline.toPx()))
            for (hour in 0 until HOURS) {
                val turn = hour * (FULL_TURN / HOURS) * RADIANS
                val edge = Offset(centre.x + radius * sin(turn), centre.y - radius * cos(turn))
                val inner = radius - SKY_TICK * unit
                drawLine(
                    colors.line,
                    edge,
                    Offset(centre.x + inner * sin(turn), centre.y - inner * cos(turn)),
                    Border.hairline.toPx(),
                )
            }
            words(measurer, words.north, quiet, centre.x, SKY_NORTH_TOP * unit)
            words(measurer, words.south, quiet, centre.x, SKY_SOUTH_TOP * unit)
            val side = measurer.measure(words.east, quiet).size.height / 2f
            words(measurer, words.east, quiet, SKY_EAST_X * unit, centre.y - side)
            words(measurer, words.west, quiet, (WIDTH - SKY_EAST_X) * unit, centre.y - side)
            fun track(track: SkyTrack, color: Color, dashed: Boolean) {
                if (track.points.size < 2) return
                val path = Path().apply {
                    track.points.forEachIndexed { index, point ->
                        val at = place(point)
                        if (index == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
                    }
                }
                val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(DASH * unit, DASH * unit)) else null
                drawPath(path, color, style = Stroke(Border.strong.toPx(), cap = StrokeCap.Round, pathEffect = effect))
            }
            track(summerSun, FixedColors.moonSummerSun, dashed = true)
            track(sun, FixedColors.moonSun, dashed = false)
            track(moon, FixedColors.moonLit, dashed = false)
            // The point overhead.
            val cross = SKY_CROSS * unit
            drawLine(colors.line, centre - Offset(cross, 0f), centre + Offset(cross, 0f), Border.hairline.toPx())
            drawLine(colors.line, centre - Offset(0f, cross), centre + Offset(0f, cross), Border.hairline.toPx())
            fun ends(track: SkyTrack, color: Color, wordsAbove: Boolean) {
                if (track.points.isEmpty()) return
                drawCircle(color, SKY_END * unit, place(track.points.first()))
                drawCircle(color, SKY_END * unit, place(track.points.last()))
                val highest = track.points.maxBy { it.altitude }
                val at = place(highest)
                drawCircle(color, SKY_TOP * unit, at)
                track.top?.let { label ->
                    val laid = measurer.measure(label, plain)
                    val above = at.y - SKY_TOP * unit - laid.size.height - unit
                    val top = if (wordsAbove) above else at.y + SKY_WORDS * unit
                    words(measurer, label, plain, at.x, top)
                }
            }
            ends(sun, FixedColors.moonSun, wordsAbove = false)
            ends(moon, FixedColors.moonLit, wordsAbove = true)
        }
        // The key to the drawing's colours is part of the drawing, which says nothing to a screen reader.
        FlowRow(
            Modifier.padding(top = Space.s2, bottom = Space.s6).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(Space.s16, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            Named(words.moon, FixedColors.moonLit)
            Named(words.sun, FixedColors.moonSun)
            Named(words.summerSun, FixedColors.moonSummerSun)
        }
    }
}

/** A colour of a drawing with the name of what it draws. */
@Composable
private fun Named(name: String, color: Color) = Row(
    horizontalArrangement = Arrangement.spacedBy(Space.s4),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(Space.s10).background(color, CircleShape))
    BasicText(name, style = AppTheme.text.caption.copy(color = AppTheme.colors.text), maxLines = 1)
}

// ---- Side by side (H8)

/**
 * Two things side by side under their names (the board's `.row.cmp`): [CompareHead] names the two columns once, and
 * each [CompareRow] gives one measure of both, its name in `meta` at the start, then the two values in `label`, each
 * in a column 74 wide. They sit in a [RowList], split by the caller's [Divider]. A screen reader hears each row whole
 * from what the row says («يشرق من ، القمر ٥٧° ، الشمس ١١٧°»), so the head is not read on its own.
 */
@Composable
fun CompareHead(first: String, second: String, modifier: Modifier = Modifier) {
    CompareCells(null, first, second, modifier.clearAndSetSemantics {})
}

/** One measure of the two things named by [CompareHead]. */
@Composable
fun CompareRow(name: String, first: String, second: String, says: String, modifier: Modifier = Modifier) {
    CompareCells(name, first, second, modifier.clearAndSetSemantics { contentDescription = says })
}

@Composable
private fun CompareCells(name: String?, first: String, second: String, modifier: Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = BoardMeasure.factRow)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            name.orEmpty(),
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.weight(1f),
        )
        val value = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center)
        BasicText(first, style = value, modifier = Modifier.width(BoardMeasure.compareColumn))
        BasicText(second, style = value, modifier = Modifier.width(BoardMeasure.compareColumn))
    }
}

// ---- How much later each night (H8)

/**
 * One bar of a [DelayBars]: its [minutes], the words over it ([value]) and under it ([label]), and what it says to a
 * screen reader ([says], «الليلة ١٥ ، ٦٤ دقيقة»).
 */
data class DelayBar(
    val minutes: Float,
    val value: String,
    val label: String,
    val says: String,
    val tonight: Boolean = false,
)

/**
 * How many minutes later the moon rises each night (the board's `.dbars`): a bar for each night, as tall as its
 * minutes, with the minutes over it and the night's number under it, both in `caption`. Bars are `moonLit`;
 * tonight's is `moonSun`. Two sets drawn one under the other keep one scale, so a week of small delays looks small.
 */
@Composable
fun DelayBars(bars: List<DelayBar>, modifier: Modifier = Modifier) {
    val quiet = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center)
    Row(
        modifier.fillMaxWidth().padding(top = Space.s10),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = bar.says },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s4),
            ) {
                BasicText(bar.value, style = quiet, maxLines = 1)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = BoardMeasure.delayBar)
                        .height(BoardMeasure.delayPerMinute * bar.minutes.coerceAtLeast(0f))
                        .background(
                            if (bar.tonight) FixedColors.moonSun else FixedColors.moonLit,
                            RoundedCornerShape(topStart = Radius.band, topEnd = Radius.band),
                        ),
                )
                BasicText(bar.label, style = quiet, maxLines = 1)
            }
        }
    }
}

// ---- As seen from above (H9)

/** The words of [OrbitFromAbove]. */
data class OrbitWords(val sunlight: String, val earth: String, val moon: String)

/**
 * The sun's light, the earth and the moon seen from above (the board's first drawing on H9): the light comes from
 * the left, the earth is in the middle of the moon's circle, and the moon stands on that circle at [angle] degrees
 * from the sun's side, the angle between the two in the sky. Both have their lit half towards the sun, always.
 */
@Composable
fun OrbitFromAbove(angle: Float, words: OrbitWords, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    val plain = drawingText(colors.text)
    Canvas(modifier.fillMaxWidth().aspectRatio(WIDTH / ORBIT_HEIGHT).clearAndSetSemantics {}) {
        val unit = size.width / WIDTH
        val earth = Offset(EARTH_X * unit, EARTH_Y * unit)
        val orbit = ORBIT_RADIUS * unit
        val turn = angle * RADIANS
        val moon = Offset(earth.x - orbit * cos(turn), earth.y + orbit * sin(turn))
        RAYS.forEach { y ->
            val tip = Offset(RAY_TO * unit, y * unit)
            val head = RAY_HEAD * unit
            val stroke = Border.strong.toPx()
            drawLine(FixedColors.moonSun, Offset(RAY_FROM * unit, y * unit), tip, stroke, StrokeCap.Round)
            drawLine(FixedColors.moonSun, tip, tip + Offset(-head, -head * RAY_SLOPE), stroke, StrokeCap.Round)
            drawLine(FixedColors.moonSun, tip, tip + Offset(-head, head * RAY_SLOPE), stroke, StrokeCap.Round)
        }
        drawCircle(
            colors.lineSoft,
            orbit,
            earth,
            style = Stroke(
                Border.hairline.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(ORBIT_DASH * unit, ORBIT_GAP * unit)),
            ),
        )
        drawLine(colors.line, earth, moon, Border.hairline.toPx())
        drawLine(
            colors.line,
            earth,
            Offset(SUN_SIDE * unit, earth.y),
            Border.hairline.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(LINE_DASH * unit, DASH * unit)),
        )
        fun ball(at: Offset, radius: Float) {
            drawCircle(FixedColors.moonDark, radius, at)
            drawPath(litShape(at, radius, HALF, litOnRight = false), FixedColors.moonLit)
            drawCircle(colors.line, radius, at, style = Stroke(Border.hairline.toPx()))
        }
        ball(earth, EARTH * unit)
        ball(moon, ORBIT_MOON * unit)
        val line = measurer.measure(words.moon, plain).size.height
        words(measurer, words.sunlight, quiet, SUNLIGHT_X * unit, SUNLIGHT_TOP * unit)
        words(measurer, words.earth, quiet, earth.x, earth.y + (EARTH + WORD_GAP) * unit)
        words(measurer, words.moon, plain, moon.x, moon.y - (ORBIT_MOON + WORD_GAP) * unit - line)
    }
}

// ---- The road among the stars (H9)

/** A stretch of the road inside one star group, in degrees along it, with the group's [name]. */
data class RoadPart(val name: String, val from: Float, val to: Float, val held: Boolean = false)

/** The words of [StarRoad] that are not a group's name. */
data class RoadWords(val sun: String, val moon: String, val between: String)

/**
 * The road the sun and the moon travel among the stars (the board's second drawing on H9): one strip for the whole
 * turn, east on the left as the sky looks facing south, starting from the first of [parts]. Each group's stretch is
 * marked off and named, alternately over and under the strip; a name with no room beside the one before it is named
 * a line further from the strip. A group that holds the sun or the moon ([RoadPart.held]) is named in `text`. The
 * bright [stars] near the road are dots; the [sun] and the [moon] stand at their degrees, and a bracket under the
 * strip joins them with the angle between them in words.
 */
@Composable
fun StarRoad(
    parts: List<RoadPart>,
    stars: List<Float>,
    sun: Float,
    moon: Float,
    words: RoadWords,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val measurer = rememberTextMeasurer()
    val quiet = drawingText(colors.textMuted)
    val plain = drawingText(colors.text)
    val sunny = drawingText(FixedColors.moonSun)
    PlannedDrawing(
        plan = { width ->
            RoadPlan(width, parts.map { measurer.measure(it.name, if (it.held) plain else quiet) }, parts)
        },
        height = { it.height },
        modifier = modifier,
    ) { plan ->
        val unit = plan.unit
        val top = plan.band
        val bottom = top + ROAD_BAND * unit
        val hairline = Border.hairline.toPx()
        drawRoundRect(
            colors.surface2,
            topLeft = Offset((ROAD_END - ROAD_LENGTH) * unit, top),
            size = Size(ROAD_LENGTH * unit, ROAD_BAND * unit),
            cornerRadius = CornerRadius(ROAD_CORNER * unit),
        )
        parts.forEachIndexed { index, part ->
            if (index > 0) {
                val edge = plan.x(part.from)
                drawLine(colors.lineSoft, Offset(edge, top), Offset(edge, bottom), hairline)
            }
        }
        plan.names.forEach { name ->
            val from = if (name.over) top else bottom
            val to = if (name.over) name.top + name.laid.size.height else name.top
            drawLine(colors.lineSoft, Offset(name.middle, from), Offset(name.middle, to), hairline)
            drawText(name.laid, topLeft = Offset(name.left, name.top))
        }
        stars.forEach { drawCircle(colors.text, STAR * unit, Offset(plan.x(it), top + STAR_DOWN * unit)) }
        val middle = top + ROAD_BAND / 2 * unit
        val sunAt = plan.x(sun)
        val moonAt = plan.x(moon)
        drawCircle(FixedColors.moonSun, BODY * unit, Offset(sunAt, middle))
        drawCircle(colors.bg, (BODY + 1) * unit, Offset(moonAt, middle))
        drawCircle(FixedColors.moonLit, BODY * unit, Offset(moonAt, middle))
        val named = listOf(measurer.measure(words.sun, sunny), measurer.measure(words.moon, plain))
        line(named, listOf(sunAt, moonAt), 0f, WORD_GAP * unit)
        val drop = BRACKET_DROP * unit
        val path = Path().apply {
            moveTo(moonAt, plan.bracket)
            lineTo(moonAt, plan.bracket + drop)
            lineTo(sunAt, plan.bracket + drop)
            lineTo(sunAt, plan.bracket)
        }
        drawPath(path, colors.line, style = Stroke(hairline))
        words(measurer, words.between, quiet, (moonAt + sunAt) / 2, plan.bracket + drop + WORD_GAP * unit / 2)
    }
}

/** A group's name on [StarRoad]: its words, where they begin, the middle of its stretch, and its side. */
private class RoadName(
    val laid: TextLayoutResult,
    val left: Float,
    val top: Float,
    val middle: Float,
    val over: Boolean,
)

/**
 * Where [StarRoad] lies for a width. The names go alternately over and under the strip, on the line next to it; a
 * name that would run into the one before it on that line takes the line beyond. From the top: the sun's and the
 * moon's words, the names over, the strip, the names under, the bracket and its words. At the board's own text size
 * with one line of names on each side these are the board's places; more lines and larger words make it taller.
 */
private class RoadPlan(width: Float, laid: List<TextLayoutResult>, parts: List<RoadPart>) {
    val unit = width / WIDTH
    private val start = parts.firstOrNull()?.from ?: 0f
    private val line = laid.maxOfOrNull { it.size.height }?.toFloat() ?: 0f

    /** Degrees run to the left from the strip's right end. */
    fun x(degrees: Float) = (ROAD_END - ROAD_LENGTH * ((degrees - start).mod(FULL_TURN) / FULL_TURN)) * unit

    /** For each name its side, its line from the strip outwards, and where it begins. */
    private val placed: List<Triple<Boolean, Int, Float>> = run {
        // The left edge of the last name on each line: over the strip, then under it.
        val edges = Array(2) { FloatArray(LINES) { Float.MAX_VALUE } }
        parts.mapIndexed { index, part ->
            val over = index % 2 == 0
            val wide = laid[index].size.width
            val middle = x(part.from + (part.to - part.from).mod(FULL_TURN) / 2)
            val left = (middle - wide / 2f).coerceIn(0f, (width - wide).coerceAtLeast(0f))
            val side = edges[if (over) 0 else 1]
            val row = (0 until LINES).firstOrNull { left + wide + WORD_GAP * unit <= side[it] } ?: (LINES - 1)
            side[row] = left
            Triple(over, row, left)
        }
    }
    private val linesOver = placed.filter { it.first }.maxOfOrNull { it.second + 1 } ?: 1
    private val linesUnder = placed.filterNot { it.first }.maxOfOrNull { it.second + 1 } ?: 1
    private val tick = (ROAD_TICK + 1) * unit

    val band = maxOf(ROAD_TOP * unit, line + linesOver * line + tick)
    private val under = band + ROAD_BAND * unit + tick
    val bracket = maxOf(band + (BRACKET_TOP - ROAD_TOP) * unit, under + linesUnder * line + WORD_GAP * unit)
    val height = maxOf(band + (ROAD_HEIGHT - ROAD_TOP) * unit, bracket + (BRACKET_DROP + WORD_GAP) * unit + line)

    val names: List<RoadName> = parts.mapIndexed { index, part ->
        val (over, row, left) = placed[index]
        val top = if (over) band - tick - (row + 1) * line else under + row * line
        RoadName(laid[index], left, top, x(part.from + (part.to - part.from).mod(FULL_TURN) / 2), over)
    }

    private companion object {
        /** The lines of names a side of the strip can hold. */
        const val LINES = 2
    }
}

private const val WIDTH = 328f
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val HALF = 0.5f
private const val RADIANS = (PI / 180).toFloat()
private const val DASH = 4f

// The day's line.
private const val DAY_HEIGHT = 100f
private const val DAY_END = 318f
private const val DAY_LENGTH = 308f
private const val DAY_BAR = 10f
private const val MOON_BAR_TOP = 18f
private const val SUN_BAR_TOP = 34f
private const val TICK_TOP = 52f
private const val DAY_TICK = 5f
private const val SUN_WORDS_TOP = 60f
private const val MIDDLE_TOP = 78f
private const val QUARTERS = 4

// The sky from above.
private const val SKY_HEIGHT = 244f
private const val SKY_X = 164f
private const val SKY_Y = 122f
private const val SKY_RADIUS = 94f
private const val SKY_TICK = 5f
private const val SKY_NORTH_TOP = 6f
private const val SKY_SOUTH_TOP = 222f
private const val SKY_EAST_X = 284f
private const val SKY_CROSS = 4f
private const val SKY_END = 5f
private const val SKY_TOP = 4f
private const val SKY_WORDS = 6f
private const val HOURS = 12

// From above.
private const val ORBIT_HEIGHT = 168f
private const val EARTH_X = 196f
private const val EARTH_Y = 84f
private const val ORBIT_RADIUS = 58f
private const val EARTH = 13f
private const val ORBIT_MOON = 8f
private const val SUN_SIDE = 70f
private const val RAY_FROM = 16f
private const val RAY_TO = 62f
private const val RAY_HEAD = 7f
private const val RAY_SLOPE = 4f / 7f
private const val SUNLIGHT_X = 38f
private const val SUNLIGHT_TOP = 138f
private const val WORD_GAP = 4f
private const val ORBIT_DASH = 3f
private const val ORBIT_GAP = 5f
private const val LINE_DASH = 2f
private val RAYS = listOf(48f, 84f, 120f)

// The road.
private const val ROAD_HEIGHT = 146f
private const val ROAD_END = 320f
private const val ROAD_LENGTH = 312f
private const val ROAD_TOP = 56f
private const val ROAD_BAND = 20f
private const val ROAD_CORNER = 6f
private const val ROAD_TICK = 5f
private const val STAR = 1.6f
private const val STAR_DOWN = 15f
private const val BODY = 7f
private const val BRACKET_TOP = 118f
private const val BRACKET_DROP = 6f
