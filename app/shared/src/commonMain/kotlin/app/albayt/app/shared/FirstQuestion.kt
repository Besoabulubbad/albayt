package app.albayt.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.domain.Appearance
import app.albayt.core.localization.AppLanguage
import app.albayt.feature.home.LanguageQuestion

/**
 * The language, asked before anything else of the app is there. The shell begins only once it is answered, so an ask
 * from outside (a widget, a notification) and the lines of the main page wait behind it.
 */
@Composable
internal fun FirstQuestion(appearance: Appearance, onChoose: (AppLanguage) -> Unit, modifier: Modifier) {
    SystemBars(appearance, AppTheme.dark)
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg).safeDrawingPadding()) {
        PageColumn { LanguageQuestion(onChoose) }
    }
}

/** A page with one message, in the place of the whole app. */
@Composable
internal fun InTheAppsPlace(appearance: Appearance, modifier: Modifier, content: @Composable () -> Unit) {
    SystemBars(appearance, AppTheme.dark)
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg).safeDrawingPadding()) {
        PageColumn { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() } }
    }
}
