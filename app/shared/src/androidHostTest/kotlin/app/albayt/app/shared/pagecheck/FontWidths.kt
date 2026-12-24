package app.albayt.app.shared.pagecheck

import app.albayt.core.quran.font.Cmap
import app.albayt.core.quran.font.Sfnt

/**
 * A page font's own word of how wide each code is, in ems, read from the font file's tables ('cmap', 'hmtx', 'hhea',
 * 'head') and from nothing the app or the text engine computed. It is the second opinion the page check holds the
 * text engine's measure against: a page drawn in another font, or measured wrongly, does not match it.
 */
internal class FontWidths(font: Sfnt) {
    private val glyphs = Cmap.glyphs(font.tables.getValue("cmap"))
    private val metrics = font.tables.getValue("hmtx")
    private val count = font.tables.getValue("hhea").u16(METRICS_COUNT_AT)
    private val em = font.tables.getValue("head").u16(EM_AT).toFloat()

    /** [word]'s width in ems, or null when the font has no glyph for one of its codes. */
    fun ems(word: String): Float? {
        var units = 0
        for (code in word) {
            val glyph = glyphs[code.code] ?: return null
            // Past the last listed glyph, every glyph has the last one's width.
            units += metrics.u16(minOf(glyph, count - 1) * METRIC_SIZE)
        }
        return units / em
    }

    private fun ByteArray.u16(at: Int): Int = ((this[at].toInt() and BYTE) shl BITS) or (this[at + 1].toInt() and BYTE)

    private companion object {
        // Offsets and sizes of the OpenType specification.
        const val METRICS_COUNT_AT = 34
        const val EM_AT = 18
        const val METRIC_SIZE = 4
        const val BYTE = 0xFF
        const val BITS = 8
    }
}
