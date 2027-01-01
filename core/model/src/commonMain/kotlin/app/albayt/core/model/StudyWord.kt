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

    companion object {
        private const val APART = "/"
        private const val FORM = "form"
        private const val ROOT = "root"
        private const val FORMLESS = "formless"
        private const val WRITTEN = "written"

        /** The word [code] stands for; null when it is none. */
        fun of(code: String): StudyWord? {
            val parts = code.split(APART)
            val named = parts.getOrNull(1)?.takeIf { it.isNotEmpty() }
            return when {
                named == null -> null
                parts[0] == FORM && parts.size == FORM_PARTS -> Form(named, parts[2].ifEmpty { null })
                parts.size != 2 -> null
                else -> when (parts[0]) {
                    ROOT -> Root(named)
                    FORMLESS -> Formless(named)
                    WRITTEN -> Written(named)
                    else -> null
                }
            }
        }

        private const val FORM_PARTS = 3
    }
}

/** The root a word is of: of its form, or its own; null for none. */
val StudyWord.rootLetters: String?
    get() = when (this) {
        is StudyWord.Form -> root
        is StudyWord.Root -> letters
        is StudyWord.Formless -> root
        is StudyWord.Written -> null
    }

/**
 * Every place of a [word] in the Mushaf's order. A place is one printed word («موضع»): two in one ayah are two, and a
 * call printed joined to its word, «يَٰقَوْمِ», is one. Each is the content words it is written as, for its light.
 */
data class WordPlaces(val word: StudyWord, val places: List<WordRange>) {
    /** The ayahs that hold it, each once, with its places there. */
    val ayahs: List<Pair<AyahKey, List<WordRange>>> by lazy { places.groupBy { it.key }.toList() }

    /** The surahs that hold it, in the Mushaf's order, with how many places each has. */
    val surahs: List<Pair<Int, Int>> by lazy { places.groupingBy { it.key.surah }.eachCount().toList() }
}

/** One form of a root, with how many places it has. */
data class RootForm(val word: StudyWord, val places: Int)

/** A root form by form, the most frequent first, then by their letters: its [places] are its forms' together. */
data class RootForms(val root: String, val forms: List<RootForm>, val places: Int, val ayahs: Int)

/**
 * A word of an ayah as «الكلمات» lists it: the printed word at [position] (1-based), its [root] and that root's
 * [places]; with no root, the places of its own form, or of its own writing. [word] is what its row opens.
 */
data class AyahWord(val position: Int, val word: StudyWord, val root: String?, val places: Int)
