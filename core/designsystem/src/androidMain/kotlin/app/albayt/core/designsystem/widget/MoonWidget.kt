package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.graphics.Bitmap
import android.view.Gravity
import android.widget.RemoteViews
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.MoonTurn
import app.albayt.core.designsystem.component.PageStar
import app.albayt.core.designsystem.tokens.Measure
import kotlin.math.min

/** The moon as it is drawn: how much is lit, whether it grows, how it leans, and the stars that are around it now. */
class WidgetMoon(val lit: Float, val waxing: Boolean, val turn: MoonTurn, val stars: List<PageStar>)

/**
 * What the widget of the moon says. Under the moon: [night] and [line], or its [phase] alone where that is too long;
 * in a wide room, and beside the moon: [nightOfMonth], [lit] and [riseAndSet]. Where no night is known the phase
 * stands in its place, and is not said twice.
 */
class MoonWidgetSays(
    val title: String,
    val night: String,
    val line: String?,
    val phase: String,
    val nightOfMonth: String,
    val lit: String?,
    val riseAndSet: String?,
)

/**
 * The widget of the moon (design v10 G1, G2; ADR 0066), as the moon's own page draws it: the moon leaning as the one
 * outside does, its light, and the stars around it, each in its place. Always dark, whatever colour [drawing] asks for;
 * only how much of its ground is there is the person's. The whole of it [opens] the moon's page.
 */
suspend fun moonWidget(
    drawing: WidgetDrawing,
    moon: WidgetMoon,
    says: MoonWidgetSays,
    opens: PendingIntent,
): RemoteViews {
    val dark = WidgetDrawing(
        drawing.context,
        drawing.room,
        drawing.look.copy(colour = WidgetColour.Dark),
        drawing.rtl,
        drawing.brightWallpaper,
    )
    val room = drawing.room
    val beside = room.width >= BESIDE && room.width >= room.height * BESIDE_SHARE
    val asked = WidgetWords.asked(drawing.context, drawing.look.text)
    val scale = if (beside) {
        WidgetScale(room, WIDE_BOARD, fixed = BOARD - WIDE_WORDS, words = WIDE_WORDS, asked)
    } else {
        WidgetScale(room, BOARD, fixed = BOARD - WORDS, words = WORDS, asked)
    }
    val sheet = WidgetSheet(dark, R.layout.widget_moon, scale)
    sheet.bare = true
    sheet.views.setOnClickPendingIntent(R.id.widget_root, opens)
    sheet.views.setContentDescription(R.id.widget_sky, says.title)
    val (middle, radius, words) = if (beside) sheet.beside(room, says, drawing.rtl) else sheet.over(room, says)
    val sky = moonSky(drawing.context, moon, Size(room.width, room.height), middle, radius, words)
    sheet.views.setImageViewBitmap(R.id.widget_sky, sky.asAndroidBitmap())
    return sheet.views
}

/** Where the moon stands in the widget, and the words no star stands behind: all in dp from the top left. */
private data class MoonPlaced(val middle: Offset, val radius: Float, val words: Rect)

/** The moon in the middle, and the words under it. */
private fun WidgetSheet.over(room: WidgetRoom, says: MoonWidgetSays): MoonPlaced {
    val inside = room.width - 2 * EDGE
    val whole = room.width >= BESIDE
    val short = says.line?.let { if (fits(it, WidgetWord.Small, inside)) it else says.phase }
    val written = listOf(
        word(R.id.widget_night, if (whole) says.nightOfMonth else says.night, WidgetWord.Main, inside),
        word(R.id.widget_line, if (whole) says.lit else short, WidgetWord.Small, inside, WidgetInk.Muted),
        third(says.riseAndSet.takeIf { whole }, inside),
    )
    padding(R.id.widget_content, EDGE, EDGE, EDGE, FOOT)
    views.setInt(R.id.widget_content, "setGravity", Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
    val (wide, high) = sizeOf(written)
    val top = room.height - FOOT - high
    val radius = min(top - OVER - UNDER, room.width - 2 * EDGE) / 2
    val left = (room.width - wide) / 2
    return MoonPlaced(
        middle = Offset(room.width / 2, (OVER + top - UNDER) / 2),
        radius = radius,
        words = Rect(left, top, left + wide, room.height),
    )
}

/** The moon at the start, and the words beside it. */
private fun WidgetSheet.beside(room: WidgetRoom, says: MoonWidgetSays, rtl: Boolean): MoonPlaced {
    val radius = min(room.height - 2 * EDGE, room.width * MOON_SHARE) / 2
    val taken = 2 * radius + EDGE + AFTER_MOON
    val inside = room.width - taken - EDGE
    val written = listOf(
        word(R.id.widget_night, says.nightOfMonth, WidgetWord.Main, inside),
        word(R.id.widget_line, says.lit, WidgetWord.Small, inside, WidgetInk.Muted),
        third(says.riseAndSet, inside),
    )
    padding(R.id.widget_content, taken, EDGE, EDGE, EDGE)
    views.setInt(R.id.widget_content, "setGravity", Gravity.CENTER_VERTICAL or Gravity.START)
    val (wide, high) = sizeOf(written)
    val top = (room.height - high) / 2
    fun across(fromStart: Float) = if (rtl) room.width - fromStart else fromStart
    val (one, other) = across(taken) to across(taken + wide)
    return MoonPlaced(
        middle = Offset(across(EDGE + radius), room.height / 2),
        radius = radius,
        words = Rect(min(one, other), top, maxOf(one, other), top + high),
    )
}

/** The third line, which goes before the second does: it is there where its room holds the whole of it. */
private fun WidgetSheet.third(line: String?, inside: Float): Bitmap? = word(
    R.id.widget_line_2,
    line?.takeIf { fits(it, WidgetWord.Small, inside) },
    WidgetWord.Small,
    inside,
    WidgetInk.Muted,
)

private fun WidgetSheet.sizeOf(written: List<Bitmap?>): Pair<Float, Float> =
    written.maxOf(::widthOf) to written.map(::heightOf).sum()

private const val BOARD = 154f
private val WIDE_BOARD = Measure.widgetRoom.value

/** The moon stands beside its words in a room this wide, and this much wider than it is high. */
private const val BESIDE = 270f
private const val BESIDE_SHARE = 1.4f
private const val EDGE = 16f

/** Over the moon, between it and the words, and under them. */
private const val OVER = 14f
private const val UNDER = 6f
private const val FOOT = 11f
private const val AFTER_MOON = 18f
private const val MOON_SHARE = 0.36f

/** The heights of the two lines under the moon and of the three beside it, at the board's size. */
private const val WORDS = 52f
private const val WIDE_WORDS = 72f
