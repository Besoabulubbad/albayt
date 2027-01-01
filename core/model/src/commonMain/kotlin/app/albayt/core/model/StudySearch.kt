package app.albayt.core.model

/** «بأي صورة» (docs/specs/search-rules.md §11): the five ways a typed word is taken, each word by its own. */
enum class WordWay(internal val code: String) {
    /** «كما كتبتها»: the word, with what is attached in front of it. */
    AsTyped("typed"),

    /** «بتشكيلها»: the marks that were typed are asked for. */
    Marked("marked"),

    /** «كما رُسمت في المصحف»: the word's letters as the Mushaf writes them. */
    AsDrawn("drawn"),

    /** «كل صيغها». */
    AllForms("forms"),

    /** «الجذر كله». */
    Root("root"),
}

/** «صلتها بالأولى»: how an added word stands to the first one. */
enum class WordTie(internal val code: String) {
    SameAyah("same"),
    RightAfter("after"),
    Near("near"),
    NextAyah("next"),
    Either("either"),
}

/** «موضعها في الآية»: where in its ayah the first word is asked to stand. */
enum class WordStanding(internal val code: String) { Anywhere("any"), First("first"), Last("last") }

/** «أين»: what of the Quran is searched. */
sealed interface SearchArea {
    data object WholeQuran : SearchArea

    /** One surah or several, by their numbers. */
    data class Surahs(val numbers: Set<Int>) : SearchArea
    data class Juz(val number: Int) : SearchArea
    data class Hizb(val number: Int) : SearchArea
    data class Ayahs(val from: AyahKey, val to: AyahKey) : SearchArea
}

/** A word as it is asked for: its [text], which may be several words in a row, and the [way] it is taken. */
data class SoughtWord(val text: String, val way: WordWay = WordWay.AllForms) {
    val isBlank: Boolean get() = text.isBlank()
}

/** «كلمة أخرى»: a [word] and how it stands to the first. */
data class AddedWord(val word: SoughtWord, val tie: WordTie = WordTie.SameAyah)

/** «بحث متقدم» (design v10 Q7): every condition of one search. */
data class StudySearch(
    val first: SoughtWord,
    val added: List<AddedWord> = emptyList(),
    val area: SearchArea = SearchArea.WholeQuran,
    val standing: WordStanding = WordStanding.Anywhere,
    val without: SoughtWord? = null,
) {
    /** One line of text that holds the search, for the app's history and for a study; read back by [of]. */
    val code: String
        get() = listOf(
            first.code,
            added.joinToString(ITEM) { it.tie.code + FIELD + it.word.code },
            area.code,
            standing.code,
            without?.code.orEmpty(),
        ).joinToString(PART)

    /** The search without the rows that were left empty, its words without the spaces around them. */
    val tidy: StudySearch
        get() = copy(
            first = first.tidy,
            added = added.filterNot { it.word.isBlank }.map { it.copy(word = it.word.tidy) },
            without = without?.tidy?.takeUnless { it.isBlank },
        )

    companion object {
        /** As many words as one search takes, the first with them («كلمة أخرى ، حتى عشر»). */
        const val MOST_WORDS = 10

        // Signs that no keyboard types, so that no word can hold one.
        private const val PART = "\u001D"
        private const val ITEM = "\u001E"
        private const val FIELD = "\u001F"
        private val SIGNS = PART.single()..FIELD.single()
        private const val PARTS = 5
        private const val WHOLE = "quran"
        private const val SURAHS = "surahs"
        private const val JUZ = "juz"
        private const val HIZB = "hizb"
        private const val AYAHS = "ayahs"

        private val SoughtWord.tidy get() = copy(text = text.trim())
        private val SoughtWord.code get() = way.code + FIELD + text.filterNot { it in SIGNS }

        private val SearchArea.code: String
            get() = when (this) {
                SearchArea.WholeQuran -> WHOLE
                is SearchArea.Surahs -> SURAHS + FIELD + numbers.sorted().joinToString(",")
                is SearchArea.Juz -> JUZ + FIELD + number
                is SearchArea.Hizb -> HIZB + FIELD + number
                is SearchArea.Ayahs -> listOf(AYAHS, from.surah, from.ayah, to.surah, to.ayah).joinToString(FIELD)
            }

        /** The search [code] holds; null when it holds none. */
        fun of(code: String): StudySearch? {
            val parts = code.split(PART)
            if (parts.size != PARTS) return null
            val (first, added, area) = parts
            val (standing, without) = parts.takeLast(2)
            return read {
                StudySearch(
                    first = word(first.split(FIELD)),
                    added = if (added.isEmpty()) emptyList() else added.split(ITEM).map(::addedWord),
                    area = areaOf(area.split(FIELD)),
                    standing = WordStanding.entries.first { it.code == standing },
                    without = if (without.isEmpty()) null else word(without.split(FIELD)),
                )
            }
        }

        private fun addedWord(code: String): AddedWord {
            val fields = code.split(FIELD)
            return AddedWord(word(fields.drop(1)), WordTie.entries.first { it.code == fields[0] })
        }

        private fun word(fields: List<String>): SoughtWord {
            val (way, text) = fields
            return SoughtWord(text, WordWay.entries.first { it.code == way })
        }

        private fun areaOf(fields: List<String>): SearchArea {
            val numbers = fields.drop(1).flatMap { it.split(',') }.map(String::toInt)
            return when (fields[0]) {
                SURAHS -> SearchArea.Surahs(numbers.toSet())
                JUZ -> SearchArea.Juz(numbers.single())
                HIZB -> SearchArea.Hizb(numbers.single())
                AYAHS -> numbers.chunked(2) { (surah, ayah) -> AyahKey(surah, ayah) }
                    .let { (from, to) -> SearchArea.Ayahs(from, to) }
                else -> SearchArea.WholeQuran
            }
        }

        /** A line that was not written by [code] is no search. */
        private fun read(search: () -> StudySearch): StudySearch? = try {
            search()
        } catch (_: NoSuchElementException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
