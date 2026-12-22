@file:Suppress("MagicNumber") // The coordinates of a drawing.

package app.qurancommunity.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The illuminated frame as a picture, drawn once for a page: it is thousands of small shapes, too many to draw again on
 * every frame of a page turn. The drawing is ours; the King Fahd Complex's artwork is not copied.
 */
internal fun drawFrame(layout: FrameLayout, colors: FrameColors): ImageBitmap {
    val unit = minOf(layout.unit, FrameLayout.FINEST)
    val width = ceil(FrameLayout.WIDTH * unit).toInt()
    val height = ceil(layout.height * unit).toInt()
    val picture = ImageBitmap(width, height)
    val size = Size(width.toFloat(), height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(picture), size) {
        withTransform({ scale(unit, unit, Offset.Zero) }) { FrameArtist(this, colors).frame(layout) }
    }
    return picture
}

/** Draws the frame's parts. A band's drawing has y running from its inner edge outwards. */
private class FrameArtist(private val scope: DrawScope, private val colors: FrameColors) {
    private val lotus = listOf(
        Shape(
            "M0,1.2C2.2,3.2 3.6,3.6 6.2,4.2C10.8,5.4 12.8,9.6 11.6,13.6C10.6,16.8 8.2,18.2 5.6,19.6" +
                "C3.2,21 1.4,23.4 0,27C-1.4,23.4 -3.2,21 -5.6,19.6C-8.2,18.2 -10.6,16.8 -11.6,13.6" +
                "C-12.8,9.6 -10.8,5.4 -6.2,4.2C-3.6,3.6 -2.2,3.2 0,1.2Z",
            colors.sky,
        ),
        Shape(
            "M0,3.4C2,5 3.6,5.2 5.6,5.9C9,7 10.7,10.2 9.8,13.2C8.9,15.8 6.8,16.9 4.6,18.2C2.6,19.4 1.2,21.2 0,23.6" +
                "C-1.2,21.2 -2.6,19.4 -4.6,18.2C-6.8,16.9 -8.9,15.8 -9.8,13.2C-10.7,10.2 -9,7 -5.6,5.9" +
                "C-3.6,5.2 -2,5 0,3.4Z",
            colors.gold,
        ),
        Shape("M0,5.6C3.4,5.4 7.6,7 8.6,11C6,11.2 2,9.6 0,5.6Z", colors.blue),
        Shape("M0,5.8C3.6,7.4 6.6,10.6 6,15.6C3.2,14.4 0.6,11 0,5.8Z", colors.white),
        Shape("M0,5.6C-3.4,5.4 -7.6,7 -8.6,11C-6,11.2 -2,9.6 0,5.6Z", colors.blue),
        Shape("M0,5.8C-3.6,7.4 -6.6,10.6 -6,15.6C-3.2,14.4 -0.6,11 0,5.8Z", colors.white),
        Shape("M0,5.8C3,8.8 3.6,13.4 0,19.4C-3.6,13.4 -3,8.8 0,5.8Z", colors.coral),
        Shape("M0,7.4C1.3,9.4 1.5,11.8 0,14.4C-1.5,11.8 -1.3,9.4 0,7.4Z", colors.white, edge = 0.3f),
    )
    private val drop = listOf(
        Shape(
            "M0,27C2,24.8 3.6,24.6 5.6,23.6C9.4,21.8 10,17.4 8,14C6,10.8 2.4,9.4 0,3.4C-2.4,9.4 -6,10.8 -8,14" +
                "C-10,17.4 -9.4,21.8 -5.6,23.6C-3.6,24.6 -2,24.8 0,27Z",
            colors.coral,
        ),
        Shape(
            "M0,24.8C1.8,23.2 3.2,23 4.8,22C7.6,20.2 7.9,17.2 6.4,14.8C4.8,12.2 1.8,11.4 0,7.4" +
                "C-1.8,11.4 -4.8,12.2 -6.4,14.8C-7.9,17.2 -7.6,20.2 -4.8,22C-3.2,23 -1.8,23.2 0,24.8Z",
            colors.deepTeal,
        ),
        Shape("M0,23.4C5.6,21.6 6,16.6 0,10.4C-6,16.6 -5.6,21.6 0,23.4Z", colors.sky),
        Shape("M0,22C3.6,20.4 3.8,17 0,13.2C-3.8,17 -3.6,20.4 0,22Z", colors.blue),
        Shape("M0,20.6C1.7,19.4 1.8,17.6 0,15.6C-1.8,17.6 -1.7,19.4 0,20.6Z", colors.white, edge = 0.3f),
    )

    /** A split half-palmette: a full body with a curled lobe. */
    private val leaf = path(
        "M0,0C2.4,-0.6 4.2,0.6 4.6,2.6C5.6,1.6 7.4,1.8 9.4,4.2C7,3.8 6,4.6 4.8,5.4C2.8,6.4 0.4,4.6 0,0Z",
    )
    private val petal = path("M0,0C0.5,-0.62 1.1,-0.5 1,0C1.1,0.5 0.5,0.62 0,0Z")
    private val sepals = listOf(
        path("M0,1C2.4,1 3.4,2.6 3.2,4.8C1.6,4.4 0.4,3 0,1Z"),
        path("M0,1C-2.4,1 -3.4,2.6 -3.2,4.8C-1.6,4.4 -0.4,3 0,1Z"),
    )
    private val bud = path("M0,1C1.7,2.8 1.6,4.8 0,6.8C-1.6,4.8 -1.7,2.8 0,1Z")
    private val cornerStem = path("M3.4,9.5C3.4,17 6,22.6 11.6,24.4")

    fun frame(layout: FrameLayout) {
        around(layout.outer, ::rays)
        rect(layout.outer, colors.teal, edge = 0.9f)
        around(layout.inner, ::wideBand)
        corners(layout.inner) {
            scaled(FrameLayout.BAND_SCALE) { wideCorner() }
        }
        rect(layout.inner, colors.gold, edge = 0.6f)
        rect(layout.narrow, colors.teal, edge = 0.4f)
        around(layout.narrowInner, ::narrowBand)
        corners(layout.narrowInner) { narrowCorner() }
        rect(layout.narrowInner, colors.gold, edge = 0.5f)
        rect(layout.panel, colors.night, edge = 0.5f)
        panelScrolls(layout)
        val oval = layout.oval
        shape(arches(oval, bulge = 3.2f), colors.gold, edge = 0.7f)
        shape(arches(oval.inset(4f), bulge = 2.6f), colors.paper, edge = 0.6f)
        scope.drawPath(arches(oval.inset(6.4f), bulge = 2.2f), colors.gold, style = Stroke(0.5f))
        title(layout.title)
    }

    /** Runs [draw] along each side of [box], outside it, with the side's length. */
    private fun around(box: Rect, draw: (length: Float) -> Unit) {
        at(box.left, box.top, turn = 0f, flip = true) { draw(box.width) }
        at(box.right, box.top, turn = 90f, flip = true) { draw(box.height) }
        at(box.right, box.bottom, turn = 180f, flip = true) { draw(box.width) }
        at(box.left, box.bottom, turn = 270f, flip = true) { draw(box.height) }
    }

    /** Runs [draw] at each corner of [box], outside it. */
    private fun corners(box: Rect, draw: () -> Unit) {
        at(box.right, box.top, turn = 0f, flip = true, draw = draw)
        at(box.right, box.bottom, turn = 90f, flip = true, draw = draw)
        at(box.left, box.bottom, turn = 180f, flip = true, draw = draw)
        at(box.left, box.top, turn = 270f, flip = true, draw = draw)
    }

    /** The fine lines around the frame, every fourth ending in a diamond. */
    private fun rays(length: Float) {
        val count = (length / 8).roundToInt()
        val tip = FrameLayout.RAY
        for (i in 0..count) {
            val x = i * length / count
            if (i % 4 == 2) {
                scope.drawLine(colors.gold, Offset(x, 0f), Offset(x, tip), strokeWidth = 0.55f)
                shape(diamond(x, tip - 2f, half = 1.5f, reach = 2.6f), colors.blue, edge = 0.3f)
            } else {
                scope.drawLine(colors.gold, Offset(x, 0f), Offset(x, tip * 0.55f), strokeWidth = 0.45f)
            }
        }
    }

    /** Lotuses and drops in turn, between two stems that cross; [UNIT] long each, whole at both ends. */
    private fun wideBand(length: Float) {
        val scale = FrameLayout.BAND_SCALE
        val count = (length / (UNIT * scale)).roundToInt().coerceAtLeast(1)
        scaled(length / (UNIT * count), scale) {
            line(stem(count, from = 25.2f, to = 2.8f), colors.white, width = 0.95f)
            line(stem(count, from = 2.8f, to = 25.2f), colors.gold, width = 0.95f)
            repeat(count) { i ->
                crossing(i * UNIT + 12f, side = 1f)
                crossing(i * UNIT + 36f, side = -1f)
                at(i * UNIT + 24f, 0f) { lotus() }
            }
            for (i in 1 until count) at(i * UNIT, 0f) { drop.forEach { shape(it.path, it.color, it.edge) } }
        }
    }

    private fun lotus() {
        lotus.forEach { shape(it.path, it.color, it.edge) }
        dot(0f, 4.9f, 1.1f, colors.coral)
    }

    private fun stem(count: Int, from: Float, to: Float) = Path().apply {
        moveTo(0f, from)
        repeat(count) { i ->
            val x = i * UNIT
            cubicTo(x + 9f, from, x + 15f, to, x + 24f, to)
            cubicTo(x + 33f, to, x + 39f, from, x + 48f, from)
        }
    }

    /** The four leaves where the stems cross. */
    private fun crossing(x: Float, side: Float) {
        at(x, 14f) {
            scaled(side, 1f) { leaf(0f, 0f, colors.blue, turn = 62f, size = 0.92f) }
            scaled(-side, -1f) { leaf(0f, 0f, colors.coral, turn = 62f, size = 0.92f) }
            scaled(-side, 1f) { leaf(0f, 0f, colors.white, turn = 66f, size = 0.62f) }
            scaled(side, -1f) { leaf(0f, 0f, colors.white, turn = 66f, size = 0.62f) }
        }
        dot(x, 14f, 1.5f, colors.gold)
    }

    /** The wide band's corner: a lotus on the diagonal between two leafy stems. */
    private fun wideCorner() {
        rect(Rect(0f, 0f, 28f, 28f), colors.gold, edge = 0.6f)
        rect(Rect(1.5f, 1.5f, 26.5f, 26.5f), colors.night, edge = 0.4f)
        val half = {
            line(cornerStem, colors.gold, width = 0.8f, edge = 0.3f)
            leaf(3.6f, 12f, colors.coral, turn = 66f, size = 0.98f)
            leaf(3.6f, 15.4f, colors.white, turn = 16f, size = 0.55f, mirrored = true)
            leaf(9f, 23.4f, colors.sky, turn = -30f, size = 0.62f)
        }
        half()
        at(0f, 0f, turn = 90f, flip = true) { half() }
        at(3f, 3f, turn = -45f) { scaled(1.16f) { lotus() } }
    }

    /** Buds up and down in turn, between the bends of one stem. */
    private fun narrowBand(length: Float) {
        val count = (length / 15).roundToInt().coerceAtLeast(2)
        val step = length / count
        val deep = FrameLayout.NARROW
        fun Path.wave() {
            moveTo(0f, 0f)
            repeat(count) { i ->
                val x = i * step
                cubicTo(x + step * 0.32f, 0f, x + step * 0.18f, deep, x + step * 0.5f, deep)
                cubicTo(x + step * 0.82f, deep, x + step * 0.68f, 0f, x + step, 0f)
            }
        }
        val above = Path().apply {
            wave()
            lineTo(length, deep)
            lineTo(0f, deep)
            close()
        }
        scope.drawPath(above, colors.deepTeal)
        line(Path().apply { wave() }, colors.white, width = 0.7f, edge = 0.3f)
        for (i in 1 until 2 * count) {
            val up = i % 2 == 1
            at(i * step / 2, if (up) 0f else deep, flip = !up) {
                sepals.forEach { shape(it, if (up) colors.sky else colors.gold, edge = 0.3f) }
                shape(bud, colors.coral, edge = 0.3f)
            }
        }
    }

    private fun narrowCorner() {
        val side = FrameLayout.NARROW
        rect(Rect(0f, 0f, side, side), colors.gold, edge = 0.4f)
        shape(diamond(side / 2, side / 2, half = 3.2f, reach = 3.2f), colors.coral, edge = 0.3f)
        dot(side / 2, side / 2, 1.1f, colors.white, edge = 0.3f)
    }

    private fun panelScrolls(layout: FrameLayout) {
        val panel = layout.panel
        val top = layout.topScrolls()
        val bottom = layout.bottomScrolls()
        for ((x, side) in listOf(panel.left to 1f, panel.right to -1f)) {
            at(x, panel.top) { scaled(side, 1f) { scrolls(top) } }
            at(x, panel.bottom) { scaled(side, -1f) { scrolls(bottom) } }
        }
    }

    /** Each scroll turns against the one it leaves, so the stem runs on from one to the next. */
    private fun scrolls(all: List<Scroll>) {
        val turns = mutableListOf<Float>()
        all.forEach { turns += if (it.parent == null) 1f else -turns[it.parent] }
        all.indices.reversed().forEach { i ->
            val scroll = all[i]
            val from = scroll.parent?.let { Offset(all[it].x, all[it].y) }
                ?: Offset(scroll.x - scroll.radius / 2, scroll.y - scroll.radius)
            scroll(scroll, from, turns[i], first = 2 * i)
        }
    }

    /** A spiral from the side facing [from], with leaves on both sides and a flower at its heart. */
    private fun scroll(scroll: Scroll, from: Offset, turn: Float, first: Int) {
        val r = scroll.radius
        val start = atan2(from.y - scroll.y, from.x - scroll.x)
        val points = List(SPIRAL_POINTS + 1) { i ->
            val turned = SPIRAL_TURNS * i / SPIRAL_POINTS
            val angle = start + turn * 2 * PI.toFloat() * turned
            val reach = r * exp(-0.95f * maxOf(0f, turned - 0.62f))
            Offset(scroll.x + reach * cos(angle), scroll.y + reach * sin(angle))
        }
        val spiral = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        line(spiral, colors.gold, width = maxOf(0.75f, r * 0.042f), edge = 0.3f)
        val fills = listOf(colors.white, colors.coral, colors.sky, colors.white, colors.sky, colors.coral)
        repeat(LEAVES) { j ->
            val i = ((0.12f + j * 0.165f) / SPIRAL_TURNS * SPIRAL_POINTS).toInt().coerceAtMost(SPIRAL_POINTS - 1)
            val along = points[i + 1] - points[i]
            val inward = j % 2 == 0
            val lean = if (inward) 8f else -4f
            leaf(
                points[i].x,
                points[i].y,
                fills[(j + first) % fills.size],
                turn = atan2(along.y, along.x) * 180 / PI.toFloat() + lean * turn,
                size = r / 15 * (if (j < 5) 1f else 0.62f) * (if (inward) 1f else 0.62f),
                mirrored = (turn > 0) != inward,
            )
        }
        flower(scroll.x, scroll.y, r * 0.27f)
    }

    private fun flower(x: Float, y: Float, radius: Float) {
        repeat(PETALS) { i ->
            at(x, y, turn = i * 360f / PETALS + 15f) {
                scaled(radius) { shape(petal, colors.coral, edge = 0.35f / radius) }
            }
        }
        dot(x, y, radius * 0.34f, colors.gold, edge = 0.3f)
        scope.drawCircle(colors.white, radius * 0.14f, Offset(x, y))
    }

    /** The title's panel: concave corners and a point at each end, in a gold border. */
    private fun title(box: Rect) {
        val center = box.center
        val half = box.width / 2
        val rise = box.height / 2
        val panel = Path().apply {
            moveTo(-half, 0f)
            cubicTo(-half + 5f, -1f, -half + 7f, -5f, -half + 8f, 4f - rise)
            cubicTo(-half + 12f, 4f - rise, -half + 15f, 2.5f - rise, -half + 17f, -rise)
            lineTo(half - 17f, -rise)
            cubicTo(half - 15f, 2.5f - rise, half - 12f, 4f - rise, half - 8f, 4f - rise)
            cubicTo(half - 7f, -5f, half - 5f, -1f, half, 0f)
            cubicTo(half - 5f, 1f, half - 7f, 5f, half - 8f, rise - 4f)
            cubicTo(half - 12f, rise - 4f, half - 15f, rise - 2.5f, half - 17f, rise)
            lineTo(-half + 17f, rise)
            cubicTo(-half + 15f, rise - 2.5f, -half + 12f, rise - 4f, -half + 8f, rise - 4f)
            cubicTo(-half + 7f, 5f, -half + 5f, 1f, -half, 0f)
            close()
        }
        at(center.x, center.y) {
            scaled(1.035f, 1.13f) { shape(panel, colors.gold, edge = 0.6f) }
            shape(panel, colors.paper, edge = 0.5f)
        }
    }

    /** The oval's edge as a run of small arches, each standing [bulge] out. */
    private fun arches(oval: FrameOval, bulge: Float) = Path().apply {
        val points = oval.evenly(ARCHES)
        moveTo(points.first().x, points.first().y)
        points.zipWithNext { a, b ->
            val along = b - a
            val out = Offset(along.y, -along.x) / along.getDistance() * bulge
            val first = a + along * 0.12f + out
            val second = b - along * 0.12f + out
            cubicTo(first.x, first.y, second.x, second.y, b.x, b.y)
        }
        close()
    }

    private fun diamond(x: Float, y: Float, half: Float, reach: Float) = Path().apply {
        moveTo(x, y + reach)
        lineTo(x + half, y)
        lineTo(x, y - reach)
        lineTo(x - half, y)
        close()
    }

    private fun leaf(
        x: Float,
        y: Float,
        color: Color,
        turn: Float,
        size: Float,
        mirrored: Boolean = false,
    ) = scope.withTransform({
        translate(x, y)
        rotate(turn, Offset.Zero)
        scale(size, if (mirrored) -size else size, Offset.Zero)
    }) { shape(leaf, color, edge = 0.4f) }

    private fun dot(x: Float, y: Float, radius: Float, color: Color, edge: Float = 0.4f) {
        scope.drawCircle(color, radius, Offset(x, y))
        scope.drawCircle(colors.ink, radius, Offset(x, y), style = Stroke(edge))
    }

    private fun rect(box: Rect, color: Color, edge: Float) {
        scope.drawRect(color, box.topLeft, box.size)
        scope.drawRect(colors.ink, box.topLeft, box.size, style = Stroke(edge))
    }

    private fun shape(path: Path, color: Color, edge: Float) {
        scope.drawPath(path, color)
        scope.drawPath(path, colors.ink, style = Stroke(edge, join = StrokeJoin.Round))
    }

    /** A line in [color] with a thin edge in ink. */
    private fun line(path: Path, color: Color, width: Float, edge: Float = 0.35f) {
        scope.drawPath(path, colors.ink, style = Stroke(width + 2 * edge, cap = StrokeCap.Round))
        scope.drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
    }

    private fun at(x: Float, y: Float, turn: Float = 0f, flip: Boolean = false, draw: () -> Unit) {
        scope.withTransform({
            translate(x, y)
            rotate(turn, Offset.Zero)
            if (flip) scale(1f, -1f, Offset.Zero)
        }) { draw() }
    }

    private fun scaled(x: Float, y: Float = x, draw: () -> Unit) {
        scope.withTransform({ scale(x, y, Offset.Zero) }) { draw() }
    }

    private fun path(data: String) = PathParser().parsePathString(data).toPath()

    private inner class Shape(data: String, val color: Color, val edge: Float = 0.45f) {
        val path = path(data)
    }

    private companion object {
        /** One lotus and one drop. */
        const val UNIT = 48f
        const val ARCHES = 44
        const val LEAVES = 9
        const val PETALS = 6
        const val SPIRAL_TURNS = 1.75f
        const val SPIRAL_POINTS = 100
    }
}
