package app.albayt.core.quran

import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.RootForm
import app.albayt.core.model.RootForms
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange

/**
 * Every printed word of the Quran by its form, its root, or its writing (docs/specs/search-rules.md §10): made once
 * from the words the search itself reads, so that a count here is the count there.
 */
internal class WordStudies(ayahs: List<IndexedAyah>) {

    private val byKey = ayahs.associateBy { it.key }
    private val places = HashMap<StudyWord, MutableList<WordRange>>()
    private val formsOf = HashMap<String, MutableSet<StudyWord>>()

    init {
        ayahs.forEach { ayah ->
            ayah.groups.forEachIndexed { m, group ->
                val range = WordRange(ayah.key, group.first + 1, group.last + 1)
                val word = ayah.studyWord(m)
                places.getOrPut(word, ::mutableListOf) += range
                ayah.roots[m]?.let { root ->
                    places.getOrPut(StudyWord.Root(root), ::mutableListOf) += range
                    formsOf.getOrPut(root, ::mutableSetOf) += word
                }
            }
        }
    }

    /** What the [m]th printed word of an ayah is studied as. */
    private fun IndexedAyah.studyWord(m: Int): StudyWord {
        val root = roots[m]
        val form = forms[m]
        return when {
            form != null -> StudyWord.Form(form, root)
            root != null -> StudyWord.Formless(root)
            else -> StudyWord.Written(asWritten(mushafTexts[m]))
        }
    }

    fun placesOf(word: StudyWord): WordPlaces? = places[word]?.let { WordPlaces(word, it) }

    fun formsOf(root: String): RootForms? {
        val all = places[StudyWord.Root(root)] ?: return null
        val forms = formsOf.getValue(root).map { RootForm(it, places.getValue(it).size) }
        return RootForms(root, forms.sortedWith(ORDER), all.size, all.distinctBy { it.key }.size)
    }

    fun wordsOf(key: AyahKey): List<AyahWord>? = byKey[key]?.let { ayah ->
        ayah.groups.indices.map { m ->
            val word = ayah.studyWord(m)
            val root = ayah.roots[m]
            AyahWord(m + 1, word, root, places.getValue(root?.let(StudyWord::Root) ?: word).size)
        }
    }

    /** What the printed words that [ranges] light are studied as, the one with the most of them first. */
    fun behind(ranges: List<WordRange>): List<StudyWord> = ranges.flatMap { range ->
        val ayah = byKey.getValue(range.key)
        ayah.groups.indices.filter { m -> ayah.groups[m].let { it.first < range.last && it.last + 1 >= range.first } }
            .map { m -> range.key to m }
    }.distinct().groupingBy { (key, m) -> byKey.getValue(key).studyWord(m) }.eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<StudyWord, Int>> { it.value }.thenBy { it.key.code })
        .map { it.key }

    private companion object {
        /** The most frequent first, then by letters, then by marks; what has no form is last. */
        val ORDER = compareBy<RootForm> { it.word is StudyWord.Formless }
            .thenByDescending { it.places }
            .thenBy { QuranText.searchForm(it.name) }
            .thenBy { it.name }

        val RootForm.name: String get() = (word as? StudyWord.Form)?.name.orEmpty()

        /** A printed word without the signs that stand by it and are not of it: a pause, the start of a quarter. */
        fun asWritten(text: String): String = text.filterNot { it in PAUSES || it == QUARTER }

        val PAUSES = '\u06D6'..'\u06DC'
        const val QUARTER = '\u06DE'
    }
}

/**
 * A form's name as the data has it, without a shadda on its first letter: «دَّهْر», which the data writes as it stands
 * after the article, is «دَهْر» (design v10, STUDY.md §5.1).
 */
internal fun formName(lemma: String): String =
    if (lemma.length > 1 && lemma[1] == SHADDA) lemma.removeRange(1, 2) else lemma

private const val SHADDA = '\u0651'
