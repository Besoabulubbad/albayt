package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.MoonKey
import app.albayt.core.designsystem.component.MoonPictures
import kotlinx.coroutines.Dispatchers
import kotlin.math.roundToInt

/** The moon as it is drawn: how much is lit, whether it grows, and whether it is seen from south of the equator. */
class WidgetMoon(val lit: Float, val waxing: Boolean, val southernSky: Boolean)

/**
 * What the widget of the moon says. The small one: [night] over [line]. The medium one: [nightOfMonth] over [lit] and
 * [riseAndSet]. Where no night is known the phase stands in its place, and is not said twice.
 */
class MoonWidgetSays(
    val title: String,
    val night: String,
    val line: String?,
    val nightOfMonth: String,
    val lit: String?,
    val riseAndSet: String?,
)

/** The widget of the moon (design v10 G1, G2): always dark, and the whole of it [opens] the moon's page. */
suspend fun moonWidget(context: Context, moon: WidgetMoon, says: MoonWidgetSays, opens: PendingIntent): WidgetForms {
    val words = WidgetWords(context)
    suspend fun RemoteViews.moon(side: Dp) {
        val pixels = (side.value * context.resources.displayMetrics.density).roundToInt()
        val key = MoonKey.of(pixels, moon.lit, moon.waxing, moon.southernSky)
        setImageViewBitmap(R.id.widget_moon, MoonPictures.make(key, Dispatchers.Default).asAndroidBitmap())
        setOnClickPendingIntent(R.id.widget_root, opens)
    }
    suspend fun small(headed: Boolean) = RemoteViews(context.packageName, R.layout.widget_moon_small).apply {
        moon(SmallMoon)
        word(words, R.id.widget_title, says.title, WidgetWord.Head, SmallRoom)
        word(words, R.id.widget_night, says.night, WidgetWord.Night, SmallRoom)
        word(words, R.id.widget_line, says.line, WidgetWord.Small, SmallRoom)
        if (!headed) setViewVisibility(R.id.widget_title, View.GONE)
    }
    val medium = RemoteViews(context.packageName, R.layout.widget_moon_medium).apply {
        moon(MediumMoon)
        word(words, R.id.widget_title, says.title, WidgetWord.Head, MediumRoom)
        word(words, R.id.widget_night, says.nightOfMonth, WidgetWord.Title, MediumRoom)
        word(words, R.id.widget_line, says.lit, WidgetWord.Small, MediumRoom)
        word(words, R.id.widget_line_2, says.riseAndSet, WidgetWord.Small, MediumRoom)
    }
    return WidgetForms(
        listOf(
            WidgetForm(SmallSide, SmallSide, small(headed = false)),
            WidgetForm(SmallSide, HeadedHeight, small(headed = true)),
            WidgetForm(MediumWidth, SmallSide, medium),
        ),
    )
}

/**
 * What the small moon is drawn at: it takes the room its cells leave it, 62 on the board and more on a phone whose
 * cells are taller, and a picture made smaller stays sharp where one made larger does not.
 */
private val SmallMoon = 132.dp
private val MediumMoon = 104.dp
private val SmallSide = 110.dp
private val HeadedHeight = 142.dp

/** Where the widest line, the rise with the set, has its room beside the moon. */
private val MediumWidth = 270.dp
private val SmallRoom = 126.dp
private val MediumRoom = 168.dp
