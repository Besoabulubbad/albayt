package app.qurancommunity.core.quran

import app.qurancommunity.core.common.AppError
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.common.DispatcherProvider
import app.qurancommunity.core.common.runCatchingApp
import app.qurancommunity.core.model.Ayah
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.AyahPosition
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.QuranWord
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.quran.db.QuranQueries
import kotlinx.coroutines.withContext

/** Reads the Mushaf and its ayahs from the bundled database. Every value is the shipped data, unchanged. */
interface QuranReader {
    /** Page 1–604, line by line, every word placed. */
    suspend fun page(number: Int): AppResult<MushafPage>

    /** One ayah with its page and words. */
    suspend fun ayah(key: AyahKey): AppResult<Ayah>

    /** The 114 surahs in order. */
    suspend fun surahs(): AppResult<List<Surah>>

    /** The ayah's page, juz, hizb and quarter, and whether the Mushaf marks a sajda there. */
    suspend fun position(key: AyahKey): AppResult<AyahPosition>

    /** The ayah's juz alone, without asking the database again. */
    suspend fun juz(key: AyahKey): AppResult<Int> = when (val position = position(key)) {
        is AppResult.Success -> AppResult.Success(position.value.juz)
        is AppResult.Failure -> position
    }
}

internal class SqlQuranReader(
    private val provider: QuranDatabaseProvider,
    private val dispatchers: DispatcherProvider,
) : QuranReader {

    /** The surahs, and where the 240 quarters start: asked for with every search result, and never changing. */
    private var knownSurahs: List<Surah>? = null
    private var knownQuarters: List<AyahKey>? = null

    override suspend fun page(number: Int): AppResult<MushafPage> {
        require(number in 1..MushafPage.COUNT) { "Page $number is not 1..${MushafPage.COUNT}" }
        return withContext(dispatchers.io) {
            runCatchingApp {
                val queries = provider.get().quranQueries
                val lines = queries.pageLines(number.toLong()).executeAsList()
                val first = lines.mapNotNull { it.first_word }.min()
                val last = lines.mapNotNull { it.last_word }.max()
                val words = queries.wordsBetween(first, last, ::toWord).executeAsList().groupBy { it.second }
                MushafPage(
                    number = number,
                    lines = lines.map { line ->
                        val n = line.line.toInt()
                        when (line.kind) {
                            KIND_SURAH -> MushafLine.SurahTitle(n, checkNotNull(line.surah).toInt())
                            KIND_BASMALA -> MushafLine.Basmala(n)
                            else -> MushafLine.Words(n, line.centered == 1L, words.getValue(n).map { it.first })
                        }
                    },
                )
            }
        }
    }

    override suspend fun ayah(key: AyahKey): AppResult<Ayah> = withContext(dispatchers.io) {
        val found = runCatchingApp {
            val queries = provider.get().quranQueries
            queries.ayah(key.surah.toLong(), key.ayah.toLong()).executeAsOneOrNull()?.let { row ->
                val words = queries.ayahWords(key.surah.toLong(), key.ayah.toLong(), ::toWord).executeAsList()
                Ayah(key, row.page.toInt(), words.map { it.first }, row.simple)
            }
        }
        when (found) {
            is AppResult.Success -> found.value?.let { AppResult.Success(it) }
                ?: AppResult.Failure(AppError.NotFound(key.toString()))
            is AppResult.Failure -> found
        }
    }

    override suspend fun surahs(): AppResult<List<Surah>> =
        knownSurahs?.let { AppResult.Success(it) } ?: readSurahs()

    private suspend fun readSurahs(): AppResult<List<Surah>> = withContext(dispatchers.io) {
        runCatchingApp {
            provider.get().quranQueries.surahs { number, name, ayahs, place, order, page ->
                Surah(
                    number = number.toInt(),
                    name = name,
                    ayahCount = ayahs.toInt(),
                    place = if (place == "meccan") RevelationPlace.Meccan else RevelationPlace.Medinan,
                    revelationOrder = order.toInt(),
                    firstPage = page.toInt(),
                )
            }.executeAsList().also { knownSurahs = it }
        }
    }

    override suspend fun position(key: AyahKey): AppResult<AyahPosition> = withContext(dispatchers.io) {
        val queries = provider.get().quranQueries
        val page = runCatchingApp { queries.ayah(key.surah.toLong(), key.ayah.toLong()).executeAsOneOrNull()?.page }
        when {
            page is AppResult.Failure -> page
            (page as AppResult.Success).value == null -> AppResult.Failure(AppError.NotFound(key.toString()))
            else -> runCatchingApp {
                val index = quarterOf(key, queries)
                AyahPosition(
                    key = key,
                    page = page.value!!.toInt(),
                    juz = index / QUARTERS_PER_JUZ + 1,
                    hizb = index / QUARTERS_PER_HIZB + 1,
                    quarter = index % QUARTERS_PER_HIZB + 1,
                    sajda = queries.isSajda(key.surah.toLong(), key.ayah.toLong()).executeAsOne() > 0,
                )
            }
        }
    }

    override suspend fun juz(key: AyahKey): AppResult<Int> = withContext(dispatchers.io) {
        runCatchingApp { quarterOf(key, provider.get().quranQueries) / QUARTERS_PER_JUZ + 1 }
    }

    /** Which of the 240 quarters [key] is in, from 0. */
    private fun quarterOf(key: AyahKey, queries: QuranQueries): Int {
        val starts = knownQuarters ?: queries.quarters().executeAsList()
            .map { AyahKey(it.surah.toInt(), it.ayah.toInt()) }.also { knownQuarters = it }
        return starts.indexOfLast { !key.isBefore(it) }
    }

    /** A word and the page line it sits on. */
    @Suppress("LongParameterList") // the columns of one row, as SQLDelight's mapper passes them
    private fun toWord(
        id: Long,
        surah: Long,
        ayah: Long,
        position: Long,
        line: Long,
        isEnd: Long,
        glyph: String,
        text: String,
    ): Pair<QuranWord, Int> = QuranWord(
        id = id.toInt(),
        ayah = AyahKey(surah.toInt(), ayah.toInt()),
        position = position.toInt(),
        glyph = glyph,
        text = text,
        isAyahEnd = isEnd == 1L,
    ) to line.toInt()

    private companion object {
        const val QUARTERS_PER_HIZB = 4
        const val QUARTERS_PER_JUZ = 8
        const val KIND_SURAH = "surah"
        const val KIND_BASMALA = "basmala"
    }
}
