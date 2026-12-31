package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.PageColor
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Look
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.MotionSettings
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * The root composable for Android and iOS: the theme, in the look the person chose in الإعدادات (design v10 A3) and
 * with the Mushaf page in the colour chosen in «إعدادات القراءة» («لون الصفحة», Q5), around the app's shell.
 *
 * - Nothing is drawn before both are read from the device, so the app never opens in one look and jumps to another,
 *   and neither does the page. [onReady] is called once they are known; Android keeps its splash until then.
 * - The look carries the form of Quran text outside the page (ADR 0050); the design system's own drawing of a
 *   surah's name reads it from the theme, so no screen passes it on.
 * - At the first use on a phone the language is asked before the shell is there ([LanguageChoice.asks]).
 * - «لون الصفحة» sets the page's paper and ink alone. The theme carries them, so the reader's page and the ground the
 *   shell draws behind the phone's bars in the reader are one colour, from one place.
 */
@Composable
fun App(modifier: Modifier = Modifier, onReady: () -> Unit = {}) {
    val settings = koinInject<AppSettings>()
    val look by produceState<Look?>(null, settings) { settings.look.collect { value = it } }
    val reader = koinInject<ReaderSettings>()
    val page by produceState<PageTheme?>(null, reader) { reader.theme.collect { value = it } }
    val chosen = look ?: return
    val pageColor = when (page ?: return) {
        PageTheme.System -> PageColor.AsApp
        PageTheme.Light -> PageColor.Light
        PageTheme.Dark -> PageColor.Dark
    }
    LaunchedEffect(Unit) { onReady() }
    // The alarm's page is drawn at the person's size of text, and may be shown where their choices cannot be read
    // (before the phone's first unlock after a restart, ADR 0064): it is told the size here, each time it is known.
    val alarms = koinInject<Alarms>()
    val dispatchers = koinInject<DispatcherProvider>()
    LaunchedEffect(chosen.textScale) { withContext(dispatchers.io) { alarms.pageTextScale(chosen.textScale) } }
    val mode = when (chosen.appearance) {
        Appearance.System -> ThemeMode.System
        Appearance.Light -> ThemeMode.Light
        Appearance.Dark -> ThemeMode.Dark
    }
    val choice = koinInject<LanguageChoice>()
    val language by choice.language.collectAsState()
    val asks by choice.asks.collectAsState()
    AppTheme(
        mode = mode,
        language = language,
        pageColor = pageColor,
        textScale = chosen.textScale,
        textForm = chosen.textForm,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
    ) {
        if (asks) {
            FirstQuestion(chosen.appearance, choice::choose, modifier)
        } else {
            AppScaffold(modifier, chosen.appearance)
        }
    }
}

/**
 * The phone's own bars over the app follow the app's look, not the phone's: their icons are dark on a light app and
 * light on a dark one, also when الإعدادات chose the other side than the phone's. The shell calls it, since a page
 * that is always dark (the Moon page) takes the dark side whatever was chosen.
 */
@Composable
internal expect fun SystemBars(appearance: Appearance, dark: Boolean)
