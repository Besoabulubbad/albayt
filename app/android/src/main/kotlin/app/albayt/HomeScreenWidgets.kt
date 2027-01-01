package app.albayt

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import app.albayt.app.shared.outside.HomeWidget
import app.albayt.app.shared.outside.HomeWidgetParts
import app.albayt.app.shared.outside.HomeWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * What Android tells each widget of the home screen (docs/specs/screens/outside.md): it was placed, resized or
 * removed, or the moment it waited for has come. What it says and how it is drawn is [HomeWidgets]'.
 */
sealed class HomeScreenWidget(private val widget: HomeWidget) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            // The clock or the time zone was changed by hand: every moment and every day is another. After the app's
            // update the drawings are the new version's, and an alarm set by the old one is gone.
            HomeWidgets.ACTION_MOMENT,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ->
                working { HomeWidgets.refresh(context, widget) }
            HomeWidgets.ACTION_DIAL ->
                working { HomeWidgets.dial(context, intent.getBooleanExtra(HomeWidgets.EXTRA_PLAYING, false)) }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        working { HomeWidgets.refresh(context, widget) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        working { HomeWidgets.refresh(context, widget) }

    override fun onDeleted(context: Context, ids: IntArray) = working { HomeWidgets.forget(ids) }

    override fun onRestored(context: Context, oldIds: IntArray, newIds: IntArray) =
        working { HomeWidgets.moved(oldIds, newIds) }

    override fun onDisabled(context: Context) = HomeWidgets.removed(context, widget)

    /** Keeps the process for the work, which ends within the ten seconds a broadcast has. */
    private fun working(work: suspend () -> Unit) {
        val held = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                work()
            } finally {
                held.finish()
            }
        }
    }
}

/** قُرآن, medium and large (G1, G2). */
class QuranWidget : HomeScreenWidget(HomeWidget.Quran)

/** إذاعة القرآن, small and medium (G1). */
class RadioWidget : HomeScreenWidget(HomeWidget.Radio)

/** القمر, small and medium (G1, G2). */
class MoonWidget : HomeScreenWidget(HomeWidget.Moon)

internal val homeWidgetParts = HomeWidgetParts(
    providers = mapOf(
        HomeWidget.Quran to QuranWidget::class.java,
        HomeWidget.Radio to RadioWidget::class.java,
        HomeWidget.Moon to MoonWidget::class.java,
    ),
    window = MainActivity::class.java,
    settings = WidgetSettingsActivity::class.java,
)
