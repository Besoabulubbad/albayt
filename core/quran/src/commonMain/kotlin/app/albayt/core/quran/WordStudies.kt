package app.albayt.core.quran

import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.Neighbour
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.Neighbours
import app.albayt.core.model.RootForm
import app.albayt.core.model.RootForms
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WholeShape
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.model.WrittenShape

/**
 * Every printed word of the Quran by its form, its root, or its writing (docs/specs/search-rules.md §10): made once
 * from the words the search itself reads, so that a count here is the count there.
 */
internal class WordStudies(private val ayahs: List<IndexedAyah>, private val shapes: MushafShapes) {

    private val at = HashMap<AyahKey, Int>(ayahs.size * 2)
    private val places = HashMap<StudyWord, MutableList<WordRange>>()
    private val formsOf = HashMap<String, MutableSet<StudyWord>>()

    init {
        ayahs.forEachIndexed { a, ayah ->
            at[ayah.key] = a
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

    /**
     * «الرسم» (search-rules §11): how the Mushaf writes [form], by the word's own letters and then by the whole word,
     * the most frequent first, then by their letters. Null when the text has no such form.
     */
    fun shapesOf(form: StudyWord.Form): List<WrittenShape>? = places[form]?.let { all ->
        all.groupBy(::core).map { (core, standing) ->
            val wholes = standing.groupingBy(::whole).eachCount()
                .map { (whole, count) -> WholeShape(StudyWord.Shape(form, WrittenShapes.drawn(whole)), count) }
            WrittenShape(
                letters = WrittenShapes.drawn(core),
                places = standing.size,
                wholes = wholes.sortedWith(compareByDescending(WholeShape::places).thenBy { it.word.letters }),
            )
        }.sortedWith(compareByDescending(WrittenShape::places).thenBy { it.letters })
    }

    /** The ayah and the printed word that [place] is. */
    private fun printed(place: WordRange): Pair<Int, Int> {
        val a = at.getValue(place.key)
        return a to ayahs[a].groups.indexOfFirst { it.first == place.first - 1 }
    }

    private fun whole(place: WordRange) = printed(place).let { (a, m) -> shapes.whole(a, m) }

    private fun core(place: WordRange) = printed(place).let { (a, m) -> shapes.core(a, m) }

    fun placesOf(word: StudyWord): WordPlaces? = when (word) {
        is StudyWord.Shape -> places[word.form]
            ?.filter { whole(it) == WrittenShapes.read(word.letters) }
            ?.takeIf { it.isNotEmpty() }
        is StudyWord.Beside -> return besideOf(word)
        else -> places[word]
    }?.let { WordPlaces(word, it) }

    /** «الجوار» (search-rules §12): what stands beside [form], the most frequent first. Null for no such form. */
    fun neighboursOf(form: StudyWord.Form): Neighbours? = places[form]?.let { all ->
        val at = all.map(::printed)
        fun count(side: WordSide, by: Iterable<Neighbour>) = by.groupingBy { it }.eachCount()
            .map { (one, count) -> NeighbourCount(StudyWord.Beside(form, side, one), count) }
            .sortedWith(NEAREST)
        Neighbours(
            before = count(WordSide.Before, at.map { (a, m) -> neighbour(a, m - 1) }),
            after = count(WordSide.After, at.map { (a, m) -> neighbour(a, m + 1) }),
            with = count(WordSide.With, at.map { it.first }.distinct().flatMap { rooted(it) - Neighbour.Word(form) }),
        )
    }

    /** What the [m]th printed word of an ayah is, to the word beside it; past the ayah's ends, its edge. */
    private fun neighbour(a: Int, m: Int): Neighbour {
        if (m !in ayahs[a].groups.indices) return Neighbour.Edge
        val form = ayahs[a].studyWord(m) as? StudyWord.Form
        return if (form != null) Neighbour.Word(form) else Neighbour.Letters(WrittenShapes.drawn(shapes.whole(a, m)))
    }

    /** The forms of an ayah that have a root, each once: the rest are in nearly every ayah. */
    private fun rooted(a: Int): Set<Neighbour> = ayahs[a].groups.indices
        .mapNotNullTo(LinkedHashSet()) { m -> neighbour(a, m).takeIf { it is Neighbour.Word && it.form.root != null } }

    /** The places of a form that stand so to another word, each with that word lit beside it. */
    private fun besideOf(word: StudyWord.Beside): WordPlaces? {
        val beside = LinkedHashMap<WordRange, List<WordRange>>()
        places[word.form].orEmpty().forEach { place ->
            val (a, m) = printed(place)
            val around = when (word.side) {
                WordSide.Before -> listOf(m - 1)
                WordSide.After -> listOf(m + 1)
                WordSide.With -> ayahs[a].groups.indices - m
            }.filter { neighbour(a, it) == word.by }
            if (around.isNotEmpty()) beside[place] = around.mapNotNull { ayahs[a].range(it) }
        }
        return if (beside.isEmpty()) null else WordPlaces(word, beside.keys.toList(), beside)
    }

    fun formsOf(root: String): RootForms? {
        val all = places[StudyWord.Root(root)] ?: return null
        val forms = formsOf.getValue(root).map { RootForm(it, places.getValue(it).size) }
        return RootForms(root, forms.sortedWith(ORDER), all.size, all.distinctBy { it.key }.size)
    }

    fun wordsOf(key: AyahKey): List<AyahWord>? = at[key]?.let(ayahs::get)?.let { ayah ->
        ayah.groups.indices.map { m ->
            val word = ayah.studyWord(m)
            val root = ayah.roots[m]
            AyahWord(m + 1, word, root, places.getValue(root?.let(StudyWord::Root) ?: word).size)
        }
    }

    /** What the printed words that [ranges] light are studied as, the one with the most of them first. */
    fun behind(ranges: List<WordRange>): List<StudyWord> = ranges.flatMap { range ->
        val ayah = ayahs[at.getValue(range.key)]
        ayah.groups.indices.filter { m -> ayah.groups[m].let { it.first < range.last && it.last + 1 >= range.first } }
            .map { m -> range.key to m }
    }.distinct().groupingBy { (key, m) -> ayahs[at.getValue(key)].studyWord(m) }.eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<StudyWord, Int>> { it.value }.thenBy { it.key.code })
        .map { it.key }

    private companion object {
        /** The most frequent first, then by letters, then by marks; what has no form is last. */
        val ORDER = compareBy<RootForm> { it.word is StudyWord.Formless }
            .thenByDescending { it.places }
            .thenBy { QuranText.searchForm(it.name) }
            .thenBy { it.name }

        /** The most frequent first, then by letters, then by marks. An ayah's edge has no letters. */
        val NEAREST = compareByDescending<NeighbourCount> { it.count }
            .thenBy { QuranText.searchForm(it.name) }
            .thenBy { it.name }
            .thenBy { it.word.code }

        val NeighbourCount.name: String
            get() = when (val by = word.by) {
                is Neighbour.Word -> by.form.name
                is Neighbour.Letters -> by.letters
                Neighbour.Edge -> ""
            }

        val RootForm.name: String get() = (word as? StudyWord.Form)?.name.orEmpty()
    }
}

/** The [m]th printed word of an ayah, as the content words it is written as; null past the ayah's ends. */
private fun IndexedAyah.range(m: Int): WordRange? =
    groups.getOrNull(m)?.let { WordRange(key, it.first + 1, it.last + 1) }

/** What the [m]th printed word of an ayah is studied as. */
internal fun IndexedAyah.studyWord(m: Int): StudyWord {
    val root = roots[m]
    val form = forms[m]
    return when {
        form != null -> StudyWord.Form(form, root)
        root != null -> StudyWord.Formless(root)
        else -> StudyWord.Written(asWritten(mushafTexts[m]))
    }
}

/** A printed word without the signs that stand by it and are not of it: a pause, the start of a quarter. */
private fun asWritten(text: String): String = text.filterNot { it in PAUSES || it == QUARTER }

private val PAUSES = '\u06D6'..'\u06DC'
private const val QUARTER = '\u06DE'

/**
 * A form's name as the data has it, without a shadda on its first letter: «دَّهْر», which the data writes as it stands
 * after the article, is «دَهْر» (design v10, STUDY.md §5.1).
 */
internal fun formName(lemma: String): String =
    if (lemma.length > 1 && lemma[1] == SHADDA) lemma.removeRange(1, 2) else lemma

private const val SHADDA = '\u0651'
