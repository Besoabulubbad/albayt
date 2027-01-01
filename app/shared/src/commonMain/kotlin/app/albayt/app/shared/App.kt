package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.KeptFile
import app.albayt.core.database.KeptNews
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.PageColor
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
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
 * - What the person keeps may not open: their file is a newer version's ([NewerFilePage]), or the phone has no room
 *   for one ([StoppedStart]). Each has its page in the app's place, and nothing closes (docs/specs/errors.md, A1, A3).
 * - «لون الصفحة» sets the page's paper and ink alone. The theme carries them, so the reader's page and the ground the
 *   shell draws behind the phone's bars in the reader are one colour, from one place.
 */
@Composable
fun App(modifier: Modifier = Modifier, onReady: () -> Unit = {}) = InTheAppsLook(modifier, onReady) { appearance ->
    val choice = koinInject<LanguageChoice>()
    val asks by choice.asks.collectAsState()
    if (asks) FirstQuestion(appearance, choice::choose, modifier) else AppScaffold(modifier, appearance)
}

/**
 * [content] in the look the person chose, which it is given, once that is read; in its place, what the app says where
 * their things cannot be opened. For the app, and for a window of its own beside it (a widget's settings).
 */
@Composable
internal fun InTheAppsLook(modifier: Modifier, onReady: () -> Unit, content: @Composable (Appearance) -> Unit) {
    val settings = koinInject<AppSettings>()
    val reader = koinInject<ReaderSettings>()
    val opening = rememberOpening(settings, reader)
    val read = when (val now = opening.start) {
        null -> return
        is Start.Stopped -> {
            LaunchedEffect(Unit) { onReady() }
            val language by koinInject<LanguageChoice>().language.collectAsState()
            AppTheme(mode = ThemeMode.System, language = language) {
                StoppedStart(now.cause, opening::again, modifier)
            }
            return
        }
        is Start.Read -> now
    }
    val chosen = read.look
    val pageColor = when (read.page) {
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
    val language by koinInject<LanguageChoice>().language.collectAsState()
    AppTheme(
        mode = mode,
        language = language,
        pageColor = pageColor,
        textScale = chosen.textScale,
        textForm = chosen.textForm,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
    ) {
        val kept by koinInject<KeptFile>().news.collectAsState()
        if (kept == KeptNews.Newer) NewerFilePage(chosen.appearance, modifier) else content(chosen.appearance)
    }
}

/**
 * The phone's own bars over the app follow the app's look, not the phone's: their icons are dark on a light app and
 * light on a dark one, also when الإعدادات chose the other side than the phone's. The shell calls it, since a page
 * that is always dark (the Moon page) takes the dark side whatever was chosen.
 */
@Composable
internal expect fun SystemBars(appearance: Appearance, dark: Boolean)
