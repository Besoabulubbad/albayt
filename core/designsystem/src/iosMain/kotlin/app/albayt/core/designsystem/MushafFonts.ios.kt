package app.albayt.core.designsystem

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily? =
    FontFamily(Font(identity = identity, data = checkNotNull(bytes) { "iOS draws a downloaded font from bytes" }))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily? = FontFamily(
    Font(
        identity = "qpc-v1-p${font.page}",
        data = checkNotNull(font.bytes) { "iOS draws a page font from bytes" },
    ),
)

/** The font's bytes are in memory already. */
internal actual fun loadedPageFontFamily(font: PageFont.Exact): FontFamily? = exactPageFontFamily(font)

internal actual val verseLayoutAhead: CoroutineDispatcher = Dispatchers.Main
