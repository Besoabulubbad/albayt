package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.DialState

/** The widget of the radio (design v10 G1). [dial] plays or stops in place; the rest [opens] the radio's page. */
fun radioWidget(context: Context, says: RadioWidgetSays, dial: PendingIntent, opens: PendingIntent): WidgetForms {
    val words = WidgetWords(context)
    fun small(headed: Boolean) = RemoteViews(context.packageName, R.layout.widget_radio_small).apply {
        shared(words, says, dial, opens, SmallRoom)
        word(words, R.id.widget_station, says.problem ?: says.station, WidgetWord.Door, SmallRoom)
        setViewVisibility(R.id.widget_head, if (headed) View.VISIBLE else View.GONE)
    }
    val medium = RemoteViews(context.packageName, R.layout.widget_radio_medium).apply {
        shared(words, says, dial, opens, MediumRoom)
        word(words, R.id.widget_station, says.station, WidgetWord.Title, MediumRoom)
        word(words, R.id.widget_now, says.problem ?: says.now, WidgetWord.Small, MediumRoom)
        word(words, R.id.widget_next, says.next.takeIf { says.problem == null }, WidgetWord.Small, MediumRoom)
    }
    return WidgetForms(
        listOf(
            WidgetForm(SmallSide, SmallSide, small(headed = false)),
            WidgetForm(SmallSide, HeadedHeight, small(headed = true)),
            WidgetForm(MediumWidth, SmallSide, medium),
        ),
    )
}

private fun RemoteViews.shared(
    words: WidgetWords,
    says: RadioWidgetSays,
    dial: PendingIntent,
    opens: PendingIntent,
    room: Dp,
) {
    word(words, R.id.widget_title, says.title, WidgetWord.Head, room - HeadParts)
    setOnClickPendingIntent(R.id.widget_root, opens)
    setOnClickPendingIntent(R.id.widget_dial, dial)
    setContentDescription(R.id.widget_dial, says.dial)
    setImageViewResource(
        R.id.widget_dial,
        when (says.state) {
            DialState.Playing -> R.drawable.widget_dial_playing
            DialState.Loading -> R.drawable.widget_dial_loading
            DialState.Stopped, DialState.Off -> R.drawable.widget_dial_stopped
        },
    )
    setViewVisibility(R.id.widget_on_air, if (says.state == DialState.Playing) View.VISIBLE else View.INVISIBLE)
    setContentDescription(R.id.widget_on_air, says.onAir)
}

private val SmallSide = 110.dp
private val HeadedHeight = 142.dp
private val MediumWidth = 270.dp

/** Inside the narrowest drawing: two cells, and 270 less the dial of 104 with its 16 and the 14 on each side. */
private val SmallRoom = 124.dp
private val MediumRoom = 122.dp

/** The mark with its gap, and the dot, on the title's line. */
private val HeadParts = 34.dp
