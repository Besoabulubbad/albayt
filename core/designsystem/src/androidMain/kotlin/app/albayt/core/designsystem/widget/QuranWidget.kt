package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.tokens.Measure

/** A row under the doors: a search with its [day], or a surah with none. */
class QuranWidgetRow(val text: String, val day: String?, val press: PendingIntent)

/** Where the sun is at a recitation's time; a time the person set themselves has the clock. */
enum class WidgetSun(@param:DrawableRes internal val icon: Int) {
    Dawn(R.drawable.widget_icon_sun_dawn),
    Morning(R.drawable.widget_icon_sun_morning),
    Evening(R.drawable.widget_icon_sun_evening),
    Own(R.drawable.widget_icon_alarm),
}

/** «تلاوة اليوم» on the widget: its [title], where the person is in it ([line]), and what comes [next]. */
class QuranWidgetDay(
    val title: String,
    val line: String,
    val next: String?,
    val sun: WidgetSun,
    val press: PendingIntent,
)

/** What the widget of قُرآن says, and what each of its parts opens. */
@Suppress("LongParameterList") // one for each thing it says
class QuranWidgetSays(
    val title: String,
    val search: String,
    val index: String,
    val juz: String,
    val shelf: String,
    /** Null where the reading cannot be read. */
    val day: QuranWidgetDay?,
    /** «آخر ما بحثت عنه» over [rows]; null when the rows are surahs. */
    val rowsTitle: String?,
    val rows: List<QuranWidgetRow>,
)

/** What a press on each part of the widget of قُرآن opens. The ground's opens the index. */
class QuranWidgetPresses(
    val search: PendingIntent,
    val index: PendingIntent,
    val juz: PendingIntent,
    val shelf: PendingIntent,
)

/**
 * The widget of قُرآن (design v10 G5; ADR 0066). The search is always there. Under it, as far as the height goes: the
 * day's recitation, the three doors into the index, and three rows. As the room shrinks the rows go first, then the
 * doors, then the recitation, whose place the doors take: they are lower. The person may want it [withDay] or without.
 */
fun quranWidget(
    drawing: WidgetDrawing,
    says: QuranWidgetSays,
    presses: QuranWidgetPresses,
    withDay: Boolean = true,
): RemoteViews {
    val height = drawing.room.height
    val day = says.day.takeIf { withDay && height >= (AROUND + SEARCH + DAY) * ALMOST }
    val withDoors = AROUND + SEARCH + DOORS + if (day != null) DAY else 0f
    val doors = day == null || height >= withDoors * ALMOST
    val rows = doors && height >= (withDoors + ROWS) * ALMOST
    val laidOut = AROUND + SEARCH + (if (day != null) DAY else 0f) + (if (doors) DOORS else 0f) + if (rows) ROWS else 0f
    val asked = WidgetWords.asked(drawing.context, drawing.look.text)
    val spare = if (rows) ROWS_SPARE else SPARE
    val scale = WidgetScale(drawing.room, BOARD_WIDTH, fixed = 0f, words = laidOut, asked, spare)
    val sheet = WidgetSheet(drawing, R.layout.widget_quran, scale)
    val inside = drawing.room.width - AROUND
    val gaps = GAP * listOf(day != null, doors, rows).count { it }
    val (shared, weights) = height - AROUND - gaps to laidOut - AROUND - gaps
    // The field stops growing with the room before the rest does; what is then left over stands over and under it all.
    val spareRoom = (shared - Measure.widgetFieldMost.value * weights / SEARCH).coerceAtLeast(0f) / 2
    with(sheet) {
        padding(R.id.widget_content, EDGE, EDGE + spareRoom, EDGE, EDGE + spareRoom)
        views.setContentDescription(R.id.widget_ground, says.title)
        views.setOnClickPendingIntent(R.id.widget_root, presses.index)
        surface(R.id.widget_search_ground)
        icon(R.id.widget_search_icon, SEARCH_ICON, WidgetInk.Muted)
        press(R.id.widget_search, says.search, presses.search)
        val beside = FIELD_SIDES + sized(SEARCH_ICON)
        word(R.id.widget_search_word, says.search, WidgetWord.Field, inside - beside, WidgetInk.Muted)
        show(R.id.widget_day, day != null)
        day?.let { day(it, inside) }
        show(R.id.widget_doors, doors)
        if (doors) doors(says, presses, inside)
        show(R.id.widget_rows, rows)
        bare = true
        if (rows) rows(says, inside - ROW_SIDES)
    }
    return sheet.views
}

private fun WidgetSheet.day(day: QuranWidgetDay, inside: Float) {
    surface(R.id.widget_day_ground)
    icon(R.id.widget_day_icon, DAY_ICON, WidgetInk.Text, day.sun.icon)
    press(R.id.widget_day, listOfNotNull(day.title, day.line, day.next).joinToString("، "), day.press)
    val beside = laid(DAY_ICON) + AFTER_ICON
    val room = inside - DAY_SIDES - beside
    val title = word(R.id.widget_day_title, day.title, WidgetWord.Day, room)
    val left = room - widthOf(title) - BETWEEN
    val next = day.next?.takeIf { left > 0 && fits(it, WidgetWord.Line, left) }
    word(R.id.widget_day_next, next, WidgetWord.Line, left, WidgetInk.Muted)
    word(R.id.widget_day_line, day.line, WidgetWord.Line, room, WidgetInk.Muted)
    // The sun stands on the first line; the second begins where the first's words do.
    padding(R.id.widget_day_second, beside, 0f, 0f, 0f)
}

private class DoorPlace(val door: Int, val ground: Int, val icon: Int, val word: Int)

private val Doors = listOf(
    DoorPlace(R.id.widget_index, R.id.widget_index_ground, R.id.widget_index_icon, R.id.widget_index_word),
    DoorPlace(R.id.widget_juz, R.id.widget_juz_ground, R.id.widget_juz_icon, R.id.widget_juz_word),
    DoorPlace(R.id.widget_shelf, R.id.widget_shelf_ground, R.id.widget_shelf_icon, R.id.widget_shelf_word),
)

private fun WidgetSheet.doors(says: QuranWidgetSays, presses: QuranWidgetPresses, inside: Float) {
    val texts = listOf(says.index, says.juz, says.shelf)
    val opens = listOf(presses.index, presses.juz, presses.shelf)
    val door = (inside - 2 * BETWEEN_DOORS) / Doors.size - DOOR_SIDES
    val beside = door - sized(DOOR_ICON) - DOOR_GAP
    // A door too narrow for its word and its icon has its word.
    val icons = texts.all { fits(it, WidgetWord.Door, beside) }
    val room = if (icons) beside else door
    val growth = growth(texts, WidgetWord.Door, room)
    Doors.forEachIndexed { at, place ->
        surface(place.ground)
        show(place.icon, icons)
        icon(place.icon, DOOR_ICON)
        word(place.word, texts[at], WidgetWord.Door, room, growth = growth)
        press(place.door, texts[at], opens[at])
    }
}

private class RowPlace(val row: Int, val word: Int, val day: Int)

private val Rows = listOf(
    RowPlace(R.id.widget_row_1, R.id.widget_row_1_word, R.id.widget_row_1_day),
    RowPlace(R.id.widget_row_2, R.id.widget_row_2_word, R.id.widget_row_2_day),
    RowPlace(R.id.widget_row_3, R.id.widget_row_3_word, R.id.widget_row_3_day),
)

private fun WidgetSheet.rows(says: QuranWidgetSays, room: Float) {
    word(R.id.widget_rows_title, says.rowsTitle, WidgetWord.Line, room, WidgetInk.Muted)
    Rows.forEachIndexed { at, place ->
        val row = says.rows.getOrNull(at)
        // A row that is not there keeps its room, so that the ones there stay where they are read.
        views.setViewVisibility(place.row, if (row == null) View.INVISIBLE else View.VISIBLE)
        if (row != null) {
            val day = word(place.day, row.day, WidgetWord.Line, room, WidgetInk.Muted)
            word(place.word, row.text, WidgetWord.Row, room - widthOf(day) - BETWEEN)
            press(place.row, listOfNotNull(row.text, row.day).joinToString("، "), row.press)
        }
    }
}

/** The heights the layout's parts were laid out for, each with the gap over it; its weights are the same numbers. */
private const val EDGE = 13f
private const val AROUND = 2 * EDGE
private const val GAP = 8f
private const val SEARCH = 44f
private const val DAY = 70f
private const val DOORS = 48f
private const val ROWS = 112f

/** A part is there from a little under its height: everything is then drawn that little smaller. */
private const val ALMOST = 0.95f
private val BOARD_WIDTH = Measure.widgetRoom.value

/** How much larger the words may be than they are, each in the height its place has already: a row has the least. */
private const val SPARE = 1.3f
private const val ROWS_SPARE = 1.15f

private const val SEARCH_ICON = 18f
private const val FIELD_SIDES = 37f
private const val DAY_ICON = 26f
private const val AFTER_ICON = 11f
private const val DAY_SIDES = 26f
private const val DOOR_ICON = 16f
private const val DOOR_SIDES = 12f
private const val DOOR_GAP = 5f
private const val BETWEEN_DOORS = 8f
private const val ROW_SIDES = 8f
private const val BETWEEN = 10f
