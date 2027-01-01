package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.map
import app.albayt.core.data.StudyWordsRepository
import app.albayt.core.model.AddedWord
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.KeptSearch
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.Surah
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.model.rootLetters
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.StudySearches
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * «بأي صورة» of one typed word (design v10 Q7b): how many [places] each way of taking it finds in the whole Quran, so
 * that the difference between them is seen before one is chosen. [WordWay.Marked] has none until a mark is typed.
 *
 * [writings] are how the Mushaf writes the word, where it does not write it as it was typed. [forms] and [roots] are
 * what the last two ways gather, by name; they are of one word, and a phrase has none.
 */
data class WaysOfAWord(
    val places: Map<WordWay, Int>,
    val writings: List<MushafWriting> = emptyList(),
    val forms: List<StudyWord> = emptyList(),
    val roots: List<String> = emptyList(),
)

/**
 * An ayah an advanced search found, with what is lit in it ([hit]). Where a second word stands in the ayah before or
 * after it («في آيتين متتاليتين»), [beside] holds that ayah with its own light.
 */
data class SearchedAyah(val hit: AyahHit, val beside: List<AyahHit> = emptyList())

/**
 * What an advanced search found: its [ayahs] in the Mushaf's order, and its [places], which are counted, grouped and
 * walked. [dropped], the search had more words than are searched at once.
 */
data class SearchedAyahs(val ayahs: List<SearchedAyah>, val places: List<WordRange>, val dropped: Boolean = false)

/** The one condition that was let go of, for a search that found nothing (design v10 Q7c, as E2). */
sealed interface LooserBy {
    /** The word [text] is taken by a wider [way]. */
    data class Way(val text: String, val way: WordWay) : LooserBy

    /** The word [text] is anywhere in the ayah. */
    data class Tie(val text: String) : LooserBy

    /** The word [text] is not asked for. */
    data class Word(val text: String) : LooserBy
    data object Area : LooserBy
    data object Standing : LooserBy

    /** The ayahs that hold [text] are not left out. */
    data class Without(val text: String) : LooserBy
}

/** A [search] that differs from one that found nothing [by] one condition, and finds this many [ayahs]. */
data class LooserSearch(val by: LooserBy, val search: StudySearch, val ayahs: Int)

/** A search a study keeps, as its row says it (design v10 Q7a), with what it finds today. */
data class KeptSearchRow(
    val search: StudySearch,
    val studyId: String,
    val studyName: String,
    val ayahs: Int,
    val places: Int,
)

/** The three lists of «قارن كلمتين» (design v10 Q7e): the ayahs that hold both words, and those that hold one alone. */
enum class ComparedSide {
    Together,
    First,
    Second,
    ;

    /** The search whose ayahs this list is. */
    fun of(first: SoughtWord, second: SoughtWord): StudySearch = when (this) {
        Together -> StudySearch(first, added = listOf(AddedWord(second)))
        First -> StudySearch(first, without = second)
        Second -> StudySearch(second, without = first)
    }
}

/**
 * One of two words compared, by its numbers in the whole Quran. [gathers] is the one form or the one root that it is
 * taken as; null where it is taken as it was typed, and where what was typed gathers several.
 */
data class ComparedWord(
    val sought: SoughtWord,
    val gathers: StudyWord?,
    val places: Int,
    val ayahs: Int,
    val surahs: Int,
)

/** Two words side by side (design v10 Q7e), and how many [ayahs] are in each of their three lists. */
data class ComparedWords(val first: ComparedWord, val second: ComparedWord, val ayahs: Map<ComparedSide, Int>)

/**
 * «بحث متقدم» for whoever studies (design v10 Q7 to Q7c; docs/specs/search-rules.md §11; docs/specs/screens/study.md):
 * what a search finds, what each way of taking a word would find, what is found when one condition is let go of, and
 * the searches the person's studies keep.
 */
class StudySearching(
    private val searches: StudySearches,
    private val quran: QuranReader,
    private val actions: AyahActions,
    private val kept: StudyWordsRepository,
) {
    suspend fun surahs(): AppResult<List<Surah>> = quran.surahs()

    suspend fun find(search: StudySearch): AppResult<SearchedAyahs> = searches.find(search.tidy).map { found ->
        SearchedAyahs(
            ayahs = found.ayahs.map { (match, beside) -> SearchedAyah(match.toHit(), beside.map { it.toHit() }) },
            places = found.places,
            dropped = found.dropped.isNotEmpty(),
        )
    }

    /** [places] by their forms and by how the Mushaf writes them. */
    suspend fun groups(places: List<WordRange>): AppResult<FoundGroups> = searches.groups(places)

    @Suppress("ReturnCount") // one early failure exit per question, via orReturn
    suspend fun ways(text: String): AppResult<WaysOfAWord> {
        if (text.isBlank()) return AppResult.Success(WaysOfAWord(emptyMap()))
        val found = WordWay.entries.filter { it != WordWay.Marked || text.any(::isMark) }.associateWith { way ->
            searches.find(StudySearch(SoughtWord(text.trim(), way))).orReturn { return it }.places
        }
        val writings = if (found.getValue(WordWay.AsDrawn).isEmpty()) {
            drawn(text.trim()).orReturn { return it }
        } else {
            emptyList()
        }
        val forms = gathered(found.getValue(WordWay.AllForms)).orReturn { return it }
        val roots = gathered(found.getValue(WordWay.Root)).orReturn { return it }
        return AppResult.Success(
            WaysOfAWord(
                found.mapValues { it.value.size },
                writings,
                forms,
                roots.mapNotNull { it.rootLetters }.distinct(),
            ),
        )
    }

    /**
     * How the Mushaf writes [text], each with the places it finds when it is pressed. One whose places are all found
     * by another that is offered is not offered beside it: «وٱلصلوة» is found with «ٱلصلوة».
     */
    private suspend fun drawn(text: String): AppResult<List<MushafWriting>> {
        val offered = mutableListOf<MushafWriting>()
        val covered = HashSet<WordRange>()
        for (writing in searches.writings(text).orReturn { return it }.take(WRITINGS_LOOKED_AT)) {
            val search = StudySearch(SoughtWord(writing.letters, WordWay.AsDrawn))
            val places = searches.find(search).orReturn { return it }.places
            if (covered.addAll(places)) offered += writing.copy(places = places.size)
            if (offered.size == WRITINGS_OFFERED) break
        }
        return AppResult.Success(offered)
    }

    /** The words behind [places], the most frequent first; none for places that are of several words in a row. */
    private suspend fun gathered(places: List<WordRange>): AppResult<List<StudyWord>> =
        searches.groups(places).map { groups -> groups.forms.mapNotNull { it.words.singleOrNull() } }

    /** «قارن كلمتين»: [first] and [second], each counted alone, and the three lists they part the ayahs into. */
    @Suppress("ReturnCount") // one early failure exit per question, via orReturn
    suspend fun compare(first: SoughtWord, second: SoughtWord): AppResult<ComparedWords> {
        val one = compared(first).orReturn { return it }
        val other = compared(second).orReturn { return it }
        val ayahs = ComparedSide.entries.associateWith { side ->
            searches.find(side.of(first, second).tidy).orReturn { return it }.ayahs.size
        }
        return AppResult.Success(ComparedWords(one, other, ayahs))
    }

    @Suppress("ReturnCount") // one early failure exit per question, via orReturn
    private suspend fun compared(word: SoughtWord): AppResult<ComparedWord> {
        val found = searches.find(StudySearch(word).tidy).orReturn { return it }
        val gathers = when (word.way) {
            WordWay.AllForms -> gathered(found.places).orReturn { return it }.singleOrNull()
            WordWay.Root -> gathered(found.places).orReturn { return it }.mapNotNull { it.rootLetters }.distinct()
                .singleOrNull()?.let(StudyWord::Root)
            else -> null
        }
        val surahs = found.ayahs.distinctBy { (match, _) -> match.key.surah }.size
        return AppResult.Success(ComparedWord(word, gathers, found.places.size, found.ayahs.size, surahs))
    }

    /** Every search that differs from [search] by one condition let go of, and finds something, in the page's order. */
    suspend fun looser(search: StudySearch): AppResult<List<LooserSearch>> {
        val found = looserThan(search.tidy).map { (by, looser) ->
            LooserSearch(by, looser, searches.find(looser).orReturn { return it }.ayahs.size)
        }
        return AppResult.Success(found.filter { it.ayahs > 0 })
    }

    /**
     * The searches the person's studies keep, the last used first, each with what it finds today. One that is in two
     * studies is one row, of the study it was last used in.
     */
    fun keptSearches(): Flow<AppResult<List<KeptSearchRow>>> =
        combine(kept.searches(), actions.studies()) { all, studies ->
            val names = studies.associate { it.id to it.name.orEmpty() }
            rows(all.distinctBy { it.search }, names)
        }

    private suspend fun rows(all: List<KeptSearch>, names: Map<String, String>): AppResult<List<KeptSearchRow>> =
        AppResult.Success(
            all.mapNotNull { one ->
                // A study deleted a moment ago has no name here, and its searches leave with it.
                names[one.studyId]?.let { name ->
                    val found = searches.find(one.search).orReturn { return it }
                    KeptSearchRow(one.search, one.studyId, name, found.ayahs.size, found.places.size)
                }
            },
        )

    /** A kept search was run again from its row: it is the last used. */
    suspend fun used(row: KeptSearchRow) = kept.used(row.studyId, row.search)

    companion object {
        /** How many of the Mushaf's writings of a word are looked at, the most frequent first, and how many offered. */
        private const val WRITINGS_LOOKED_AT = 12
        private const val WRITINGS_OFFERED = 4

        /** A vowel mark, or any sign that stands on a letter. */
        private fun isMark(sign: Char) = sign.category == CharCategory.NON_SPACING_MARK

        /** [search] with each of its conditions let go of alone. */
        internal fun looserThan(search: StudySearch): List<Pair<LooserBy, StudySearch>> = buildList {
            wider(search.first).forEach { add(LooserBy.Way(it.text, it.way) to search.copy(first = it)) }
            search.added.forEachIndexed { i, added ->
                fun with(word: AddedWord) =
                    search.copy(added = search.added.mapIndexed { j, other -> if (i == j) word else other })
                wider(added.word).forEach { add(LooserBy.Way(it.text, it.way) to with(added.copy(word = it))) }
                if (added.tie != WordTie.SameAyah && added.tie != WordTie.Either) {
                    add(LooserBy.Tie(added.word.text) to with(added.copy(tie = WordTie.SameAyah)))
                }
                if (added.tie != WordTie.Either) {
                    add(LooserBy.Word(added.word.text) to search.copy(added = search.added - added))
                }
            }
            if (search.area != SearchArea.WholeQuran) add(LooserBy.Area to search.copy(area = SearchArea.WholeQuran))
            if (search.standing != WordStanding.Anywhere) {
                add(LooserBy.Standing to search.copy(standing = WordStanding.Anywhere))
            }
            search.without?.let { add(LooserBy.Without(it.text) to search.copy(without = null)) }
        }

        /** The ways wider than the one [word] is taken by: its forms, then its root. */
        private fun wider(word: SoughtWord): List<SoughtWord> = when (word.way) {
            WordWay.Root -> emptyList()
            WordWay.AllForms -> listOf(WordWay.Root)
            else -> listOf(WordWay.AllForms, WordWay.Root)
        }.map { word.copy(way = it) }
    }
}
