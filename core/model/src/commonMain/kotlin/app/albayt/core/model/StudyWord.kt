package app.albayt.core.model

/**
 * What the study of a word is about (design v10 C1, C1b; docs/specs/screens/study.md). A word is known by what the
 * text's own data says of it, never by a number of a database: what a person keeps outlives the data's next build.
 */
sealed interface StudyWord {
    /** The same in one line of text: for the app's history and for what a person keeps. Read back by [of]. */
    val code: String

    /**
     * «هذه الصيغة»: a form, which is its [name] in the data with its marks, and its [root] (null: it has none). Two
     * words of one spelling and one root that differ in their marks, «عِلْم» and «عَلِمَ», are two forms.
     */
    data class Form(val name: String, val root: String?) : StudyWord {
        override val code get() = listOf(FORM, name, root.orEmpty()).joinToString(APART)
    }

    /** «الجذر كله»: every word of a root, by its [letters], «صلو». */
    data class Root(val letters: String) : StudyWord {
        override val code get() = ROOT + APART + letters
    }

    /** The words of a [root] whose form the data does not say. */
    data class Formless(val root: String) : StudyWord {
        override val code get() = FORMLESS + APART + root
    }

    /** A word with neither a root nor a form, by the way it is written: «لَهُمْ». */
    data class Written(val text: String) : StudyWord {
        override val code get() = WRITTEN + APART + text
    }

    /**
     * One of the ways the Mushaf writes a [form]: the whole written word, by its [letters] with every mark taken off,
     * «ٱلصلوة» (design v10 C2).
     */
    data class Shape(val form: Form, val letters: String) : StudyWord {
        override val code get() = listOf(SHAPE, letters, form.name, form.root.orEmpty()).joinToString(APART)
    }

    /**
     * «الجوار» (design v10 C3): a [form] where it stands so to [by]: right after it, right before it, or in an ayah
     * with it. Its places are the form's own, and what it stands by is lit with it.
     */
    data class Beside(val form: Form, val side: WordSide, val by: Neighbour) : StudyWord {
        override val code get() =
            (listOf(BESIDE, side.code, form.name, form.root.orEmpty()) + by.code).joinToString(APART)
    }

    /**
     * Words in a row that two ayahs or more share (design v10 Q8b), known by where they first stand: [at] is that
     * place, in the words of ordinary spelling.
     */
    data class Run(val at: WordRange) : StudyWord {
        val words: Int get() = at.last - at.first + 1
        override val code get() = listOf(RUN, at.key.surah, at.key.ayah, at.first, at.last).joinToString(APART)
    }

    /** What an advanced search finds, kept in a study and walked as a word is (design v10 Q7c). */
    data class Search(val search: StudySearch) : StudyWord {
        override val code get() = SEARCH + APART + search.code
    }

    companion object {
        private const val APART = "/"
        private const val SHAPE = "shape"
        private const val SEARCH = "search"
        private const val BESIDE = "beside"
        private const val RUN = "run"
        private const val FORM = "form"
        private const val ROOT = "root"
        private const val FORMLESS = "formless"
        private const val WRITTEN = "written"

        /** The word [code] stands for; null when it is none. */
        fun of(code: String): StudyWord? {
            val kind = code.substringBefore(APART)
            // A search holds what a person typed, which may hold the sign that stands between the parts of the others.
            val parts = code.split(APART).drop(1)
            return when (kind) {
                SEARCH -> if (parts.isEmpty()) null else StudySearch.of(code.substringAfter(APART))?.let(::Search)
                BESIDE -> besideOf(parts)
                RUN -> runOf(parts)
                SHAPE -> if (parts.size == SHAPE_PARTS) shapeOf(parts) else null
                FORM -> if (parts.size == FORM_PARTS) formOf(parts) else null
                else -> parts.singleOrNull()?.takeIf { it.isNotEmpty() }?.let { plain(kind, it) }
            }
        }

        private fun plain(kind: String, named: String): StudyWord? = when (kind) {
            ROOT -> Root(named)
            FORMLESS -> Formless(named)
            WRITTEN -> Written(named)
            else -> null
        }

        /** A form by its name and its root, which may be none. */
        private fun formOf(parts: List<String>): Form? =
            parts[0].takeIf { it.isNotEmpty() }?.let { Form(it, parts[1].ifEmpty { null }) }

        /** A writing, then the form it is of. */
        private fun shapeOf(parts: List<String>): Shape? =
            formOf(parts.drop(1))?.takeIf { parts[0].isNotEmpty() }?.let { Shape(it, parts[0]) }

        /** The side, the form's name and its root, and the two or three parts that say what it stands by. */
        private fun besideOf(parts: List<String>): Beside? {
            if (parts.size <= SHAPE_PARTS) return null
            val side = WordSide.of(parts[0])
            val form = formOf(parts.subList(1, SHAPE_PARTS))
            val by = Neighbour.of(parts.drop(SHAPE_PARTS))
            return if (side == null || form == null || by == null) null else Beside(form, side, by)
        }

        private fun runOf(parts: List<String>): Run? {
            val numbers = parts.mapNotNull(String::toIntOrNull).filter { it > 0 }
            if (numbers.size != RUN_PARTS || parts.size != RUN_PARTS || numbers[2] > numbers[RUN_PARTS - 1]) return null
            return Run(WordRange(AyahKey(numbers[0], numbers[1]), numbers[2], numbers[RUN_PARTS - 1]))
        }

        private const val RUN_PARTS = 4
        private const val FORM_PARTS = 2
        private const val SHAPE_PARTS = 3
    }
}

/** Where a word stands to another («الجوار», design v10 C3): right before it, right after it, or in its ayah. */
enum class WordSide(val code: String) {
    Before("before"),
    After("after"),
    With("with"),
    ;

    companion object {
        fun of(code: String): WordSide? = entries.firstOrNull { it.code == code }
    }
}

/** What stands beside a word: another by its form, one with no form by how it is written, or the ayah's own edge. */
sealed interface Neighbour {
    /** The same as parts of a word's code ([StudyWord.code]). */
    val code: List<String>

    data class Word(val form: StudyWord.Form) : Neighbour {
        override val code get() = listOf(WORD, form.name, form.root.orEmpty())
    }

    /** The whole written word by its [letters], for one whose form the data does not say. */
    data class Letters(val letters: String) : Neighbour {
        override val code get() = listOf(LETTERS, letters)
    }

    /** «أول الآية» before a word, and «آخر الآية» after it: nothing of its ayah is there. */
    data object Edge : Neighbour {
        override val code get() = listOf(EDGE)
    }

    companion object {
        private const val WORD = "form"
        private const val LETTERS = "letters"
        private const val EDGE = "edge"

        internal fun of(parts: List<String>): Neighbour? {
            val named = parts.getOrNull(1).orEmpty()
            return when {
                parts == listOf(EDGE) -> Edge
                named.isEmpty() -> null
                parts.size == 2 && parts[0] == LETTERS -> Letters(named)
                parts.size > 2 && parts[0] == WORD -> Word(StudyWord.Form(named, parts[2].ifEmpty { null }))
                else -> null
            }
        }
    }
}

/** A row of «الجوار»: the [word] where it stands so, and how many places it has, or ayahs for [WordSide.With]. */
data class NeighbourCount(val word: StudyWord.Beside, val count: Int)

/** «الجوار» of a form: what is right before it, what is right after it, and the rooted words of its ayahs. */
data class Neighbours(
    val before: List<NeighbourCount>,
    val after: List<NeighbourCount>,
    val with: List<NeighbourCount>,
) {
    fun of(side: WordSide): List<NeighbourCount> = when (side) {
        WordSide.Before -> before
        WordSide.After -> after
        WordSide.With -> with
    }
}

/** Words in a row that [ayahs] ayahs share. */
data class SharedRun(val word: StudyWord.Run, val ayahs: Int)

/** An ayah that shares a run of words with another: how long the longest is, and where all that they share stands. */
data class SimilarAyah(val key: AyahKey, val longest: Int, val shared: List<WordRange>)

/** «المتشابهة» of an ayah: what it shares, where it stands in the ayah itself ([shared]), and the [ayahs] like it. */
data class SimilarAyahs(val shared: List<WordRange>, val ayahs: List<SimilarAyah>)

/** The root a word is of: of its form, or its own; null for none. */
val StudyWord.rootLetters: String?
    get() = when (this) {
        is StudyWord.Form -> root
        is StudyWord.Root -> letters
        is StudyWord.Formless -> root
        is StudyWord.Shape -> form.root
        is StudyWord.Beside -> form.root
        is StudyWord.Written, is StudyWord.Search, is StudyWord.Run -> null
    }

/**
 * Every place of a [word] in the Mushaf's order. A place is one printed word («موضع»): two in one ayah are two, and a
 * call printed joined to its word, «يَٰقَوْمِ», is one. Each is the content words it is written as, for its light.
 * [beside] is what else is lit with a place: the word it was asked for with (`StudyWord.Beside`). It is not counted.
 */
data class WordPlaces(
    val word: StudyWord,
    val places: List<WordRange>,
    val beside: Map<WordRange, List<WordRange>> = emptyMap(),
) {
    /** The ayahs that hold it, each once, with all that is lit there. */
    val ayahs: List<Pair<AyahKey, List<WordRange>>> by lazy {
        places.groupBy { it.key }.map { (key, here) -> key to here.flatMap(::lit).distinct().sortedBy { it.first } }
    }

    /** What is lit for one [place]: the place, and what stands beside it. */
    fun lit(place: WordRange): List<WordRange> = (beside[place].orEmpty() + place).sortedBy { it.first }

    /** The surahs that hold it, in the Mushaf's order, with how many places each has. */
    val surahs: List<Pair<Int, Int>> by lazy { places.groupingBy { it.key.surah }.eachCount().toList() }
}

/** One form of a root, with how many places it has. */
data class RootForm(val word: StudyWord, val places: Int)

/** A root form by form, the most frequent first, then by their letters: its [places] are its forms' together. */
data class RootForms(val root: String, val forms: List<RootForm>, val places: Int, val ayahs: Int)

/**
 * One way the Mushaf writes a word's own letters («صلوة»), with how many [places] it has, and the [wholes] it stands in
 * with what is attached to it («ٱلصلوة», «للصلوة»), the most frequent first.
 */
data class WrittenShape(val letters: String, val places: Int, val wholes: List<WholeShape>)

/** A whole written word, «ٱلصلوة», with how many [places] it has; [word] is what its chip opens. */
data class WholeShape(val word: StudyWord.Shape, val places: Int)

/**
 * A word of an ayah as «الكلمات» lists it: the printed word at [position] (1-based), its [root] and that root's
 * [places]; with no root, the places of its own form, or of its own writing. [word] is what its row opens.
 */
data class AyahWord(val position: Int, val word: StudyWord, val root: String?, val places: Int)
