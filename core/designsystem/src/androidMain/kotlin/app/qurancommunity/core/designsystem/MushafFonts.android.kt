package app.qurancommunity.core.designsystem

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import app.qurancommunity.core.model.PageFont
import java.io.File

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily =
    FontFamily(Font(File(checkNotNull(file) { "Android draws a downloaded font from its TTF file" })))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily =
    FontFamily(Font(File(checkNotNull(font.file) { "Android draws a page font from its TTF file" })))
