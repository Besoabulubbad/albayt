package app.albayt.core.designsystem.widget

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.ui.unit.Dp
import kotlin.math.pow

/** One drawing of a widget, for a room of [width] by [height] or more. */
class WidgetForm internal constructor(internal val width: Dp, internal val height: Dp, internal val views: RemoteViews)

/**
 * The drawings of one widget, the smallest first. Of those that fit the room it gave, the home screen takes the one
 * nearest to it in width and height together; a phone before Android 12 cannot choose, and is given the one that rule
 * takes for the room it says it has.
 */
class WidgetForms internal constructor(private val forms: List<WidgetForm>) {

    fun views(options: Bundle?): RemoteViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RemoteViews(forms.associate { SizeF(it.width.value, it.height.value) to it.views })
    } else {
        // Held upright, the home screen gives the least width and the most height it names.
        val width = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
        val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
        fitting(width.toFloat(), height.toFloat())
    }

    /** Android's own rule (`RemoteViews`, by sizes): the nearest drawing that fits; the smallest where none does. */
    internal fun fitting(width: Float, height: Float): RemoteViews = forms
        .filter { it.width.value <= width && it.height.value <= height }
        .minByOrNull { (width - it.width.value).pow(2) + (height - it.height.value).pow(2) }
        .let { it ?: forms.first() }.views
}
