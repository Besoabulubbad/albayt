package app.qurancommunity.core.domain

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.quran.AyahMatch
import app.qurancommunity.core.quran.ManualQuery
import app.qurancommunity.core.quran.ManualResult
import app.qurancommunity.core.quran.QuranSearch
import app.qurancommunity.core.quran.SearchScope
import app.qurancommunity.core.quran.WordForms
import app.qurancommunity.core.quran.WordsMatch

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
 * marks that were typed, on the words as they are written.
 */
data class AdvancedSearch(
    val words: WordsRule = WordsRule.All,
    val forms: FormsRule = FormsRule.AllForms,
    val place: SearchPlace = SearchPlace.WholeQuran,
    val exclude: String = "",
    val exactMarks: Boolean = false,
)

/**
 * What the reader's own choices found: the [hits] in Mushaf order, the [places] of a one-word query, the words past
 * the 10-word limit, and the [roots] searched when «الجذر» was chosen. When nothing was found, the [ways] on: each
 * a single change that finds something.
 */
data class AdvancedAnswer(
    val hits: List<AyahHit> = emptyList(),
    val places: Int? = null,
    val dropped: List<String> = emptyList(),
    val roots: List<String> = emptyList(),
    val ways: List<WayOn> = emptyList(),
)

/** One thing the reader could let go of, or change, for results. */
enum class Change { Spelling, Marks, Exclude, Place, AllWords, AnyWord, AllForms, Root, Everything }

/** [change] made to the search: what would then be asked ([text], [choices]) and how many ayahs it finds. */
data class WayOn(val change: Change, val text: String, val choices: AdvancedSearch, val ayahs: Int)

/** Runs the reader's own choices, and when they find nothing, looks for the nearest search that does. */
internal class ChosenSearch(private val search: QuranSearch) {

    suspend operator fun invoke(text: String, choices: AdvancedSearch, typing: Boolean): AppResult<AdvancedAnswer> {
        val result = when (val found = search.manual(query(text, choices, typing))) {
            is AppResult.Success -> found.value
            is AppResult.Failure -> return found
        }
        return AppResult.Success(
            AdvancedAnswer(
                hits = result.ayahs.map(AyahMatch::toHit),
                places = result.places,
                dropped = result.droppedWords,
                roots = result.roots,
                ways = if (result.ayahs.isEmpty() && !typing) waysOn(text, choices, result) else emptyList(),
            ),
        )
    }

    /** Each choice let go alone; when none is enough, all of them together. */
    private suspend fun waysOn(text: String, choices: AdvancedSearch, result: ManualResult): List<WayOn> {
        val single = buildList {
            val spelled = corrected(text, result)
            if (spelled != text) add(Triple(Change.Spelling, spelled, choices))
            if (choices.exactMarks) add(Triple(Change.Marks, text, choices.copy(exactMarks = false)))
            if (choices.exclude.isNotBlank()) add(Triple(Change.Exclude, text, choices.copy(exclude = "")))
            if (choices.place != SearchPlace.WholeQuran) {
                add(Triple(Change.Place, text, choices.copy(place = SearchPlace.WholeQuran)))
            }
            if (choices.words == WordsRule.Phrase) {
                add(Triple(Change.AllWords, text, choices.copy(words = WordsRule.All)))
            }
            if (choices.words != WordsRule.Any) add(Triple(Change.AnyWord, text, choices.copy(words = WordsRule.Any)))
            if (!choices.exactMarks && choices.forms == FormsRule.AsTyped) {
                add(Triple(Change.AllForms, text, choices.copy(forms = FormsRule.AllForms)))
            }
            if (!choices.exactMarks && choices.forms != FormsRule.Root) {
                add(Triple(Change.Root, text, choices.copy(forms = FormsRule.Root)))
            }
        }.mapNotNull { (change, words, changed) -> way(change, words, changed) }
        if (single.isNotEmpty()) return single
        return listOfNotNull(way(Change.Everything, corrected(text, result), AdvancedSearch(words = WordsRule.Any)))
    }

    private suspend fun way(change: Change, text: String, choices: AdvancedSearch): WayOn? {
        val found = (search.manual(query(text, choices, typing = false)) as? AppResult.Success)?.value?.ayahs.orEmpty()
        return if (found.isEmpty()) null else WayOn(change, text, choices, found.size)
    }

    /** [text] with each word the Quran does not have in its nearest spelling. */
    private fun corrected(text: String, result: ManualResult): String = text.trim().split(' ')
        .joinToString(" ") { word -> result.corrections[word]?.firstOrNull() ?: word }

    private fun query(text: String, choices: AdvancedSearch, typing: Boolean) = ManualQuery(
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
        typing = typing,
    )
}
