package app.albayt.core.designsystem

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.model.PageFont
import java.io.File

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily =
    FontFamily(Font(File(checkNotNull(file) { "Android draws a downloaded font from its TTF file" })))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily =
    FontFamily(Font(File(checkNotNull(font.file) { "Android draws a page font from its TTF file" })))

internal actual fun loadedPageFontFamily(font: PageFont.Exact): FontFamily? {
    val file = File(checkNotNull(font.file) { "Android draws a page font from its TTF file" })
    if (!file.isFile) return null
    // Built here, so the file is read once, now: a family made from the file alone reads it when first drawn.
    val typeface: Typeface? = runCatching { Typeface.Builder(file).build() }.getOrNull()
    return typeface?.let { FontFamily(it) }
}
