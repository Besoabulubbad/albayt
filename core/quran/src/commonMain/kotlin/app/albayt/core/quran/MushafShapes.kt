package app.albayt.core.quran

import app.albayt.core.model.StudyWord

/**
 * Every printed word by how the Mushaf writes it (search-rules §11): its whole shape, the shape of its own letters, and
 * where a typed word is written so («كما رُسمت في المصحف»). Made once, for the study of a word and for its search.
 */
internal class MushafShapes(private val ayahs: List<IndexedAyah>) {

    private val wholes: List<List<String>>

    /** By the letters a typed word may mean, then by the shape itself: the printed words written so. */
    private val places = HashMap<String, MutableMap<String, Places>>()

    /** What a printed word is studied as, and its whole shape, to the shape of its own letters. */
    private val cores = HashMap<Pair<StudyWord, String>, String>()

    init {
        // The same words come again and again: each is read once.
        val read = HashMap<String, String>()
        val counted = HashMap<Pair<StudyWord, String>, MutableMap<String, Int>>()
        wholes = ayahs.mapIndexed { a, ayah ->
            ayah.mushafTexts.mapIndexed { m, text ->
                val whole = read.getOrPut(text) { WrittenShapes.whole(text) }
                places.getOrPut(WrittenShapes.loose(whole), ::mutableMapOf).getOrPut(whole, ::Places)
                    .add(SearchVocabulary.place(a, m))
                val core = WrittenShapes.core(whole, ayah.stems[m])
                val own = counted.getOrPut(ayah.studyWord(m) to whole, ::mutableMapOf)
                own[core] = (own[core] ?: 0) + 1
                whole
            }
        }
        // The data cuts some words in two ways, «ألا» as a word and as «أ» before «لا». One written word of one form
        // is one shape: as most of its places are cut, and the longer where they are even.
        counted.forEach { (word, cuts) ->
            cores[word] = cuts.entries
                .maxWith(compareBy({ it.value }, { it.key.length }, { it.key })).key
        }
    }

    fun whole(a: Int, m: Int): String = wholes[a][m]

    fun core(a: Int, m: Int): String = cores.getValue(ayahs[a].studyWord(m) to wholes[a][m])

    /** The printed words that [typed] is, letter by letter, with nothing but attached letters in front of it (W1). */
    fun places(typed: String): Set<Long> {
        val word = WrittenShapes.whole(typed)
        val found = LinkedHashSet<Long>()
        if (word.isEmpty()) return found
        fun add(front: String, own: String) = places[WrittenShapes.loose(front + own)]
            ?.forEach { (whole, its) -> if (WrittenShapes.ends(own, whole)) its.addTo(found) }
        if (word.length == 1) {
            add("", word)
            return found
        }
        val hasArticle = word.length > 2 && word[0] in "اٱ" && word[1] == 'ل'
        SearchVocabulary.PREFIXES.forEach { front ->
            add(front, word)
            // ل before the article is written لل.
            if (front.endsWith('ل') && hasArticle) add(front, word.drop(1))
        }
        return found
    }
}
