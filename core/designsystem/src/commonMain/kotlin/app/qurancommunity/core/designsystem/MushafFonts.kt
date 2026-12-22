package app.qurancommunity.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.qurancommunity.core.designsystem.resources.Res
import app.qurancommunity.core.designsystem.resources.digital_khatt_v2
import app.qurancommunity.core.designsystem.tokens.DarkPalette
import app.qurancommunity.core.model.MushafStyle
import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.SurahNameFont
import org.jetbrains.compose.resources.Font

/**
 * The font family a Mushaf page is drawn with (ADR 0013, 0016): the page's own QPC font when it is on the device,
 * Digital Khatt otherwise. Pair it with `QuranWord.drawnWith(font)`, which picks the glyph code or the Unicode text.
 */
@Composable
fun rememberMushafFontFamily(font: PageFont): FontFamily {
    val fallback = FontFamily(Font(Res.font.digital_khatt_v2, FontWeight.Normal))
    return when (font) {
        PageFont.Fallback -> fallback
        is PageFont.Exact -> {
            // Tajweed's dark twin on dark pages (its default palette has black text).
            val dark = AppTheme.colors == DarkPalette && (font.darkFile != null || font.darkBytes != null)
            remember(font.page, font.style, font.file, font.bytes, dark) {
                val drawn = if (dark) PageFont.Exact(font.page, font.darkFile, font.darkBytes, font.style) else font
                exactPageFontFamily(drawn, dark)
            }
        }
    }
}

/**
 * The printed line's width in ems of the page's letters, for `PrintedPage`: just over the edition's widest line,
 * measured on all 604 pages (tooling/mushaf-check). Null for Digital Khatt, which has no printed width.
 */
fun PageFont.printedLineWidth(): Float? = when (this) {
    PageFont.Fallback -> null
    is PageFont.Exact -> when (style) {
        MushafStyle.Printed -> PRINTED_LINE_1421
        MushafStyle.Fine, MushafStyle.Tajweed -> PRINTED_LINE_1441
    }
}

/** QPC V2 (1421H): full lines are 14.8 to 16.15 ems, and half are within 1 % of 15.6. */
private const val PRINTED_LINE_1421 = 16.3f

/** QPC V4 (1441H): on its own layout, the widest line is 17.0 ems and half are within 2 % of 16.1. */
private const val PRINTED_LINE_1441 = 17.1f

/** The surah-name calligraphy font as a family, or null while it is not on the device (draw the name as text). */
@Composable
fun rememberSurahNameFontFamily(font: SurahNameFont?): FontFamily? =
    font?.let { remember(it.file, it.bytes) { fontFamilyOf("qf-surah-names", it.file, it.bytes) } }

/** A downloaded font: a TTF [file] on Android, [bytes] on iOS. */
internal expect fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily

/** The page's own font as a family; platform-specific because Android draws files and iOS draws bytes. */
internal expect fun exactPageFontFamily(font: PageFont.Exact, dark: Boolean = false): FontFamily
