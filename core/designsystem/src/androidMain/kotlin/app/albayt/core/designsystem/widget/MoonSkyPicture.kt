package app.albayt.core.designsystem.widget

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.component.FadeByAWord
import app.albayt.core.designsystem.component.MoonKey
import app.albayt.core.designsystem.component.MoonPictures
import app.albayt.core.designsystem.component.NearAWord
import app.albayt.core.designsystem.component.distanceTo
import app.albayt.core.designsystem.component.haloPicture
import app.albayt.core.designsystem.component.lean
import app.albayt.core.designsystem.component.moon
import app.albayt.core.designsystem.component.star
import app.albayt.core.designsystem.component.starPoints
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.Measure
import kotlinx.coroutines.Dispatchers
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The sky over the moon's widget, as the moon's page draws it: [moon] of [radius] at [middle], its light, and its
 * stars, none of them behind [words] or past the widget's round corners. [size] and the places are in dp. It has no
 * ground of its own, which is the widget's, so that a clear one shows the wallpaper between the stars.
 */
@Suppress("LongParameterList") // the sky, and where each thing in it stands
internal suspend fun moonSky(
    context: Context,
    moon: WidgetMoon,
    size: Size,
    middle: Offset,
    radius: Float,
    words: Rect,
): ImageBitmap {
    // A picture is carried to another process: a very large widget's is made a little coarser than the screen.
    val screen = context.resources.displayMetrics
    val most = screen.widthPixels.toFloat() * screen.heightPixels * MOST_OF_A_SCREEN
    val dot = min(screen.density, sqrt(most / (size.width * size.height)))
    val sky = size * dot
    val picture = ImageBitmap(sky.width.roundToInt(), sky.height.roundToInt())
    val side = (2 * radius * dot).roundToInt()
    val key = MoonKey.of(side, moon.lit, moon.waxing, southernSky = false, moon.turn.lean(moon.waxing))
    val disc = MoonPictures.make(key, Dispatchers.Default)
    val halo = if (key.lit > 0) haloPicture(key) else null
    val (at, reach, text) = Triple(middle * dot, radius * dot, words * dot)
    CanvasDrawScope().draw(Density(dot), LayoutDirection.Ltr, Canvas(picture), sky) {
        val corner = CORNER * dot
        starPoints(moon.stars, moon.lit, sky, at, reach) { place ->
            val beside = (text.distanceTo(place) - NearAWord.toPx()) / FadeByAWord.toPx()
            if (place.inside(sky, corner)) beside else 0f
        }.forEach { point ->
            val clear = (text.distanceTo(point.at) - Measure.starClear.toPx()) / FadeByAWord.toPx()
            star(point, glowing = clear.coerceIn(0f, 1f))
        }
        inset(at.x - reach, at.y - reach, sky.width - at.x - reach, sky.height - at.y - reach) {
            moon(disc, halo, moon.turn.frame(moon.waxing), ColorFilter.tint(FixedColors.moonLit))
        }
    }
    return picture
}

private operator fun Rect.times(by: Float) = Rect(left * by, top * by, right * by, bottom * by)

/** Whether this is inside a [room] whose corners are round by [corner]. */
private fun Offset.inside(room: Size, corner: Float): Boolean {
    val across = max(corner - x, x - (room.width - corner))
    val down = max(corner - y, y - (room.height - corner))
    return across <= 0 || down <= 0 || hypot(across, down) <= corner * WITHIN_CORNER
}

/** The corners of the widget's ground. */
private const val CORNER = 22f

/** A star's own light does not cross the round of a corner either. */
private const val WITHIN_CORNER = 0.7f

/** Android carries a screen and a half of pictures for one widget, which may be drawn for four rooms. */
private const val MOST_OF_A_SCREEN = 0.3f
