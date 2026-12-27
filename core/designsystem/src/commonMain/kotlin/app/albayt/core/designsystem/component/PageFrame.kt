package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect
import app.albayt.core.designsystem.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.math.roundToInt

/**
 * Where a picture that takes time is made (the frame of pages 1 and 2, the moon): off the main thread, except in
 * previews and screenshots, which need it at once.
 */
internal val LocalFrameDrawing = staticCompositionLocalOf<CoroutineContext> { Dispatchers.Default }

/**
 * The illuminated frame of pages 1 and 2 behind the page's lines, with the surah's name ([band]) in its title. The
 * order and the ayah count, which the band's medallions show on other pages, are read out with the name, at
 * [titleOrder] among what a screen reader is given on the page.
 *
 * The picture takes time to make, and is of one [layout] and one set of colours. Until the one for these is made the
 * page is its words on bare paper: a picture made for another size stands elsewhere, and its bands run over the words.
 */
@Composable
internal fun PageFrame(
    layout: FrameLayout,
    band: PrintedLine.Band?,
    surahNames: FontFamily?,
    modifier: Modifier = Modifier,
    titleOrder: Float = 0f,
) {
    val colors = if (AppTheme.page.paper.luminance() > HALF) FrameColors.Light else FrameColors.Dark
    val drawing = LocalFrameDrawing.current
    val made by produceState<Made?>(null, layout, colors) {
        value = Made(layout, colors, withContext(drawing) { drawFrame(layout, colors) })
    }
    val drawn = Modifier.drawBehind {
        made?.takeIf { it.layout == layout && it.colors == colors }?.picture?.let {
            // One to one, on whole pixels, to stay sharp; larger only where the picture's size is capped.
            val place = layout.onPage(Rect(0f, 0f, FrameLayout.WIDTH, layout.height)).roundToIntRect()
            val size = if (layout.unit > FrameLayout.FINEST) place.size else IntSize(it.width, it.height)
            drawImage(it, dstOffset = place.topLeft, dstSize = size, filterQuality = FilterQuality.High)
        }
    }
    Box(modifier.fillMaxSize().then(drawn)) {
        if (band != null) {
            val title = layout.onPage(layout.title)
            val spoken = band.spoken()
            Box(
                Modifier.placedAt(title).clearAndSetSemantics {
                    heading()
                    contentDescription = spoken
                    traversalIndex = titleOrder
                },
                contentAlignment = Alignment.Center,
            ) {
                val height = with(LocalDensity.current) { title.height.toDp() }
                BandName(band, height, surahNames, share = TITLE_SHARE)
            }
        }
    }
}

/** A frame's [picture], with what it was made for. */
private class Made(val layout: FrameLayout, val colors: FrameColors, val picture: ImageBitmap)

/** A part of the frame in the page's pixels. */
internal fun FrameLayout.onPage(part: Rect) = Rect(part.topLeft * unit + origin, part.size * unit)

/** The area of the page's lines in pixels. */
internal fun FrameLayout.lines(): PageArea {
    val area = onPage(text)
    return PageArea(area.width.roundToInt(), area.height.roundToInt())
}

/** Places the content exactly at [area] (pixels) of the space given, whatever the reading direction. */
internal fun Modifier.placedAt(area: Rect) = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(area.width.roundToInt(), area.height.roundToInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(area.left.roundToInt(), area.top.roundToInt())
    }
}

private const val HALF = 0.5f

/** The surah's name in the title, as a share of its height. */
private const val TITLE_SHARE = 0.72f
