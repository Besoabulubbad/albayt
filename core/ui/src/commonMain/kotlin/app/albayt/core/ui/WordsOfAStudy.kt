package app.albayt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.Neighbour
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordSide
import app.albayt.core.model.WordTie
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.study_beside_after
import app.albayt.core.ui.resources.study_beside_before
import app.albayt.core.ui.resources.study_beside_first
import app.albayt.core.ui.resources.study_beside_last
import app.albayt.core.ui.resources.study_beside_with
import app.albayt.core.ui.resources.study_places_few
import app.albayt.core.ui.resources.study_places_many
import app.albayt.core.ui.resources.study_places_one
import app.albayt.core.ui.resources.study_places_other
import app.albayt.core.ui.resources.study_places_two
import app.albayt.core.ui.resources.study_places_zero
import app.albayt.core.ui.resources.study_root
import app.albayt.core.ui.resources.study_run_few
import app.albayt.core.ui.resources.study_run_many
import app.albayt.core.ui.resources.study_run_one
import app.albayt.core.ui.resources.study_run_other
import app.albayt.core.ui.resources.study_run_two
import app.albayt.core.ui.resources.study_run_zero
import app.albayt.core.ui.resources.study_search_or
import app.albayt.core.ui.resources.study_search_with
import app.albayt.core.ui.resources.study_searches_few
import app.albayt.core.ui.resources.study_searches_many
import app.albayt.core.ui.resources.study_searches_one
import app.albayt.core.ui.resources.study_searches_other
import app.albayt.core.ui.resources.study_searches_two
import app.albayt.core.ui.resources.study_searches_zero
import app.albayt.core.ui.resources.study_words_few
import app.albayt.core.ui.resources.study_words_many
import app.albayt.core.ui.resources.study_words_one
import app.albayt.core.ui.resources.study_words_other
import app.albayt.core.ui.resources.study_words_two
import app.albayt.core.ui.resources.study_words_zero
import org.jetbrains.compose.resources.stringResource

/**
 * A word of «دراسة» as its page is titled and its rows are (design v10 C1, Q9): a form by its name in the data, with
 * its marks; a root by its letters apart, «الجذر ص ل و»; a word with neither by its own writing.
 */
@Composable
fun StudyWord.title(): String = when (this) {
    is StudyWord.Form -> name
    is StudyWord.Root -> rootName(letters)
    is StudyWord.Formless -> rootName(root)
    is StudyWord.Written -> text
    is StudyWord.Shape -> letters
    is StudyWord.Search -> search.name()
    is StudyWord.Run -> wordsInARow(words)
    is StudyWord.Beside -> title()
}

/** «صَلَوٰة ، وقبلها أَقَامَ»، «صَلَوٰة في أول الآية». */
@Composable
private fun StudyWord.Beside.title(): String {
    val other = by.name() ?: return stringResource(
        if (side == WordSide.Before) Res.string.study_beside_first else Res.string.study_beside_last,
        form.name,
    )
    return stringResource(
        when (side) {
            WordSide.Before -> Res.string.study_beside_before
            WordSide.After -> Res.string.study_beside_after
            WordSide.With -> Res.string.study_beside_with
        },
        form.name,
        other,
    )
}

/** «٤ كلمات متتابعة»: how long a run of words is. */
@Composable
fun wordsInARow(count: Int): String {
    val language = LocalAppLanguage.current
    return pluralString(WordsInARow, count, remember(language) { AppFormatter(language) }.digits(count))
}

/** What stands beside a word, as its row names it; null for the ayah's edge, which has no name of its own. */
fun Neighbour.name(): String? = when (this) {
    is Neighbour.Word -> form.name
    is Neighbour.Letters -> letters
    Neighbour.Edge -> null
}

/**
 * The short name of a search, by its words alone (design v10 Q7a): «الصلاة مع الزكاة»، «صلّى على» for two that follow
 * one another, «الصلاة أو الزكاة».
 */
@Composable
fun StudySearch.name(): String = added.fold(first.text) { name, (word, tie) ->
    when (tie) {
        WordTie.RightAfter -> name + " " + word.text
        WordTie.Either -> stringResource(Res.string.study_search_or, name, word.text)
        else -> stringResource(Res.string.study_search_with, name, word.text)
    }
}

/** «الجذر ص ل و»: a root's [letters] stand apart, as the books of the language write them. */
@Composable
fun rootName(letters: String): String =
    stringResource(Res.string.study_root, letters.toList().joinToString(LETTERS_APART))

/** «موضع واحد»، «موضعان»، «٣ مواضع»، «٨٣ موضعًا». */
@Composable
fun placesCounted(count: Int, format: AppFormatter): String = pluralString(Places, count, format.digits(count))

/**
 * What a study holds, on its card, under its name and in the sheet that adds to one: «كلمتان ، ١٢ آية», or «١٢ آية» for
 * one that gathers from no word.
 */
@Composable
fun studyHolds(study: VerseCollection, format: AppFormatter): String =
    studyHolds(study.wordCount, study.verseCount, format, study.searchCount)

@Composable
fun studyHolds(words: Int, ayahs: Int, format: AppFormatter, searches: Int = 0): String = format.parts(
    listOfNotNull(
        pluralString(Words, words, format.digits(words)).takeIf { words > 0 },
        pluralString(Searches, searches, format.digits(searches)).takeIf { searches > 0 },
        pluralString(Ayahs, ayahs, format.digits(ayahs)).takeIf { ayahs > 0 || words + searches == 0 },
    ),
)

/** Between the letters of a root: a space that does not let a line break inside it. */
private const val LETTERS_APART = "\u00A0"

private val Places = Plural(
    Res.string.study_places_zero,
    Res.string.study_places_one,
    Res.string.study_places_two,
    Res.string.study_places_few,
    Res.string.study_places_many,
    Res.string.study_places_other,
)

private val WordsInARow = Plural(
    Res.string.study_run_zero,
    Res.string.study_run_one,
    Res.string.study_run_two,
    Res.string.study_run_few,
    Res.string.study_run_many,
    Res.string.study_run_other,
)

private val Words = Plural(
    Res.string.study_words_zero,
    Res.string.study_words_one,
    Res.string.study_words_two,
    Res.string.study_words_few,
    Res.string.study_words_many,
    Res.string.study_words_other,
)

private val Searches = Plural(
    Res.string.study_searches_zero,
    Res.string.study_searches_one,
    Res.string.study_searches_two,
    Res.string.study_searches_few,
    Res.string.study_searches_many,
    Res.string.study_searches_other,
)
