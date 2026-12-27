package app.albayt.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.digital_khatt_v2
import app.albayt.core.model.PageFont
import org.jetbrains.compose.resources.Font

/**
 * What a page of the Mushaf is drawn with, ready to draw: the [font] its words are taken from ([printed]) and that
 * font's [family], read whole. The two are never apart: a page's codes in any other font are other letters, and
 * wrong ones.
 */
class PageLetters internal constructor(val font: PageFont, val family: FontFamily)

/**
 * The letters of a page whose font is [font] (ADR 0013, 0016): the page's own when it is on the device, Digital Khatt
 * otherwise; and none while [font] is null, which is a page whose font has not been told yet. **A page with no letters
 * is not drawn:** its paper waits, and nothing is laid out in one font to be drawn again in another.
 *
 * The font is read here, before anything is measured with it. A font whose file is no longer there gives Digital
 * Khatt, which draws the words' own letters. Handed on as it was, Android would draw the page's codes in the phone's
 * own font: a page of letters that are no verse's.
 */
@Composable
fun rememberPageLetters(font: PageFont?): PageLetters? {
    val standIn = FontFamily(Font(Res.font.digital_khatt_v2, FontWeight.Normal))
    val own = (font as? PageFont.Exact)?.let { remember(it.page, it.file, it.bytes) { exactPageFontFamily(it) } }
    return when {
        font == null -> null
        own != null -> remember(own) { PageLetters(font, own) }
        else -> remember(standIn) { PageLetters(PageFont.Fallback, standIn) }
    }
}
