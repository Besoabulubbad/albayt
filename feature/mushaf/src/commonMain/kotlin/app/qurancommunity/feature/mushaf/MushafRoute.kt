package app.qurancommunity.feature.mushaf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.qurancommunity.core.navigation.DownloadsKey
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.navigation.Navigator
import app.qurancommunity.core.platform.MotionSettings
import app.qurancommunity.core.platform.ShareSheet
import app.qurancommunity.core.platform.rememberNotificationPermission
import app.qurancommunity.core.ui.CollectEffects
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
            is MushafEffect.OpenElsewhere -> navigator.resetTo(effect.path)
            MushafEffect.OpenDownloads -> navigator.goTo(DownloadsKey)
            is MushafEffect.Share -> share.shareText(effect.text)
            is MushafEffect.Copy -> clipboard.setText(AnnotatedString(effect.text))
        }
    }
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
