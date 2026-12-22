package app.qurancommunity.core.domain

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.common.DispatcherProvider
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
import app.qurancommunity.core.quran.SearchScope
import app.qurancommunity.core.quran.SearchStep
import app.qurancommunity.core.quran.SearchTerm
import app.qurancommunity.core.quran.WordForms
import app.qurancommunity.core.quran.WordsMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Where a juz or a hizb starts: its number, first page, and the surah and ayah it opens with. */
data class IndexPart(val number: Int, val firstPage: Int, val surahName: String, val ayah: Int)

/** The القرآن index (design v8 C1): السور، الأجزاء، الأحزاب. */
data class QuranIndex(val surahs: List<Surah>, val juz: List<IndexPart>, val hizbs: List<IndexPart>)

/** Builds the index from the bundled text and the hizb data, once; a juz is two hizbs. */
class GetQuranIndex(private val quran: QuranReader, private val content: ContentReader) {

    private var known: QuranIndex? = null

    suspend operator fun invoke(): AppResult<QuranIndex> =
        known?.let { AppResult.Success(it) } ?: build().also { known = (it as? AppResult.Success)?.value }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun build(): AppResult<QuranIndex> {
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
 * Gets القرآن ready while the reader looks at the first screen: its index, then the search's word index. Opening the
 * tab and typing the first letter then wait for nothing.
 */
class PrepareQuran(private val index: GetQuranIndex, private val search: SearchQuranText) {
    suspend operator fun invoke() {
        index()
        search.prepare()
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

/** «الكلمات» in the advanced search (design v9 Q7): the phrase as typed, every word, or any of them. */
enum class WordsRule { Phrase, All, Any }

/** «صيغ الكلمة»: as typed, every form of the word, or every word of its root. */
enum class FormsRule { AsTyped, AllForms, Root }

/** «أين»: the whole Quran, or one surah, juz or hizb. */
sealed interface SearchPlace {
    data object WholeQuran : SearchPlace
    data class Chapter(val number: Int) : SearchPlace
    data class Juz(val number: Int) : SearchPlace
    data class Hizb(val number: Int) : SearchPlace
}

/**
 * The advanced search's choices (search-rules §6). [exclude] holds words no result may have; [exactMarks] asks for the
 * words letter for letter and mark for mark.
 */
data class AdvancedSearch(
    val words: WordsRule = WordsRule.All,
    val forms: FormsRule = FormsRule.AllForms,
    val place: SearchPlace = SearchPlace.WholeQuran,
    val exclude: String = "",
    val exactMarks: Boolean = false,
)

/** The words that name a page, juz, hizb or surah, from the app's strings (the parser carries no copy). */
data class PlaceWords(val page: Set<String>, val juz: Set<String>, val hizb: Set<String>, val surah: Set<String>)

/**
 * What a smart search found (search-rules §5): the [level] it stopped at (null: nothing), its [hits] in Mushaf order,
 * the ayah count at the levels it looked at, the [places] of a one-word query, the words past the 10-word limit, the
 * nearest spellings of words the Quran does not have, and the [place] the text names, if any, with the name of its
 * surah ([placeSurah]) for «افتح البقرة ٢٥٥».
 */
data class SearchAnswer(
    val level: SearchLevel? = null,
    val hits: List<AyahHit> = emptyList(),
    val counts: Map<SearchLevel, Int> = emptyMap(),
    val places: Int? = null,
    val quoted: Boolean = false,
    val dropped: List<String> = emptyList(),
    val corrections: Map<String, List<String>> = emptyMap(),
    val place: TypedPlace? = null,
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
    private val dispatchers: DispatcherProvider,
) {
    private var basmala: List<String>? = null

    /** Gets the search ready before the reader types; safe to call again. */
    suspend fun prepare() = search.prepare()

    /** The smart search for [text], and the place it names, if any. */
    suspend fun smart(text: String, typing: Boolean, words: PlaceWords): AppResult<SearchAnswer> =
        withContext(dispatchers.default) {
            when (val place = answerOf(text, words)) {
                is AppResult.Success -> searched(place.value, text, typing)
                is AppResult.Failure -> place
            }
        }

    /** The place [text] names and nothing else («22:21», «صفحة ٥٠»), or null when it is words, or a surah's name. */
    suspend fun jump(text: String, words: PlaceWords): SearchAnswer? = withContext(dispatchers.default) {
        (answerOf(text, words) as? AppResult.Success)?.value
            ?.takeIf { it.place != null && it.place !is TypedPlace.Chapter }
    }

    private suspend fun searched(place: SearchAnswer, text: String, typing: Boolean): AppResult<SearchAnswer> {
        val result = search.smart(text, typing = typing, everyCount = false).orReturn { return it }
        return AppResult.Success(
            place.copy(
                level = result.step?.toLevel(),
                hits = result.ayahs.map { it.toHit() },
                counts = result.counts.mapKeys { it.key.toLevel() },
                places = result.places,
                quoted = result.quoted,
                dropped = result.droppedWords,
                corrections = result.corrections,
            ),
        )
    }

    /** An answer with the place [text] names, if any, and nothing searched yet. */
    private suspend fun answerOf(text: String, words: PlaceWords): AppResult<SearchAnswer> {
        val typed = ReferenceWords(words.page, words.juz, words.hizb, words.surah)
        val place = search.reference(text, typed).orReturn { return it }?.toPlace()
        val surah = when (place) {
            is TypedPlace.Verse -> place.key.surah
            is TypedPlace.Verses -> place.from.surah
            is TypedPlace.Chapter -> place.number
            is TypedPlace.Page, is TypedPlace.Juz, is TypedPlace.Hizb, null -> null
        }
        val name = surah?.let { number ->
            quran.surahs().orReturn { return it }.firstOrNull { it.number == number }?.name
        }
        return AppResult.Success(SearchAnswer(place = place, placeSurah = name))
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

    /** The ayahs that match [text] under the reader's own choices: nothing is widened (search-rules §6). */
    suspend fun advanced(text: String, choices: AdvancedSearch): AppResult<List<AyahHit>> {
        val query = ManualQuery(
            text = text,
            words = when (choices.words) {
                WordsRule.Phrase -> WordsMatch.Phrase
                WordsRule.All -> WordsMatch.All
                WordsRule.Any -> WordsMatch.Any
            },
            forms = when (choices.forms) {
                FormsRule.AsTyped -> WordForms.AsTyped
                FormsRule.AllForms -> WordForms.AllForms
                FormsRule.Root -> WordForms.Root
            },
            scope = when (val place = choices.place) {
                SearchPlace.WholeQuran -> SearchScope.Quran
                is SearchPlace.Chapter -> SearchScope.Surah(place.number)
                is SearchPlace.Juz -> SearchScope.Juz(place.number)
                is SearchPlace.Hizb -> SearchScope.Hizb(place.number)
            },
            exclude = choices.exclude,
            exactMarks = choices.exactMarks,
        )
        return when (val result = search.manual(query)) {
            is AppResult.Success -> AppResult.Success(result.value.ayahs.map { it.toHit() })
            is AppResult.Failure -> result
        }
    }

    /** [hits] as words to draw, with each content-word range highlighted on the Mushaf words that show it. */
    suspend fun show(hits: List<AyahHit>): AppResult<List<FoundAyah>> =
        withContext(dispatchers.default) { found(hits) }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun found(hits: List<AyahHit>): AppResult<List<FoundAyah>> {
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
                val juz = quran.juz(hit.key).orReturn { return it }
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
