package app.albayt.app.shared

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.albayt.core.platform.RingingAlarm
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.setResourceReaderAndroidContext

/**
 * Shows the page of the alarm that rings in this window ([AlarmScreen]), with nothing else of the app (ADR 0064):
 * the window lives in the alarm's own process, which may run before the phone's first unlock after a restart.
 *
 * The page's words and fonts are the app's own resources, which find the phone through a part of the library that
 * Android makes only in the app's first process. Here it is told by hand, as the library's makers provide for where
 * that part cannot be made.
 */
@OptIn(ExperimentalResourceApi::class)
fun ComponentActivity.showRingingAlarm(onRead: () -> Unit, onClose: () -> Unit) {
    setResourceReaderAndroidContext(applicationContext)
    val alarm = RingingAlarm(this)
    setContent {
        AlarmScreen(
            alarms = alarm.alarms,
            textScale = alarm.textScale,
            reducedMotion = alarm.reduceMotion,
            onRead = onRead,
            onClose = onClose,
        )
    }
}
