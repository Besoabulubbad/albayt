package app.albayt.core.quran

import app.albayt.core.model.AyahKey
import app.albayt.core.model.WordRange

/**
 * A verse as ordinary text, outside the Mushaf page (ADR 0050): the Tanzil simple text exactly as shipped, shown
 * with its marks or with its marks hidden. It is used to draw, never to search: the search has its own forms
 * ([QuranText.searchForm]) and reads nothing here.
 */
object PlainVerse {

    /** The harakat, the tanwin, the shadda and the sukun. */
    private val vowelMarks = 'ً'..'ْ'

    /** The dagger alif. */
    private const val DAGGER_ALIF = 'ٰ'

    /** The Quranic annotation marks: the pause marks, and the signs of a hizb's quarter and of a sajda. */
    private val annotationMarks = 'ۖ'..'ۭ'

    /**
     * [text] with its marks hidden: the same characters in the same order, less the vowel marks, the dagger alif and
     * the Quranic annotation marks. No letter is removed or changed (a hamza's seat, the forms of alif, taa marbuta
     * and alif maqsura stay as written), no word is joined or split, and every space stays where it is. A test proves
     * this over all 6,236 verses.
     */
    fun withoutMarks(text: String): String = buildString(text.length) {
        for (c in text) if (!isHiddenMark(c)) append(c)
    }

    private fun isHiddenMark(c: Char): Boolean = c in vowelMarks || c == DAGGER_ALIF || c in annotationMarks

    /**
     * The ayah's text as it is shown, word by word, with what the search matched.
     *
     * The verse is every token of [tanzilText] in order, pause marks included, as the data holds it. Only the basmala
     * the file writes before a surah's first ayah is left out: it is not of that ayah. [basmala] is the first ayah's
     * words, as [QuranText.words] takes them.
     *
     * [ranges] count the ayah's words as the search counts them ([QuranText.words]: without the pause marks). They
     * are placed on the tokens shown, so the same words are lit whether the marks show or not.
     */
    fun of(key: AyahKey, tanzilText: String, basmala: List<String>, ranges: List<WordRange>): PlainVerse.Text {
        val tokens = tanzilText.split(' ').filter { it.isNotEmpty() }
        val isWord = tokens.map { token -> !token.all { it in annotationMarks } }
        val counted = QuranText.words(key, tanzilText, basmala).size
        // The words the search does not count are the basmala's, at the start.
        var skip = isWord.count { it } - counted
        val shown = mutableListOf<String>()
        val places = mutableListOf<Int>()
        tokens.forEachIndexed { i, token ->
            if (isWord[i] && skip > 0) {
                skip--
            } else {
                if (isWord[i]) places += shown.size
                shown += token
            }
        }
        val lit = ranges.flatMapTo(mutableSetOf()) { range ->
            require(range.last <= places.size) { "Range $range is outside $key's ${places.size} words" }
            (range.first - 1..<range.last).map { places[it] }
        }
        return Text(shown, lit)
    }

    /**
     * A verse's [words] in order, each as the data writes it, and those of them (0-based) the search matched
     * ([lit]). A pause mark that stands alone is a word of the list and is never lit.
     */
    data class Text(val words: List<String>, val lit: Set<Int>) {

        /**
         * The same verse with its marks hidden ([withoutMarks]): the words that still have letters, and the same
         * words lit. A pause mark that stood alone has nothing left to show.
         */
        fun withoutMarks(): Text {
            val bare = words.map(PlainVerse::withoutMarks)
            val kept = bare.indices.filter { bare[it].isNotEmpty() }
            return Text(kept.map { bare[it] }, lit.mapTo(mutableSetOf()) { kept.indexOf(it) })
        }
    }
}
