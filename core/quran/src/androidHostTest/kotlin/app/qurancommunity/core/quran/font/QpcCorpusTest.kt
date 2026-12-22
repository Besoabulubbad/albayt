package app.qurancommunity.core.quran.font

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.common.DefaultDispatcherProvider
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.quran.PlatformTest
import app.qurancommunity.core.quran.QuranDatabaseProvider
import app.qurancommunity.core.quran.SqlQuranReader
import app.qurancommunity.core.quran.newTestStorage
import app.qurancommunity.core.testing.runAppTest
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The real page fonts of the 1405H print (QPC V1), when a folder of them is given with QPC_WOFF_DIR (they are never in
 * the repository, ADR 0013): every page decodes with every checksum right, maps every glyph code its words use, and
 * prints full lines of one width. Skipped otherwise.
 */
class QpcCorpusTest : PlatformTest() {

    @Test
    fun every_real_page_font_passes_the_store_checks() = runAppTest {
        val dir = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return@runAppTest
        val queries = QuranDatabaseProvider(newTestStorage()).get().quranQueries
        val failures = (1..MushafPage.COUNT).mapNotNull { page ->
            val glyphs = queries.pageGlyphs(page.toLong()).executeAsList()
                .flatMapTo(HashSet()) { glyph -> glyph.map { it.code } }
            runCatching { PageFontStore.verify(File(dir, "p$page.woff").readBytes(), glyphs) }
                .exceptionOrNull()?.let { "page $page: ${it.message}" }
        }
        assertEquals(emptyList(), failures)
        println("QPC corpus: ${MushafPage.COUNT} pages verified")
    }

    /**
     * A page font carries the printed width of each word, so on the print's own lines every full line of a page is as
     * wide as the others. A font on another print's lines, or a word on the wrong line, is not (ADR 0033).
     */
    @Test
    fun every_full_line_is_as_wide_as_its_page_s_others() = runAppTest {
        val dir = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return@runAppTest
        val reader = SqlQuranReader(QuranDatabaseProvider(newTestStorage()), DefaultDispatcherProvider())
        val uneven = (1..MushafPage.COUNT).flatMap { number ->
            val page = assertIs<AppResult.Success<MushafPage>>(reader.page(number)).value
            val font = Woff.decode(File(dir, "p$number.woff").readBytes())
            val widths = GlyphWidths(font)
            val lines = page.lines.filterIsInstance<MushafLine.Words>().filter { !it.centered }.map { line ->
                line.number to line.words.sumOf { word -> word.glyph.sumOf { widths.of(it.code) } }
            }
            val median = lines.map { it.second }.sorted().let { it.getOrElse(it.size / 2) { 0.0 } }
            lines.filter { abs(it.second / median - 1) > TOLERANCE }.map { "page $number: $it" }
        }
        assertEquals(emptyList(), uneven)
    }

    /** Each code's printed width in ems, from the font's own metrics. */
    private class GlyphWidths(font: Sfnt) {
        private val glyphs = Cmap.glyphs(font.tables.getValue("cmap"))
        private val metrics = font.tables.getValue("hmtx")
        private val count = font.tables.getValue("hhea").u16(METRICS_COUNT_AT)
        private val em = font.tables.getValue("head").u16(EM_AT).toDouble()

        fun of(code: Int): Double = metrics.u16(minOf(glyphs.getValue(code), count - 1) * METRIC_SIZE) / em

        private companion object {
            const val METRICS_COUNT_AT = 34
            const val EM_AT = 18
            const val METRIC_SIZE = 4
        }
    }

    private companion object {
        /** The widest printed difference is 5.5 % (page 454, whose line 11 carries a sajda mark). */
        const val TOLERANCE = 0.06
    }
}
