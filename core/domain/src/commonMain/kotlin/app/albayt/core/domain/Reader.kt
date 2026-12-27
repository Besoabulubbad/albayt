package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.data.ReadingRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.QuranWord
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.first

/** Where the reader opens: a page, and the verse to show highlighted on arrival, if any. */
data class ReaderStart(val page: Int, val verse: AyahKey?)

/**
 * The Mushaf reader (docs/specs/screens.md §4, design v8 C2): the Mushaf reading has its own memory, separate from the
 * Hizb reading. It moves only when the reader reads, never on a jump: [start] opens at a jump without saving, and
 * [read] saves a page the reader turned to.
 */
class ReadMushaf(private val quran: QuranReader, private val reading: ReadingRepository) {

    private var surahs: List<Surah>? = null
    private var basmala: List<QuranWord>? = null

    /** Where to open: [verse]'s page, else [page], else where the Mushaf reading was left, else page 1. */
    suspend fun start(page: Int?, verse: AyahKey?): AppResult<ReaderStart> {
        if (verse != null) {
            return when (val position = quran.position(verse)) {
                is AppResult.Success -> AppResult.Success(ReaderStart(position.value.page, verse))
                is AppResult.Failure -> position
            }
        }
        val opening = page ?: reading.mushafPosition().first()?.page ?: 1
        return AppResult.Success(ReaderStart(opening.coerceIn(1, MushafPage.COUNT), null))
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun page(number: Int): AppResult<ReaderPage> {
        val page = quran.page(number).orReturn { return it }
        val all = surahs ?: quran.surahs().orReturn { return it }.also { surahs = it }
        val opening = basmala ?: quran.ayah(AyahKey(1, 1)).orReturn { return it }.words
            .filterNot { it.isAyahEnd }.also { basmala = it }
        val firstWord = page.lines.filterIsInstance<MushafLine.Words>().first().words.first()
        val position = quran.position(firstWord.ayah).orReturn { return it }
        val bands = page.lines.filterIsInstance<MushafLine.SurahTitle>()
            .associate { line -> line.surah to all.first { it.number == line.surah } }
        return AppResult.Success(
            ReaderPage(
                page = page,
                surah = all.first { it.number == firstWord.ayah.surah },
                juz = position.juz,
                hizb = position.hizb,
                quarter = position.quarter,
                bands = bands,
                basmala = opening,
            ),
        )
    }

    /** The reader turned to [page]: the Mushaf reading is now there, at its first ayah. */
    suspend fun read(page: ReaderPage) {
        val first = page.page.lines.filterIsInstance<MushafLine.Words>().first().words.first().ayah
        reading.saveMushafPosition(MushafPosition(page.page.number, first))
        reading.pageOpened(page.page.number)
    }
}
