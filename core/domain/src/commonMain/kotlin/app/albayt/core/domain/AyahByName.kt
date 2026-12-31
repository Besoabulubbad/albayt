package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.Reference
import app.albayt.core.quran.ReferenceWords
import kotlinx.coroutines.withContext

/**
 * The ayah a person names to go to: a live's place is moved to it (design v10 M3). It is asked with what they typed and
 * with the surah that is recited, where there is one, and answers null where that names no place in the Quran. Nothing
 * near it is offered in its stead.
 */
fun interface AyahByName {
    suspend operator fun invoke(text: String, inSurah: Int?): AppResult<AyahKey?>
}

/**
 * [AyahByName] as the search reads a place (docs/specs/search-rules.md, section 8), by the app's own [words] for a
 * page, a juz, a hizb and a surah: «البقرة ١٥٣» and «2:153» are that ayah; and a range, a surah, a page, a juz or a
 * hizb is the first ayah of it.
 *
 * **A number by itself is an ayah of the surah that is recited,** where the search has it for a page: whoever goes to
 * an ayah while البقرة is recited types «١٥٣» for its hundred and fifty-third. Where that surah has no such ayah, or
 * none is recited, it names nothing.
 */
class FirstAyahOfAPlace(
    private val words: PlaceWords,
    private val search: QuranSearch,
    private val quran: QuranReader,
    private val index: GetQuranIndex,
    private val dispatchers: DispatcherProvider,
) : AyahByName {

    override suspend fun invoke(text: String, inSurah: Int?): AppResult<AyahKey?> = withContext(dispatchers.default) {
        val number = text.trim()
        if (number.isNotEmpty() && number.all(Char::isDigit)) return@withContext ofSurah(inSurah, number)
        val typed = ReferenceWords(words.page, words.juz, words.hizb, words.surah)
        when (val place = search.reference(text, typed)) {
            is AppResult.Success -> firstOf(place.value)
            is AppResult.Failure -> place
        }
    }

    /** The ayah of the surah at [surah] with this [number], in whichever digits it was typed. */
    private suspend fun ofSurah(surah: Int?, number: String): AppResult<AyahKey?> {
        val ayah = number.fold(0) { sum, digit -> (sum * TEN + digit.digitToInt()).coerceAtMost(PAST_THEM_ALL) }
        val count = quran.surahs().orReturn { return it }.firstOrNull { it.number == surah }?.ayahCount ?: 0
        return AppResult.Success(if (surah != null && ayah in 1..count) AyahKey(surah, ayah) else null)
    }

    private suspend fun firstOf(place: Reference?): AppResult<AyahKey?> = when (place) {
        null -> AppResult.Success(null)
        is Reference.Ayah -> AppResult.Success(place.key)
        is Reference.Ayahs -> AppResult.Success(place.from)
        is Reference.Surah -> AppResult.Success(AyahKey(place.number, 1))
        is Reference.Page -> onPage(place.number)
        is Reference.Juz -> startOf(place.number) { it.juz }
        is Reference.Hizb -> startOf(place.number) { it.hizbs }
    }

    /** Every page of the Mushaf begins with an ayah's first word (proven over the whole Quran). */
    private suspend fun onPage(number: Int): AppResult<AyahKey?> {
        val page = quran.page(number).orReturn { return it }
        return AppResult.Success(page.lines.firstNotNullOf { (it as? MushafLine.Words)?.words?.firstOrNull()?.ayah })
    }

    private suspend fun startOf(number: Int, parts: (QuranIndex) -> List<IndexPart>): AppResult<AyahKey?> {
        val start = parts(index().orReturn { return it }).firstOrNull { it.number == number }
        return AppResult.Success(start?.let { AyahKey(it.surah, it.ayah) })
    }

    private companion object {
        /** More than the longest surah has, and as far as a number that somebody goes on typing is counted. */
        const val PAST_THEM_ALL = 1_000
        const val TEN = 10
    }
}
