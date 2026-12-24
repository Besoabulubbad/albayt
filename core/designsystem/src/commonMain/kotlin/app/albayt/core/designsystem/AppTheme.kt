package app.albayt.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.digital_khatt_v2
import app.albayt.core.designsystem.resources.ibm_plex_sans_arabic_medium
import app.albayt.core.designsystem.resources.ibm_plex_sans_arabic_regular
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.AppTextStyles
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.MushafPaper
import app.albayt.core.designsystem.tokens.MushafPapers
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.designsystem.tokens.appTextStyles
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import org.jetbrains.compose.resources.Font

/** The three appearance choices in الإعدادات; the default follows the phone. */
enum class ThemeMode { Light, Dark, System }

/** «لون الصفحة» in the reading settings: the Mushaf page follows the app until the person changes it. */
enum class PageColor { AsApp, Light, Dark }

/** The current palette. Provided by [AppTheme]; read through [AppTheme.colors]. */
val LocalAppPalette = staticCompositionLocalOf { LightPalette }

/** The current text roles. Provided by [AppTheme]; read through [AppTheme.text]. */
val LocalAppTextStyles = staticCompositionLocalOf<AppTextStyles> {
    error("No AppTextStyles: wrap the content in AppTheme")
}

/** Whether the dark palette is on. Provided by [AppTheme]; read through [AppTheme.dark]. */
val LocalAppDark = staticCompositionLocalOf { false }

/**
 * The Mushaf page's colours (the tokens `mushafPage`): its paper and ink, the quiet words and the hairline on paper,
 * and the bands behind a selected ayah (`neutral`), the ayah being recited and the ayah shown to the listeners. The
 * page takes all of them from its own light or dark side, whatever the app's theme. Only these change with «لون
 * الصفحة»; letters, lines and layout stay as printed (design answers §8). Provided by [AppTheme]; read through
 * [AppTheme.page].
 */
val LocalPageColors = staticCompositionLocalOf { MushafPapers.light }

/** The family that draws a verse while its page's own font is not on the device (ADR 0036). */
internal val LocalQuranFamily = staticCompositionLocalOf<FontFamily> {
    error("No Quran font: wrap the content in AppTheme")
}

/**
 * The app's theme (design v10, ADR 0036): the palette for [mode], the text roles on IBM Plex Sans Arabic 400 and
 * 500, the Mushaf page's paper for [pageColor], and the layout direction of [language] (Arabic, right to left,
 * today; ADR 0014). Material is not exposed: screens use the design-system components.
 *
 * [textScale] is the slider of الإعدادات. It multiplies the phone's own text size, and the two together never pass
 * 200% (design answers §22). It scales the app's words only, never the Mushaf page.
 */
@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.System,
    language: AppLanguage = LocalAppLanguage.current,
    pageColor: PageColor = PageColor.AsApp,
    textScale: Float = TextScales.min,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val darkPage = when (pageColor) {
        PageColor.AsApp -> dark
        PageColor.Light -> false
        PageColor.Dark -> true
    }
    val ui = FontFamily(
        Font(Res.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
        Font(Res.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    )
    val quran = FontFamily(Font(Res.font.digital_khatt_v2, FontWeight.Normal))
    val styles = remember(ui) { appTextStyles(ui) }
    val density = LocalDensity.current
    val scaled = remember(density, textScale) {
        val scale = (density.fontScale * textScale.coerceIn(TextScales.min, TextScales.max))
            .coerceAtMost(maxOf(TextScales.max, density.fontScale))
        Density(density.density, scale)
    }
    CompositionLocalProvider(
        LocalAppPalette provides if (dark) DarkPalette else LightPalette,
        LocalAppDark provides dark,
        LocalAppTextStyles provides styles,
        LocalPageColors provides if (darkPage) MushafPapers.dark else MushafPapers.light,
        LocalQuranFamily provides quran,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides language.direction,
        LocalDensity provides scaled,
        content = content,
    )
}

/** Read the current theme values: `AppTheme.colors.bg`, `AppTheme.text.body`, `AppTheme.page.paper`. */
object AppTheme {
    val colors: AppPalette
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current

    val text: AppTextStyles
        @Composable @ReadOnlyComposable
        get() = LocalAppTextStyles.current

    val dark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalAppDark.current

    val page: MushafPaper
        @Composable @ReadOnlyComposable
        get() = LocalPageColors.current

    /**
     * The style of a verse drawn outside the Mushaf page: [share] of the page's letter on this phone (the token
     * `verseSize`), so a verse in a result or a card keeps its proportion to the page. The page's letter is the
     * screen's width over the printed line's width in ems. It grows with the person's
     * text size up to 150% and no further. Until stage 2 draws these verses with the pages' own fonts, the family is
     * the one that stands in for them (ADR 0036).
     */
    @Composable
    @ReadOnlyComposable
    fun verse(share: Float): TextStyle {
        val density = LocalDensity.current
        val letter = letter(share)
        // The size is given in sp so that it follows the text size, then held at the most a verse may grow.
        val grow = density.fontScale.coerceAtMost(VerseSizes.maxTextScale) / density.fontScale
        val size = (letter * grow).sp
        return TextStyle(
            fontFamily = LocalQuranFamily.current,
            fontSize = size,
            lineHeight = size * VerseSizes.lineHeight,
            textDirection = TextDirection.Rtl,
        )
    }

    /**
     * [verse]'s style as the Mushaf page takes it before fitting its own letters: the size it has at 100 %, whatever
     * the person's text size, since the Mushaf page never follows it (design answers, "Sizes"). It is given in the sp
     * that are that many pixels at this text size, which Android does not scale in proportion.
     */
    @Composable
    @ReadOnlyComposable
    internal fun verseOnPage(share: Float): TextStyle {
        val letter = letter(share).dp
        return with(LocalDensity.current) {
            verse(share).copy(fontSize = letter.toSp(), lineHeight = (letter * VerseSizes.lineHeight).toSp())
        }
    }

    /** [share] of the page's letter on this phone, in dp: the screen's width over the printed line's width in ems. */
    @Composable
    @ReadOnlyComposable
    private fun letter(share: Float): Float {
        val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
        return width.value / PRINTED_LINE * share
    }
}
