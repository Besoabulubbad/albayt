package app.albayt

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import app.albayt.app.shared.outside.HomeWidgets
import app.albayt.app.shared.outside.showWidgetSettings

/**
 * The settings of one widget of the home screen (ADR 0066), opened by the gear of the radio's, by a long press on any
 * of them from Android 12, and as one is placed before it. The wallpaper is seen behind it, as it is behind the widget.
 *
 * A widget is placed whether or not anything is chosen for it, so the answer to the home screen is always yes.
 */
class WidgetSettingsActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        inAppLanguage(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val widget = HomeWidgets.of(this, id) ?: return finish()
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        showWidgetSettings(widget, id, onDone = ::finish)
    }
}
