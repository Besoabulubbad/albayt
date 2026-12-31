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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.Appearance
import app.albayt.core.localization.spokenLanguage
import app.albayt.core.platform.AlarmCall
import app.albayt.core.platform.Alarms
import app.albayt.feature.dhikr.DailyAlarmPage

/**
 * The page of an alarm that rings (ADR 0062; the board's T5), whole, for the window that shows it over a locked
 * screen. It is always dark, whatever look the person chose: it is met half asleep, often in a dark room. It is at
 * the person's size of text, and shows the alarm for as long as it rings.
 *
 * - **«اقرأ الآن»** makes the alarm quiet and tells the window ([onRead]), which opens the app at the reading.
 * - **«بعد عشر دقائق»** and **«ليس الآن»** make it quiet, the first to ring once more. **Back is «ليس الآن».**
 * - **When nothing rings any more** (an answer here or on the notification, or the five minutes are over) the
 *   window is told to close ([onClose]). The page keeps its last words until it has.
 *
 * It is given all it needs ([alarms], [textScale], [reducedMotion]) and asks the rest of the app for nothing: its
 * window may be shown before the phone's first unlock after a restart, in a process where nothing else of the app
 * is started (ADR 0064).
 */
@Composable
internal fun AlarmScreen(
    alarms: Alarms,
    textScale: Float,
    reducedMotion: Boolean,
    onRead: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringing by alarms.ringing.collectAsState()
    var shown by remember { mutableStateOf<AlarmCall?>(null) }
    ringing?.let { shown = it }
    LaunchedEffect(ringing) { if (ringing == null) onClose() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = alarms::stop,
    )
    val call = shown ?: return
    // The process speaks the kept language since its start: this page has no graph to ask.
    AppTheme(ThemeMode.Dark, spokenLanguage(), textScale = textScale, reducedMotion = reducedMotion) {
        SystemBars(Appearance.Dark, dark = true)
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
