package app.albayt.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.platform.AlarmCall
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.MotionSettings
import app.albayt.feature.dhikr.DailyAlarmPage
import org.koin.compose.koinInject

/**
 * The page of an alarm that rings (ADR 0062), whole, for the window that shows it over a locked screen. It is drawn
 * in the look the person chose, at their size of text, and shows the alarm for as long as it rings.
 *
 * - **«اقرأ الآن»** makes the alarm quiet and tells the window ([onRead]), which opens the app at the reading.
 * - **«بعد عشر دقائق»** and **«ليس الآن»** make it quiet, the first to ring once more.
 * - **When nothing rings any more** (an answer here or on the notification, or the five minutes are over) the
 *   window is told to close ([onClose]). The page keeps its last words until it has.
 */
@Composable
fun AlarmScreen(onRead: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val alarms = koinInject<Alarms>()
    val settings = koinInject<AppSettings>()
    val look by produceState<Look?>(null, settings) { settings.look.collect { value = it } }
    val ringing by alarms.ringing.collectAsState()
    var shown by remember { mutableStateOf<AlarmCall?>(null) }
    ringing?.let { shown = it }
    LaunchedEffect(ringing) { if (ringing == null) onClose() }
    val chosen = look ?: return
    val call = shown ?: return
    val mode = when (chosen.appearance) {
        Appearance.System -> ThemeMode.System
        Appearance.Light -> ThemeMode.Light
        Appearance.Dark -> ThemeMode.Dark
    }
    AppTheme(mode = mode, textScale = chosen.textScale, reducedMotion = koinInject<MotionSettings>().reduceMotion) {
        SystemBars(chosen.appearance, dark = false)
        Box(modifier.fillMaxSize().background(AppTheme.colors.bg).safeDrawingPadding()) {
            DailyAlarmPage(
                call = call,
                onRead = {
                    alarms.stop()
                    onRead()
                },
                onLater = alarms::later,
                onNotNow = alarms::stop,
            )
        }
    }
}
