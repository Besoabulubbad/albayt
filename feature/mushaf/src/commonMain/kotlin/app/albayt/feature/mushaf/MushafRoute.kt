package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.ShareSheet
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The reader with its ViewModel and navigation; [MushafScreen] is the stateless part. */
@Composable
fun MushafRoute(key: MushafKey, navigator: Navigator) {
    val viewModel: MushafViewModel = koinViewModel { parametersOf(key) }
    val share = koinInject<ShareSheet>()
    val motion = koinInject<MotionSettings>()

    @Suppress("DEPRECATION") // LocalClipboard's ClipEntry differs per platform; this plain-text manager is common
    val clipboard = LocalClipboardManager.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MushafEffect.Back -> navigator.back()
            is MushafEffect.Open -> navigator.goTo(effect.key)
            MushafEffect.OpenDownloads -> navigator.goTo(DownloadsKey)
            is MushafEffect.Share -> share.shareText(effect.text)
            is MushafEffect.Copy -> clipboard.setText(AnnotatedString(effect.text))
        }
    }
    // Nothing is held before the settings are read, and nothing once the reader is not the screen in front.
    KeepScreenOn(on = state.look?.keepScreenOn == true, awake = koinInject<ScreenAwake>())
    val notifications = rememberNotificationPermission()
    MushafScreen(
        state = state,
        onIntent = { intent ->
            // As in «التنزيلات»: a download asks to show its progress.
            if (intent == MushafIntent.DownloadRecitation && !notifications.allowed) notifications.request()
            viewModel.onIntent(intent)
        },
        reducedMotion = motion.reduceMotion,
    )
}
