package app.albayt.core.designsystem.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import app.albayt.core.designsystem.tokens.Shares
import kotlin.math.min

/** The room a home screen gives a widget, in its own dp. */
data class WidgetRoom(val width: Float, val height: Float)

/**
 * One drawing of a widget: in which [room], how the person wants it ([look]), whether its words are read from the
 * right ([rtl]), and whether the wallpaper behind it is a bright one, on which the phone writes in black
 * ([brightWallpaper]).
 */
class WidgetDrawing(
    val context: Context,
    val room: WidgetRoom,
    val look: WidgetLook,
    val rtl: Boolean = true,
    val brightWallpaper: Boolean = false,
)

/**
 * The rooms a widget stands in, as the home screen says them in [options]: from Android 12 each of them, held upright
 * and on its side; before it the upright one, by the least width and the most height. A home screen that has said
 * nothing yet gives [otherwise].
 */
fun widgetRooms(options: Bundle?, otherwise: WidgetRoom): List<WidgetRoom> {
    val said = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        @Suppress("DEPRECATION") // the one that names its class is of Android 13
        options?.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty()
            .map { WidgetRoom(it.width, it.height) }
    } else {
        emptyList()
    }
    val upright = WidgetRoom(
        (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0).toFloat(),
        (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0).toFloat(),
    )
    return (said + upright).filter { it.width > 0 && it.height > 0 }.distinct().take(MOST_ROOMS)
        .ifEmpty { listOf(otherwise) }
}

/** The widget drawn for each of [rooms]: a home screen of Android 12 or later takes the one that fits it. */
suspend fun drawnFor(rooms: List<WidgetRoom>, draw: suspend (WidgetRoom) -> RemoteViews): RemoteViews =
    if (rooms.size > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RemoteViews(rooms.associate { SizeF(it.width, it.height) to draw(it) })
    } else {
        draw(rooms.first())
    }

/** Two ways to hold the phone, and the two screens of one that folds. */
private const val MOST_ROOMS = 4

/**
 * How large the parts of a widget are drawn in [room], against the [width] and the height ([fixed] and [words]
 * together) they were laid out for: the parts ([parts]) grow with the room, and the words ([text]) grow also by what
 * the person asked for ([asked]), as far as the height holds them, or as their places have to [spare] as they are.
 */
internal class WidgetScale(
    room: WidgetRoom,
    width: Float,
    fixed: Float,
    words: Float,
    asked: Float,
    spare: Float = 1f,
) {
    val parts: Float = min(room.width / width, room.height / (fixed + words)).coerceIn(LEAST, MOST)
    val text: Float = parts * min(asked, ((room.height / parts - fixed) / words).coerceAtLeast(spare))

    private companion object {
        const val LEAST = 0.8f
        const val MOST = 1 + Shares.widgetGrowMost
    }
}
