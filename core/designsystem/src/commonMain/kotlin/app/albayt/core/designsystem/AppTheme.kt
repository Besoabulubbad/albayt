package app.albayt.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.digital_khatt_v2
import app.albayt.core.designsystem.resources.ibm_plex_sans_arabic_medium
import app.albayt.core.designsystem.resources.ibm_plex_sans_arabic_regular
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.AppTextStyles
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.appTextStyles
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import org.jetbrains.compose.resources.Font

/** The three appearance choices in Settings → المظهر; the default follows the phone (DESIGN, theme rules). */
enum class ThemeMode { Light, Dark, System }

/** The current palette. Provided by [AppTheme]; read through [AppTheme.colors]. */
val LocalAppPalette = staticCompositionLocalOf { LightPalette }

/** The current text roles. Provided by [AppTheme]; read through [AppTheme.text]. */
val LocalAppTextStyles = staticCompositionLocalOf<AppTextStyles> {
    error("No AppTextStyles: wrap the content in AppTheme")
}

/**
 * The app's theme (design v8, ADR 0022): the palette for [mode], the text roles on the bundled fonts (IBM Plex Sans
 * Arabic 400 and 500 for the UI; Digital Khatt for verses outside the Mushaf, ADR 0013), and the layout direction of
 * [language] (Arabic, right to left, today; ADR 0014). Material is not exposed: screens use the design-system
 * components.
 */
@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.System,
    language: AppLanguage = LocalAppLanguage.current,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val ui = FontFamily(
        Font(Res.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
        Font(Res.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    )
    val quran = FontFamily(Font(Res.font.digital_khatt_v2, FontWeight.Normal))
    val styles = remember(ui, quran) { appTextStyles(ui, quran) }
    CompositionLocalProvider(
        LocalAppPalette provides if (dark) DarkPalette else LightPalette,
        LocalAppTextStyles provides styles,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides language.direction,
        content = content,
    )
}

/** Read the current theme values: `AppTheme.colors.bg`, `AppTheme.text.body`. The Moon page adds `MoonColors`. */
object AppTheme {
    val colors: AppPalette
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current

    val text: AppTextStyles
        @Composable @ReadOnlyComposable
        get() = LocalAppTextStyles.current
}
