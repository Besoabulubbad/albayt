package app.albayt.core.model

/**
 * A printed page ready for the reader (design v8 C2): its lines, the surah open at its top, where it sits («الجزء ،
 * الحزب ، الربع»), the surahs whose bands it shows, and the basmala's words for its basmala lines: 1:1 without its
 * end mark, whose glyphs are drawn in page 1's font, the printed basmala's calligraphy.
 */
data class ReaderPage(
    val page: MushafPage,
    val surah: Surah,
    val juz: Int,
    val hizb: Int,
    val quarter: Int,
    val bands: Map<Int, Surah>,
    val basmala: List<QuranWord>,
)
