package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.R

/** A row of the large widget: a search with its [day], or a surah with none. */
class QuranWidgetRow(val text: String, val day: String?, val press: PendingIntent)

/** What the widget of قُرآن says, and what each of its parts opens. */
class QuranWidgetSays(
    val title: String,
    val search: String,
    val index: String,
    val juz: String,
    val shelf: String,
    /** «آخر ما بحثت عنه» over [rows]; null when the rows are surahs. */
    val rowsTitle: String?,
    val rows: List<QuranWidgetRow>,
)

/** What a press on each part of the widget of قُرآن opens. The title's opens the index. */
class QuranWidgetPresses(
    val search: PendingIntent,
    val index: PendingIntent,
    val juz: PendingIntent,
    val shelf: PendingIntent,
)

/** The widget of قُرآن (design v10 G1, G2): medium, and large where the home screen gives it the height. */
fun quranWidget(context: Context, says: QuranWidgetSays, presses: QuranWidgetPresses): WidgetForms {
    val words = WidgetWords(context)
    fun medium(width: Dp, headed: Boolean) = RemoteViews(context.packageName, R.layout.widget_quran_medium).apply {
        val doors = listOf(says.index, says.juz, says.shelf)
        head(words, says, presses, DoorRoom, words.together(doors, WidgetWord.Door, width - AroundChips))
        setViewVisibility(R.id.widget_head, if (headed) View.VISIBLE else View.GONE)
    }
    val tall = RemoteViews(context.packageName, R.layout.widget_quran_tall).apply {
        head(words, says, presses, DoorRoom)
    }
    val large = RemoteViews(context.packageName, R.layout.widget_quran_large).apply {
        head(words, says, presses, DoorRoom)
        word(words, R.id.widget_rows_title, says.rowsTitle, WidgetWord.Small, WholeRoom)
        Rows.forEachIndexed { index, place -> row(words, place, says.rows.getOrNull(index)) }
    }
    return WidgetForms(
        listOf(
            WidgetForm(LeastWidth, LeastHeight, medium(LeastWidth, headed = false)),
            WidgetForm(LeastWidth, HeadedHeight, medium(LeastWidth, headed = true)),
            WidgetForm(BoardWidth, LeastHeight, medium(BoardWidth, headed = false)),
            WidgetForm(BoardWidth, HeadedHeight, medium(BoardWidth, headed = true)),
            WidgetForm(LeastWidth, TallHeight, tall),
            WidgetForm(BoardWidth, TallHeight, tall),
            WidgetForm(LeastWidth, LargeHeight, large),
            WidgetForm(BoardWidth, LargeHeight, large),
        ),
    )
}

@Suppress("LongParameterList") // [growth] is the doors', where they stand beside each other
private fun RemoteViews.head(
    words: WidgetWords,
    says: QuranWidgetSays,
    presses: QuranWidgetPresses,
    door: Dp,
    growth: Float? = null,
) {
    word(words, R.id.widget_title, says.title, WidgetWord.Head, WholeRoom)
    setOnClickPendingIntent(R.id.widget_root, presses.index)
    press(words, R.id.widget_search, R.id.widget_search_word, says.search, WidgetWord.Field, WholeRoom, presses.search)
    press(words, R.id.widget_index, R.id.widget_index_word, says.index, WidgetWord.Door, door, presses.index, growth)
    press(words, R.id.widget_juz, R.id.widget_juz_word, says.juz, WidgetWord.Door, door, presses.juz, growth)
    press(words, R.id.widget_shelf, R.id.widget_shelf_word, says.shelf, WidgetWord.Door, door, presses.shelf, growth)
}

@Suppress("LongParameterList") // the part, its word, how it is written and what it opens
private fun RemoteViews.press(
    words: WidgetWords,
    part: Int,
    place: Int,
    text: String,
    word: WidgetWord,
    room: Dp,
    press: PendingIntent,
    growth: Float? = null,
) {
    word(words, place, text, word, room, growth)
    setContentDescription(part, text)
    setOnClickPendingIntent(part, press)
}

private class RowPlace(val row: Int, val word: Int, val day: Int)

private val Rows = listOf(
    RowPlace(R.id.widget_row_1, R.id.widget_row_1_word, R.id.widget_row_1_day),
    RowPlace(R.id.widget_row_2, R.id.widget_row_2_word, R.id.widget_row_2_day),
    RowPlace(R.id.widget_row_3, R.id.widget_row_3_word, R.id.widget_row_3_day),
)

private fun RemoteViews.row(words: WidgetWords, place: RowPlace, row: QuranWidgetRow?) {
    // A row that is not there keeps its room, so that the ones there stay where they are read.
    setViewVisibility(place.row, if (row == null) View.INVISIBLE else View.VISIBLE)
    if (row == null) return
    word(words, place.word, row.text, WidgetWord.Row, RowRoom)
    word(words, place.day, row.day, WidgetWord.Small, DayRoom)
    setContentDescription(place.row, listOfNotNull(row.text, row.day).joinToString("، "))
    setOnClickPendingIntent(place.row, row.press)
}

private val LeastWidth = 250.dp

/** Four cells of a phone of 360 or more: the board's own is 324. */
private val BoardWidth = 300.dp

/** What is beside the doors' words on their line: the edges, and each door's icon, room and gap. */
private val AroundChips = 158.dp
private val LeastHeight = 90.dp

/** Under this the head would push the doors out. */
private val HeadedHeight = 134.dp

/** The least that holds the round doors under the field. */
private val TallHeight = 184.dp
private val LargeHeight = 288.dp

/** The room for words inside the narrowest drawing: 250 less the 14 on each side. */
private val WholeRoom = 190.dp
private val DoorRoom = 70.dp
private val RowRoom = 156.dp
private val DayRoom = 60.dp
