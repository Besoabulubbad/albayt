package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.StudyWord
import app.albayt.core.model.VerseCollection
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.study_places_few
import app.albayt.core.ui.resources.study_places_many
import app.albayt.core.ui.resources.study_places_one
import app.albayt.core.ui.resources.study_places_other
import app.albayt.core.ui.resources.study_places_two
import app.albayt.core.ui.resources.study_places_zero
import app.albayt.core.ui.resources.study_root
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
    studyHolds(study.wordCount, study.verseCount, format)

@Composable
fun studyHolds(words: Int, ayahs: Int, format: AppFormatter): String = format.parts(
    listOfNotNull(
        pluralString(Words, words, format.digits(words)).takeIf { words > 0 },
        pluralString(Ayahs, ayahs, format.digits(ayahs)).takeIf { ayahs > 0 || words == 0 },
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

private val Words = Plural(
    Res.string.study_words_zero,
    Res.string.study_words_one,
    Res.string.study_words_two,
    Res.string.study_words_few,
    Res.string.study_words_many,
    Res.string.study_words_other,
)
