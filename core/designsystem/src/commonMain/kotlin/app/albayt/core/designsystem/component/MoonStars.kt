package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.toSize
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Space
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

/**
 * A star near the moon of a [MoonPageFrame]: [across] degrees of sky to the right of the moon's middle and [up]
 * degrees over it; its [magnitude], smaller for a brighter star; and its [warmth], from 0 (white) to 1 (orange).
 */
@Immutable
data class PageStar(val across: Float, val up: Float, val magnitude: Float, val warmth: Float)

/**
 * The sky around the page's moon (owner, 1 January 2027: "make this screen more realistic by adding stars"): each of
 * [stars] where it truly is from the moon's middle, [DEGREES_A_DP] of sky to a dp. The moon stands in the middle of the
 * width, its lower edge [under] over the sky's foot.
 *
 * - A brighter star is a larger and a stronger point; a warm one is a little yellow. The points are small, and
 *   still; the few brightest have a faint light around them.
 * - The moon hides what is behind its disc, and its light drowns the faint stars beside it, more the more it is lit
 *   ([lit]), as it does in the sky.
 * - Towards the words under the moon the stars fade, and where the cards begin there are none.
 *
 * No star stands behind a word: an Arabic letter is told from another by its dots, and a star beside one would be read
 * as a dot. The stars beside a word fade out ([clearOfStars]); nothing is painted behind it. A bright star's own light
 * is kept farther still from a word and from the moon (the design's answers, round 6, part B): nearer than that it is
 * a point like the others, since a star is never moved from its place.
 *
 * Decorative: a screen reader hears nothing of it.
 */
@Composable
internal fun MoonStars(stars: List<PageStar>, lit: Float, under: Dp, modifier: Modifier = Modifier) {
    val words = LocalWordsOverStars.current
    Spacer(
        modifier.onGloballyPositioned { words?.skyAt(it.positionInRoot()) }.drawWithCache {
            val radius = BoardMeasure.pageMoon.toPx() / 2
            val middle = Offset(size.width / 2, size.height - under.toPx() - radius)
            val fade = StarsFade.toPx()
            val points = starPoints(stars, lit, size, middle, radius) { at -> (size.height - at.y) / fade }
            val near = NearAWord.toPx()
            val beyond = FadeByAWord.toPx()
            val clear = Measure.starClear.toPx()
            onDrawBehind {
                points.forEach { point ->
                    star(
                        point,
                        kept = words?.shown(point.at, near, beyond) ?: 1f,
                        glowing = words?.shown(point.at, clear, beyond) ?: 1f,
                    )
                }
            }
        },
    )
}

/**
 * Where the words over a [MoonPageFrame]'s stars stand, in the window's root, and the sky's own corner there. Read only
 * while the stars are drawn, so that a page pushed up draws them again and composes nothing.
 */
@Stable
internal class WordsOverStars {
    private val places = mutableStateMapOf<Any, Rect>()
    private var sky by mutableStateOf(Offset.Zero)

    fun skyAt(corner: Offset) {
        sky = corner
    }

    fun put(word: Any, place: Rect) {
        places[word] = place
    }

    fun remove(word: Any) {
        places.remove(word)
    }

    /** How much of a star at [at] in the sky is shown beside the words: none to [near] of one, all of it [fade] on. */
    fun shown(at: Offset, near: Float, fade: Float): Float {
        val inRoot = at + sky
        val nearest = places.values.minOfOrNull { it.distanceTo(inRoot) } ?: return 1f
        return ((nearest - near) / fade).coerceIn(0f, 1f)
    }
}

/** How far [point] is from the rectangle; 0 inside it. */
internal fun Rect.distanceTo(point: Offset): Float =
    hypot(max(max(left - point.x, point.x - right), 0f), max(max(top - point.y, point.y - bottom), 0f))

/** The words over the stars of the [MoonPageFrame] this is in; null anywhere else. */
internal val LocalWordsOverStars = staticCompositionLocalOf<WordsOverStars?> { null }

/** A word, or a button of [inset] around its icon, that no star stands behind. Nothing where there are no stars. */
@Composable
internal fun Modifier.clearOfStars(inset: Dp = 0.dp): Modifier {
    val words = LocalWordsOverStars.current ?: return this
    val word = remember { Any() }
    DisposableEffect(words, word) { onDispose { words.remove(word) } }
    val within = with(LocalDensity.current) { inset.toPx() }
    return onGloballyPositioned { words.put(word, Rect(it.positionInRoot(), it.size.toSize()).deflate(within)) }
}

/** A star as it is drawn in a sky. */
internal class StarPoint(val at: Offset, val radius: Float, val colour: Color, val glow: Brush?)

/**
 * The [stars] in a sky of [size] whose moon of [radius] stands at [middle]: none behind its disc, the faint ones beside
 * it drowned by its light ([lit]), and each as strong as [strength] says for its place (1 or more is whole).
 */
@Suppress("LongParameterList") // the sky and the moon in it
internal fun Density.starPoints(
    stars: List<PageStar>,
    lit: Float,
    size: Size,
    middle: Offset,
    radius: Float,
    strength: (Offset) -> Float,
): List<StarPoint> = stars.mapNotNull { star ->
    val at = middle + Offset(star.across, -star.up) * (1.dp.toPx() / DEGREES_A_DP)
    val fromEdge = (at - middle).let { hypot(it.x, it.y) } - radius
    val shown = strength(at).coerceIn(0f, 1f) * (1 - sqrt(lit) * exp(-fromEdge / (radius * DROWNED)))
    val inside = at.x in 0f..size.width && at.y in 0f..size.height && fromEdge > 1.dp.toPx()
    val glowing = ((fromEdge - Measure.starClear.toPx()) / FadeByAWord.toPx()).coerceIn(0f, 1f)
    if (!inside || shown <= 0f) null else pointOf(star, at, sizeOf(star).toPx(), shown, glowing)
}

/** Draws [point], as much of it as is [kept], and as much of its light as is [glowing]. */
internal fun DrawScope.star(point: StarPoint, kept: Float = 1f, glowing: Float = 1f) {
    if (kept <= 0f) return
    val light = point.glow.takeIf { glowing > 0f }
    if (light != null) drawCircle(light, point.radius * GLOW_REACH, point.at, alpha = kept * glowing)
    drawCircle(point.colour, point.radius, point.at, alpha = kept)
}

private fun pointOf(star: PageStar, at: Offset, radius: Float, shown: Float, glowing: Float): StarPoint {
    val colour = colourOf(star, shown)
    val glow = if (star.magnitude < BRIGHT && glowing > 0f) {
        val beside = colour.copy(alpha = colour.alpha * GLOW * glowing)
        Brush.radialGradient(listOf(beside, colour.copy(alpha = 0f)), at, radius * GLOW_REACH)
    } else {
        null
    }
    return StarPoint(at, radius, colour, glow)
}

/** From the faintest the eye sees to the brightest. */
private fun sizeOf(star: PageStar): Dp =
    lerp(Measure.starSmall, Measure.starLarge, brightness(star) * brightness(star))

private fun colourOf(star: PageStar, shown: Float): Color =
    lerp(FixedColors.starCool, FixedColors.starWarm, star.warmth * WARMEST)
        .copy(alpha = (FAINTEST + (1 - FAINTEST) * brightness(star)) * shown)

/** 1 for a star of magnitude 0 or brighter, 0 for the faintest shown. */
private fun brightness(star: PageStar): Float = (1 - star.magnitude / LAST_MAGNITUDE).coerceIn(0f, 1f)

/** How much of the sky a dp is: a phone's width is some 45 degrees, and the moon is drawn larger than it is. */
private const val DEGREES_A_DP = 0.115f

/** Over how much of the sky's foot the stars fade. */
private val StarsFade = Space.s40 * 3

/** How far from the moon's edge its light drowns the stars, as a share of its radius. */
private const val DROWNED = 0.35f
private const val WARMEST = 0.6f
private const val FAINTEST = 0.38f

/** The few stars this bright have a faint light of their own around them. */
private const val BRIGHT = 1.5f
private const val GLOW = 0.35f
private const val GLOW_REACH = 4f

/** No star is this near a word, and from there it takes this much more for one to be whole. */
internal val NearAWord = Space.s4
internal val FadeByAWord = Space.s12

private const val LAST_MAGNITUDE = 5.5f
