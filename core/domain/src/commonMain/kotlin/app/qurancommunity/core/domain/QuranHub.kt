package app.qurancommunity.core.domain

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.data.SearchHistoryRepository
import app.qurancommunity.core.model.Ayah
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.model.WordRange
import app.qurancommunity.core.quran.AyahMatch
import app.qurancommunity.core.quran.ContentReader
import app.qurancommunity.core.quran.ManualQuery
import app.qurancommunity.core.quran.MushafAlignment
import app.qurancommunity.core.quran.QuranReader
import app.qurancommunity.core.quran.QuranSearch
import app.qurancommunity.core.quran.QuranText
import app.qurancommunity.core.quran.Reference
import app.qurancommunity.core.quran.ReferenceWords
import app.qurancommunity.core.quran.SearchQuery
import app.qurancommunity.core.quran.SearchStep
import app.qurancommunity.core.quran.SearchTerm
import app.qurancommunity.core.quran.WordForms
import app.qurancommunity.core.quran.WordsMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where a juz or a hizb starts: its number, first page, and the surah and ayah it opens with. */
data class IndexPart(val number: Int, val firstPage: Int, val surahName: String, val ayah: Int)

/** The القرآن index (design v8 C1): السور، الأجزاء، الأحزاب. */
data class QuranIndex(val surahs: List<Surah>, val juz: List<IndexPart>, val hizbs: List<IndexPart>)

/** Builds the index from the bundled text and the hizb data; a juz is two hizbs. */
class GetQuranIndex(private val quran: QuranReader, private val content: ContentReader) {

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend operator fun invoke(): AppResult<QuranIndex> {
        val surahs = quran.surahs().orReturn { return it }
        val names = surahs.associate { it.number to it.name }
        val hizbs = content.hizbs().orReturn { return it }.map { hizb ->
            val page = quran.position(hizb.start).orReturn { return it }.page
            IndexPart(hizb.number, page, names.getValue(hizb.start.surah), hizb.start.ayah)
        }
        val juz = hizbs.filter { it.number % 2 == 1 }.map { it.copy(number = (it.number + 1) / 2) }
        return AppResult.Success(QuranIndex(surahs, juz, hizbs))
    }
}

/**
 * A result ready to draw: the ayah (with its page), its surah's name, its [juz], and the Mushaf words to highlight
 * (0-based).
 */
data class FoundAyah(val ayah: Ayah, val surahName: String, val highlighted: Set<Int>, val juz: Int)

/** The ladder's steps (docs/specs/search-rules.md §5), in order from the narrowest. */
enum class SearchLevel { AsWritten, AllWords, AllForms, Root, NearSpelling }

/** An ayah a search found, with the content-word ranges to highlight. */
data class AyahHit(val key: AyahKey, val ranges: List<WordRange>)

/** A place typed instead of words (search-rules §8). */
sealed interface TypedPlace {
    data class Verse(val key: AyahKey) : TypedPlace
    data class Verses(val from: AyahKey, val to: AyahKey) : TypedPlace
    data class Page(val number: Int) : TypedPlace
    data class Juz(val number: Int) : TypedPlace
    data class Hizb(val number: Int) : TypedPlace
    data class Chapter(val number: Int) : TypedPlace
}

/** The words that name a page, juz, hizb or surah, from the app's strings (the parser carries no copy). */
data class PlaceWords(val page: Set<String>, val juz: Set<String>, val hizb: Set<String>, val surah: Set<String>)

/**
 * What a smart search found (search-rules §5): the [level] it stopped at (null: nothing), its [hits] in Mushaf order,
 * the ayah count at every level for the chips, the [places] of a one-word query, the words past the 10-word limit,
 * the nearest spellings of words the Quran does not have, and the [place] the text names, if any, with the name of
 * its surah ([placeSurah]) for «افتح البقرة ٢٥٥».
 */
data class SearchAnswer(
    val level: SearchLevel?,
    val hits: List<AyahHit>,
    val counts: Map<SearchLevel, Int>,
    val places: Int?,
    val quoted: Boolean,
    val dropped: List<String>,
    val corrections: Map<String, List<String>>,
    val place: TypedPlace?,
    val placeSurah: String? = null,
)

/**
 * The Quran search for القرآن (design v8 C4–C6, docs/specs/search-rules.md): smart search with live typing, the step
 * chips (a step is the manual mode with the matching «صيغ الكلمة»), places typed instead of words, and recent
 * searches (on the device only). Results come back as keys and ranges; [show] turns a slice into words with their
 * highlights mapped onto the Mushaf's words (search-rules §7), so a long list loads as it scrolls.
 */
class SearchQuranText(
    private val search: QuranSearch,
    private val quran: QuranReader,
    private val history: SearchHistoryRepository,
) {
    private var basmala: List<String>? = null

    /** Gets the search ready before the reader types; safe to call again. */
    suspend fun prepare() = search.prepare()

    @Suppress("ReturnCount") // one early failure exit per call, via orReturn
    suspend fun smart(text: String, typing: Boolean, words: PlaceWords): AppResult<SearchAnswer> {
        val reference = search.reference(text, ReferenceWords(words.page, words.juz, words.hizb, words.surah))
            .orReturn { return it }
        val result = search.smart(text, typing = typing).orReturn { return it }
        val place = reference?.toPlace()
        val surah = when (place) {
            is TypedPlace.Verse -> place.key.surah
            is TypedPlace.Verses -> place.from.surah
            is TypedPlace.Chapter -> place.number
            else -> null
        }
        val placeSurah = surah?.let { number ->
            quran.surahs().orReturn { return it }.firstOrNull { it.number == number }?.name
        }
        return AppResult.Success(
            SearchAnswer(
                level = result.step?.toLevel(),
                hits = result.ayahs.map { it.toHit() },
                counts = result.counts.mapKeys { it.key.toLevel() },
                places = result.places,
                quoted = result.quoted,
                dropped = result.droppedWords,
                corrections = result.corrections,
                place = place,
                placeSurah = placeSurah,
            ),
        )
    }

    /** The ayahs at one level of the ladder, for a chip (search-rules §5, §6). */
    suspend fun atLevel(text: String, level: SearchLevel): AppResult<List<AyahHit>> {
        val query = when (level) {
            SearchLevel.AsWritten -> ManualQuery(text, WordsMatch.Phrase, WordForms.AsTyped)
            SearchLevel.AllWords -> ManualQuery(text, WordsMatch.All, WordForms.AsTyped)
            SearchLevel.AllForms -> ManualQuery(text, WordsMatch.All, WordForms.AllForms)
            SearchLevel.Root, SearchLevel.NearSpelling -> ManualQuery(text, WordsMatch.All, WordForms.Root)
        }
        return when (val result = search.manual(query)) {
            is AppResult.Success -> AppResult.Success(result.value.ayahs.map { it.toHit() })
            is AppResult.Failure -> result
        }
    }

    /** [hits] as words to draw, with each content-word range highlighted on the Mushaf words that show it. */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun show(hits: List<AyahHit>): AppResult<List<FoundAyah>> {
        val names = quran.surahs().orReturn { return it }.associate { it.number to it.name }
        val opening = basmala ?: quran.ayah(AyahKey(1, 1)).orReturn { return it }.tanzilText.split(' ')
            .also { basmala = it }
        return AppResult.Success(
            hits.map { hit ->
                val ayah = quran.ayah(hit.key).orReturn { return it }
                val contentWords = QuranText.words(hit.key, ayah.tanzilText, opening)
                val highlighted = hit.ranges.flatMap { range ->
                    MushafAlignment.mushafPositions(range, contentWords).map { it - 1 }
                }.toSet()
                val juz = quran.position(hit.key).orReturn { return it }.juz
                FoundAyah(ayah, names.getValue(hit.key.surah), highlighted, juz)
            },
        )
    }

    /** Recent searches, newest first, on the device only. */
    fun recent(): Flow<List<String>> = history.recent().map { queries ->
        queries.mapNotNull { query -> query.terms.joinToString(" ") { it.text }.takeIf { it.isNotBlank() } }.distinct()
    }

    suspend fun remember(text: String) = history.record(SearchQuery(listOf(SearchTerm(text))))

    suspend fun forget() = history.clear()

    private fun SearchStep.toLevel(): SearchLevel = SearchLevel.valueOf(name)

    private fun AyahMatch.toHit() = AyahHit(key, matches)

    private fun Reference.toPlace(): TypedPlace = when (this) {
        is Reference.Ayah -> TypedPlace.Verse(key)
        is Reference.Ayahs -> TypedPlace.Verses(from, to)
        is Reference.Page -> TypedPlace.Page(number)
        is Reference.Juz -> TypedPlace.Juz(number)
        is Reference.Hizb -> TypedPlace.Hizb(number)
        is Reference.Surah -> TypedPlace.Chapter(number)
    }
}
