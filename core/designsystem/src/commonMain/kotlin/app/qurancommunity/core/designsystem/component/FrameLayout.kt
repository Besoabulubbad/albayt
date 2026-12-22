@file:Suppress("MagicNumber") // The measures of a drawing: each number is a place in it.

package app.qurancommunity.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.withSign

/**
 * Where the parts of the illuminated frame of pages 1 and 2 go (design-requests #47). Places are in the frame's units:
 * it is [WIDTH] wide on every screen, and as tall as the page allows within [SHORTEST] and [TALLEST]. [unit] is one
 * unit in pixels, and [origin] the frame's corner on the page, which it is centred on.
 */
internal data class FrameLayout(val unit: Float, val origin: Offset, val height: Float) {
    /** The wide band's outer edge; the rays reach past it to the frame's own edge. */
    val outer = Rect(0f, 0f, WIDTH, height).deflate(RAY + 1.5f)

    /** The wide band's inner edge, ruled in gold. */
    val inner = outer.deflate(BAND)

    /** The narrow band's outer and inner edges. */
    val narrow = inner.deflate(RULE)
    val narrowInner = narrow.deflate(NARROW)

    /** The panel inside the bands, with the surah's title over the oval of the text. */
    val panel = narrowInner.deflate(1.6f)
    val title = Rect(Offset(panel.center.x - TITLE_WIDTH / 2, panel.top + 9f), Size(TITLE_WIDTH, TITLE_HEIGHT))
    val oval = FrameOval(
        center = Offset(panel.center.x, (panel.top + 50f + panel.bottom - 6f) / 2),
        rx = panel.width / 2 - 3.5f,
        ry = (panel.height - 56f) / 2 - 2f,
    )

    /** The lines' area: as wide as the widest line of the two pages, and [LINES] lines tall. */
    val text: Rect = run {
        val height = LINES * minOf(PITCH, 2 * oval.ry * 0.72f / LINES)
        Rect(Offset(oval.center.x - TEXT_WIDTH / 2, oval.center.y - height / 2), Size(TEXT_WIDTH, height))
    }

    /** The scrolls of the panel's top left and bottom left corners, from the corner; the right mirrors them. */
    fun topScrolls(): List<Scroll> = scrolls { x, y -> room(panel.left + x, panel.top + y) }
    fun bottomScrolls(): List<Scroll> = scrolls { x, y -> room(panel.left + x, panel.bottom - y) }

    /** The radius of the largest circle around a place that touches neither the panel's edge, the title nor oval. */
    private fun room(x: Float, y: Float): Float {
        val edge = minOf(x - panel.left, y - panel.top, panel.bottom - y) - 2.2f
        val titled = hypot(
            maxOf(title.left - 5f - x, 0f),
            maxOf(title.top - 3f - y, y - title.bottom - 3f, 0f),
        ) - 1f
        return minOf(edge, titled, oval.distance(x, y) - 5f)
    }

    companion object {
        const val WIDTH = 393f
        const val SHORTEST = 1.3f
        const val TALLEST = 1.8f

        /** The most pixels a unit is drawn with (1600 across): a phone on its side would take 30 MB otherwise. */
        const val FINEST = 1600 / WIDTH
        const val RAY = 7f
        const val RULE = 2f
        const val NARROW = 8f

        /** The wide band's depth: its drawing is 28 deep, drawn at [BAND_SCALE]. */
        const val BAND_SCALE = 0.86f
        const val BAND = 28f * BAND_SCALE
        const val TITLE_WIDTH = 189f
        const val TITLE_HEIGHT = 34f

        /** Both pages have seven lines under the surah's title. */
        const val LINES = 7
        private const val TEXT_WIDTH = 269f
        private const val PITCH = 57f

        /** The largest frame in a page of [size] pixels. */
        fun of(size: Size): FrameLayout {
            val unit = minOf(size.width / WIDTH, size.height / (WIDTH * SHORTEST))
            val height = minOf(size.height / unit, WIDTH * TALLEST)
            val origin = Offset((size.width - WIDTH * unit) / 2, (size.height - height * unit) / 2)
            return FrameLayout(unit, origin, height)
        }
    }
}

/** An oval between an ellipse and a rectangle, so that the longest lines have room. */
internal data class FrameOval(val center: Offset, val rx: Float, val ry: Float) {
    /** A quarter of the edge; its places' distances from the centre are the same in the other three. */
    private val edge = List(QUARTER) { at(PI.toFloat() / 2 * it / (QUARTER - 1)) - center }
    private val edgeX = FloatArray(QUARTER) { edge[it].x }
    private val edgeY = FloatArray(QUARTER) { edge[it].y }

    fun inset(by: Float) = copy(rx = rx - by, ry = ry - by)

    fun contains(x: Float, y: Float) =
        (abs(x - center.x) / rx).pow(POWER) + (abs(y - center.y) / ry).pow(POWER) <= 1f

    /** How far a place outside the oval is from its edge; negative inside. */
    fun distance(x: Float, y: Float): Float {
        if (contains(x, y)) return -1f
        val dx = abs(x - center.x)
        val dy = abs(y - center.y)
        // A plain loop over squares: the scrolls' search asks this for thousands of places.
        var least = Float.MAX_VALUE
        for (i in 0 until QUARTER) {
            val across = edgeX[i] - dx
            val down = edgeY[i] - dy
            least = minOf(least, across * across + down * down)
        }
        return sqrt(least)
    }

    /** [count] places evenly apart along the edge, from the top, clockwise; the last is the first again. */
    fun evenly(count: Int): List<Offset> {
        val fine = List(FINE + 1) { at(-PI.toFloat() / 2 + 2 * PI.toFloat() * it / FINE) }
        val along = fine.zipWithNext { a, b -> (b - a).getDistance() }.runningFold(0f, Float::plus)
        var next = 0
        return List(count + 1) { step ->
            while (next < FINE && along[next] < along.last() * step / count) next++
            fine[next]
        }
    }

    private fun at(angle: Float): Offset {
        val x = abs(cos(angle)).pow(2 / POWER).withSign(cos(angle))
        val y = abs(sin(angle)).pow(2 / POWER).withSign(sin(angle))
        return Offset(center.x + rx * x, center.y + ry * y)
    }

    private companion object {
        const val POWER = 2.35f
        const val QUARTER = 96
        const val FINE = 1440
    }
}

/** A scroll's circle, and the index of the one its stem leaves ([parent], null for the first). */
internal data class Scroll(val x: Float, val y: Float, val radius: Float, val parent: Int?)

/**
 * Fills a corner with circles that touch: the largest in the corner itself, then smaller and smaller ones along the
 * side and along the top, for as long as there is [room].
 */
private fun scrolls(room: (x: Float, y: Float) -> Float): List<Scroll> {
    val places = (4..REACH).flatMap { x -> (4..REACH).map { y -> Offset(x.toFloat(), y.toFloat()) } }
    // Of the places with the most room, the one nearest the corner.
    val first = places.maxBy { minOf(room(it.x, it.y), LARGEST_SCROLL) - (it.x + it.y) * 0.02f }
    val found = mutableListOf(Scroll(first.x, first.y, minOf(room(first.x, first.y), LARGEST_SCROLL), parent = null))
    for (down in listOf(true, false)) {
        var parent = 0
        while (true) {
            val next = nextScroll(found, parent, down, room) ?: break
            found += next
            parent = found.lastIndex
        }
    }
    return found
}

/** The first circle past [parent], going [down] or across, that has room and overlaps none of the [found] ones. */
private fun nextScroll(
    found: List<Scroll>,
    parent: Int,
    down: Boolean,
    room: (x: Float, y: Float) -> Float,
): Scroll? {
    val from = found[parent]
    val start = (if (down) from.y else from.x).toInt() + 1
    for (along in start..start + REACH) {
        var best = SMALLEST_SCROLL
        var at: Offset? = null
        for (across in 2..DEPTH) {
            val x = if (down) across else along
            val place = Offset(x.toFloat(), (across + along - x).toFloat())
            val radius = minOf(room(place.x, place.y), from.radius * 0.78f)
            if (radius > best) {
                best = radius
                at = place
            }
        }
        val next = at?.let { Scroll(it.x, it.y, best, parent) } ?: continue
        if (found.all { next.clears(it) }) return next
    }
    return null
}

private fun Scroll.clears(other: Scroll) = hypot(x - other.x, y - other.y) >= radius + other.radius + 1f

private const val LARGEST_SCROLL = 23.5f
private const val SMALLEST_SCROLL = 3.8f

/** How far past a scroll the next one is looked for: the largest two that touch are nearer than this. */
private const val REACH = 44

/** How far from the panel's edge a scroll may sit: past the title, to the space between it and the oval. */
private const val DEPTH = 72
