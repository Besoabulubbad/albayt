package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import org.koin.compose.koinInject

/**
 * The root composable for Android and iOS: the theme, in the look the person chose in الإعدادات (design v10 A3),
 * around the app's shell.
 *
 * Nothing is drawn before that look is read from the device, so the app never opens in one look and jumps to
 * another. [onReady] is called once it is known; Android keeps its splash until then.
 */
@Composable
fun App(modifier: Modifier = Modifier, onReady: () -> Unit = {}) {
    val settings = koinInject<AppSettings>()
    val look by produceState<Look?>(null, settings) { settings.look.collect { value = it } }
    val chosen = look ?: return
    LaunchedEffect(Unit) { onReady() }
    val mode = when (chosen.appearance) {
        Appearance.System -> ThemeMode.System
        Appearance.Light -> ThemeMode.Light
        Appearance.Dark -> ThemeMode.Dark
    }
    AppTheme(mode = mode, textScale = chosen.textScale) {
        AppScaffold(modifier, chosen.appearance)
    }
}

/**
 * The phone's own bars over the app follow the app's look, not the phone's: their icons are dark on a light app and
 * light on a dark one, also when الإعدادات chose the other side than the phone's. The shell calls it, since a page
 * that is always dark (the Moon page) takes the dark side whatever was chosen.
 */
@Composable
internal expect fun SystemBars(appearance: Appearance, dark: Boolean)
