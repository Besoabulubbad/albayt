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
import app.albayt.core.designsystem.component.FrameColors
import app.albayt.core.designsystem.component.LocalColumnSides
import app.albayt.core.designsystem.component.LocalReducedMotion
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
import app.albayt.core.localization.speak
import app.albayt.core.model.TextForm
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
val LocalPageColors = staticCompositionLocalOf { LightMushafPage }

/**
 * The Mushaf's light page. Its paper is the cream inside the frame of الفاتحة's page, so every light page is of one
 * paper with the first two (the owner, 30 December 2026: "in quran light mode, I need to change the background color
 * similar to الفاتحة yellowish"); the token's paper was a paler one. Everything else on the page is the token's.
 */
internal val LightMushafPage: MushafPaper = MushafPapers.light.let { token ->
    MushafPaper(
        paper = FrameColors.Light.paper,
        ink = token.ink,
        muted = token.muted,
        line = token.line,
        neutral = token.neutral,
        recited = token.recited,
        shown = token.shown,
        shownRing = token.shownRing,
    )
}

/**
 * The form Quran text has outside the Mushaf's page, as the person chose in الإعدادات (ADR 0050). Provided by
 * [AppTheme]; read through [AppTheme.textForm]. What draws a surah's name outside the page reads it here, so no
 * screen passes it on.
 */
val LocalTextForm = staticCompositionLocalOf { TextForm.Printed }

/** Whether the Mushaf page is on its dark side. Provided by [AppTheme]; read through [AppTheme.darkPage]. */
val LocalPageDark = staticCompositionLocalOf { false }

/** The family that draws a verse while its page's own font is not on the device (ADR 0036). */
internal val LocalQuranFamily = staticCompositionLocalOf<FontFamily> {
    error("No Quran font: wrap the content in AppTheme")
}

/**
 * The app's theme (design v10, ADR 0036): the palette for [mode], the text roles on IBM Plex Sans Arabic 400 and
 * 500, the Mushaf page's paper for [pageColor], and the layout direction of [language] (Arabic, right to left,
 * today; ADR 0014). Material is not exposed: screens use the design-system components.
 *
 * [textForm] is the form of Quran text outside the Mushaf's page, as chosen in الإعدادات (ADR 0050).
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
    textForm: TextForm = TextForm.Printed,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Before the first word under it: the words' library is told the language apart from the layout, and the two are
    // one choice ([LanguageChoice]).
    remember(language) { speak(language) }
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
        LocalPageColors provides if (darkPage) MushafPapers.dark else LightMushafPage,
        LocalPageDark provides darkPage,
        LocalQuranFamily provides quran,
        LocalTextForm provides textForm,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides language.direction,
        LocalDensity provides scaled,
        LocalReducedMotion provides reducedMotion,
        content = content,
    )
}

/**
 * What the app's own components draw on the Mushaf page's paper, when «لون الصفحة» set the page apart from the app.
 * Inside [content] they take the look of the page's side:
 * - what has no ground of its own, so that it is read on that paper: the words and the button of a page that could
 *   not be opened, the focus ring of a control of the reader's top bar;
 * - what is filled with the ink of the ground under it, so that it stands out from that paper: the ayah bar and the
 *   line of confirmation, which are `text` with `bg` words;
 * - the reader's player bar, which stands in the page's own column, between the page and its page bar: a dark page
 *   does not carry a white bar.
 *
 * A sheet comes over its scrim, not on the paper, and keeps the app's look. So does the dock, which shows under
 * other pages than the reader's and is the app's.
 *
 * Only the side changes: the form of Quran text and the wish for less motion are the person's, and stay.
 */
@Composable
fun OnPaper(content: @Composable () -> Unit) {
    val dark = AppTheme.darkPage
    if (dark == AppTheme.dark) {
        content()
    } else {
        AppTheme(
            mode = if (dark) ThemeMode.Dark else ThemeMode.Light,
            textForm = AppTheme.textForm,
            reducedMotion = LocalReducedMotion.current,
            content = content,
        )
    }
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

    val textForm: TextForm
        @Composable @ReadOnlyComposable
        get() = LocalTextForm.current

    /** Whether the Mushaf page is on its dark side, which «لون الصفحة» may set apart from the app's ([dark]). */
    val darkPage: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalPageDark.current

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

    /**
     * [share] of the page's letter on this phone, in dp: the screen's width over the printed line's width in ems
     * (ADR 0033). Inside the column a page keeps to on a wide screen, the width is the column's, not the window's:
     * a verse in a list is then the size it has on a phone, as the rest of the column is.
     */
    @Composable
    @ReadOnlyComposable
    private fun letter(share: Float): Float {
        val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
        val width = window - LocalColumnSides.current * 2
        return width.value / PRINTED_LINE * share
    }
}
