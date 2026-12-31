package app.albayt.feature.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** «التنزيلات» with its ViewModel and navigation; [DownloadsScreen] is the stateless part. */
@Composable
fun DownloadsRoute(navigator: Navigator, viewModel: DownloadsViewModel = koinViewModel()) {
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DownloadsEffect.Back -> navigator.back()
        }
    }
    val notifications = rememberNotificationPermission()
    val leave = rememberDownloadsLeave(notifications)
    DownloadsScreen(
        state = state,
        onIntent = { intent ->
            // The first download asks to show its progress in the phone's notifications, and does not wait for it.
            val starts = intent is DownloadsIntent.Download || intent == DownloadsIntent.DownloadAll
            if (starts) leave.started()
            viewModel.onIntent(intent)
        },
        reducedMotion = motion.reduceMotion,
        onNotify = { notifications.request(orSettings = true) }.takeUnless { notifications.allowed },
    )
    DownloadsLeaveSheet(leave, motion.reduceMotion)
}
