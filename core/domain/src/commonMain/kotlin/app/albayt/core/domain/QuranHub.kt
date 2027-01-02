package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.Surah
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordRange
import app.albayt.core.quran.AyahMatch
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.MushafAlignment
import app.albayt.core.quran.PlainVerse
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.QuranText
import app.albayt.core.quran.Reference
import app.albayt.core.quran.ReferenceWords
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.SearchTerm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Where a juz or a hizb starts: its number, first page, and the surah ([surah], by number, and [surahName]) and ayah
 * it opens with.
 */
data class IndexPart(val number: Int, val firstPage: Int, val surah: Int, val surahName: String, val ayah: Int)

/** One line of the index's «سورة» list (the board's Q1): a surah, or the band where a juz starts. */
sealed interface SurahListEntry {
    data class Chapter(val surah: Surah) : SurahListEntry
    data class JuzStart(val juz: IndexPart) : SurahListEntry
}

/**
 * A quarter of a hizb as the index lists it (the board's Q1b): the [hizb] it is in, the [part] of the hizb that
 * begins here (0 is the hizb's own start, then its quarter, its half and its three quarters), its first page, and
 * the surah and ayah it begins at.
 */
data class IndexQuarter(val hizb: Int, val part: Int, val firstPage: Int, val surahName: String, val ayah: Int)

/** One line of the index's «الجزء» list (the board's Q1b): the band of a juz, or one of its eight quarters. */
sealed interface JuzListEntry {
    data class Band(val juz: IndexPart) : JuzListEntry
    data class Quarter(val quarter: IndexQuarter) : JuzListEntry
}

/**
 * The قُرآن index (the board's Q1 and Q1b): the surahs, where each juz and each hizb starts, and the 240 quarters of
 * the hizbs.
 */
data class QuranIndex(
    val surahs: List<Surah>,
    val juz: List<IndexPart>,
    val hizbs: List<IndexPart>,
    val quarters: List<IndexQuarter>,
) {

    /**
     * The surahs in order with a band where each juz starts (Q1): before the surah a juz opens with, after the surah
     * a juz starts inside. Put together once, when the index is built, so that opening the screen puts nothing
     * together.
     */
    val surahList: List<SurahListEntry> = surahs.flatMap { surah ->
        val (opening, inside) = juz.filter { it.surah == surah.number }.partition { it.ayah == 1 }
        opening.map(SurahListEntry::JuzStart) + SurahListEntry.Chapter(surah) + inside.map(SurahListEntry::JuzStart)
    }

    /** Each juz under its band, with its two hizbs in quarters (Q1b). Put together once, like [surahList]. */
    val juzList: List<JuzListEntry> = quarters.groupBy { juzOf(it.hizb) }.let { ofJuz ->
        juz.flatMap { band ->
            listOf(JuzListEntry.Band(band)) + ofJuz[band.number].orEmpty().map(JuzListEntry::Quarter)
        }
    }
}

/** A juz is two hizbs: hizbs 19 and 20 are juz 10. */
private fun juzOf(hizb: Int): Int = (hizb + 1) / 2

/**
 * Builds the index from the bundled text and the hizb data, once; a juz is two hizbs. Each of the 240 quarters is
 * looked up for its page, off the main thread, the one time the index is built.
 */
class GetQuranIndex(private val quran: QuranReader, private val content: ContentReader) {

    private var known: QuranIndex? = null

    suspend operator fun invoke(): AppResult<QuranIndex> =
        known?.let { AppResult.Success(it) } ?: build().also { known = (it as? AppResult.Success)?.value }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun build(): AppResult<QuranIndex> {
        val surahs = quran.surahs().orReturn { return it }
        val names = surahs.associate { it.number to it.name }
        val parts = content.hizbs().orReturn { return it }
        val hizbs = parts.map { hizb ->
            val page = quran.position(hizb.start).orReturn { return it }.page
            IndexPart(hizb.number, page, hizb.start.surah, names.getValue(hizb.start.surah), hizb.start.ayah)
        }
        val juz = hizbs.filter { it.number % 2 == 1 }.map { it.copy(number = juzOf(it.number)) }
        val quarters = parts.flatMap { hizb ->
            hizb.quarters.mapIndexed { part, start ->
                // A hizb's first quarter is its own start, whose page is already known.
                val page = if (start == hizb.start) {
                    hizbs.first { it.number == hizb.number }.firstPage
                } else {
                    quran.position(start).orReturn { return it }.page
                }
                IndexQuarter(hizb.number, part, page, names.getValue(start.surah), start.ayah)
            }
        }
        return AppResult.Success(QuranIndex(surahs, juz, hizbs, quarters))
    }
}

/**
 * Gets القرآن ready while the reader looks at the first screen: its index, the font the index writes the surahs'
 * names in (when it is on the device), then the search's word index. Opening قُرآن and typing the first letter then
 * wait for nothing.
 */
class PrepareQuran(
    private val index: GetQuranIndex,
    private val search: SearchQuranText,
    private val fonts: MushafFonts,
) {
    suspend operator fun invoke() {
        index()
        fonts.surahNames().first()
        search.prepare()
    }
}

/**
 * A result ready to draw in any form of a list's verses ([TextForm], ADR 0050): the ayah (its page and its Mushaf
 * words) and its surah's name. The same ranges of the search are placed three times: on the Mushaf's words for the
 * printed form ([highlighted], 0-based), on the ayah's ordinary text as the data holds it ([marked]), and on that
 * text with its marks hidden ([bare]).
 */
data class FoundAyah(
    val ayah: Ayah,
    val surahName: String,
    val highlighted: Set<Int>,
    val marked: LitWords,
    val bare: LitWords,
)

/** A verse's [words] in order as ordinary text, and those of them (0-based) the search matched ([lit]). */
data class LitWords(val words: List<String>, val lit: Set<Int>)

internal fun PlainVerse.Text.toLitWords() = LitWords(words, lit)

/**
 * How a list of verses is drawn (ADR 0050): the [form] the person chose in «عرض الآيات وأسماء السور», as it
 * changes, and for the printed form the [font] of a page ([VerseFonts]). The search's results are the first list
 * to read it.
 */
class VerseListLook(settings: AppSettings, private val fonts: VerseFonts) {
    val form: Flow<TextForm> = settings.textForm

    fun font(page: Int): Flow<PageFont> = fonts.font(page)
}

/** The ladder's steps (docs/specs/search-rules.md §5), in order from the narrowest. */
enum class SearchLevel { AsWritten, Attached, Nearest, AllWords, AllForms, Root, NearSpelling }

/** An ayah a search found, with the content-word ranges to highlight. */
data class AyahHit(val key: AyahKey, val ranges: List<WordRange>)

internal fun AyahMatch.toHit() = AyahHit(key, matches)

/** What one level of the ladder holds: its [hits], and for one word typed the [places] they light. */
data class LevelAnswer(val hits: List<AyahHit>, val places: Int?)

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
 * the ayah count at the levels it looked at, the [places] of a one-word query, the words past the 10-word limit, the
 * nearest spellings of words the Quran does not have, and the [place] the text names, if any, with the name of its
 * surah ([placeSurah]) for «افتح البقرة ٢٥٥». [typing]: its last word was read as one that may not be finished.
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
    val typing: Boolean = false,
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
    private val chosen = ChosenSearch(search)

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
                typing = typing,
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

    /**
     * The ayahs at one level of the ladder, for a chip (search-rules §5): the same search, its last word read as it was
     * when the chip was counted ([typing]), so that the chip shows what it says.
     */
    suspend fun atLevel(text: String, level: SearchLevel, typing: Boolean): AppResult<LevelAnswer> =
        when (val result = search.smart(text, typing = typing, at = SearchStep.valueOf(level.name))) {
            is AppResult.Success -> AppResult.Success(
                LevelAnswer(result.value.ayahs.map { it.toHit() }, result.value.places),
            )
            is AppResult.Failure -> result
        }

    /** The ayahs that match [text] under the reader's own choices: nothing is widened (search-rules §6). */
    suspend fun advanced(text: String, choices: AdvancedSearch, typing: Boolean): AppResult<AdvancedAnswer> =
        withContext(dispatchers.default) { chosen(text, choices, typing) }

    /**
     * [hits] as words to draw, in every form: each content-word range lit on the Mushaf words that show it, and on
     * the ayah's own words as ordinary text.
     */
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
                val marked = PlainVerse.of(hit.key, ayah.tanzilText, opening, hit.ranges)
                FoundAyah(
                    ayah = ayah,
                    surahName = names.getValue(hit.key.surah),
                    highlighted = highlighted,
                    marked = marked.toLitWords(),
                    bare = marked.withoutMarks().toLitWords(),
                )
            },
        )
    }

    /**
     * The word of the ayah [key] that is drawn at [place] of it (0-based, as [FoundAyah.highlighted] counts); null for
     * the ayah's mark.
     */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun wordDrawnAt(key: AyahKey, place: Int): AppResult<WordRange?> {
        val opening = quran.ayah(AyahKey(1, 1)).orReturn { return it }.tanzilText.split(' ')
        val words = QuranText.words(key, quran.ayah(key).orReturn { return it }.tanzilText, opening)
        return AppResult.Success(MushafAlignment.contentWords(key, place + 1, words))
    }

    /** Recent searches, newest first, on the device only. */
    fun recent(): Flow<List<String>> = history.recent().map { queries ->
        queries.mapNotNull { query -> query.read().takeIf { it.isNotBlank() } }.distinct()
    }

    suspend fun remember(text: String) = history.record(SearchQuery(listOf(SearchTerm(text))))

    /** Forgets one recent search: every kept search that reads as [text], so it does not come back from under it. */
    suspend fun forget(text: String) {
        history.recent().first().filter { it.read() == text }.forEach { history.remove(it) }
    }

    suspend fun forget() = history.clear()

    private fun SearchStep.toLevel(): SearchLevel = SearchLevel.valueOf(name)

    private fun Reference.toPlace(): TypedPlace = when (this) {
        is Reference.Ayah -> TypedPlace.Verse(key)
        is Reference.Ayahs -> TypedPlace.Verses(from, to)
        is Reference.Page -> TypedPlace.Page(number)
        is Reference.Juz -> TypedPlace.Juz(number)
        is Reference.Hizb -> TypedPlace.Hizb(number)
        is Reference.Surah -> TypedPlace.Chapter(number)
    }
}

/** A kept search as the list of recent ones shows it: its words. */
internal fun SearchQuery.read(): String = terms.joinToString(" ") { it.text }
