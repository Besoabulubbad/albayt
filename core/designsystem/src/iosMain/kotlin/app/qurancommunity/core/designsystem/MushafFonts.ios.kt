package app.qurancommunity.core.designsystem

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import app.qurancommunity.core.model.PageFont

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily =
    FontFamily(Font(identity = identity, data = checkNotNull(bytes) { "iOS draws a downloaded font from bytes" }))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily = FontFamily(
    Font(
        identity = "qpc-v1-p${font.page}",
        data = checkNotNull(font.bytes) { "iOS draws a page font from bytes" },
    ),
)
