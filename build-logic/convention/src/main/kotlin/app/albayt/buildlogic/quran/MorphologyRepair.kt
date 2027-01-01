package app.albayt.buildlogic.quran

/**
 * Repairs the links QUL's morphology has on the wrong word (docs/specs/search-rules.md §1): the source is checked
 * against itself, a slipped link is dropped, and a gap is filled only where the same written word has one answer
 * everywhere else. Without it, «كبر» in every form also brought every «كان».
 */
internal class MorphologyRepair(
    private val morphology: Morphology,
    /** Every word of the Quran as drawn, by `surah:ayah:word`, without the ayah-end markers. */
    private val drawn: Map<String, String>,
) {
    fun repaired(): Morphology {
        val roots = morphology.wordRoot - EXTRA_ROOT
        val lemmas = parted(filled(kept(morphology.wordLemma - MISPLACED_LEMMAS, roots), roots))
        return with(morphology) { Morphology(this.roots, this.lemmas + (who to WHO), stems, roots, lemmas, wordStem) }
    }

    /** The source has no lemma «مَن»: it is given one, after all of the source's own. */
    private val who = morphology.lemmas.keys.max() + 1

    /**
     * Each word under its own name: the source has «مَن» under «مِن», and a few words under one that is read otherwise.
     * The Mushaf writes the vowel, so the word itself says which it is.
     */
    private fun parted(links: Map<String, Int>): Map<String, Int> = links.mapValues { (location, lemma) ->
        ANOTHER_NAME[location] ?: if (lemma == FROM && saysWho(drawn.getValue(location))) who else lemma
    }

    /** «مَن», «أَفَمَن», «أَمَّن»: the first meem has a fatha. In «مِن» and «مِمَّن» it has a kasra. */
    private fun saysWho(word: String): Boolean = 'َ' in word.substringAfter('م').takeWhile { !it.isLetter() }

    /** The links whose word has the lemma's main root, or is written with the lemma's letters. */
    private fun kept(links: Map<String, Int>, roots: Map<String, Int>): Map<String, Int> {
        val mainRoot = links.entries.groupBy({ it.value }, { roots[it.key] }).mapValues { (_, own) ->
            val counts = own.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
            Main(counts.first().key).takeIf { counts.size == 1 || counts[0].value > counts[1].value }
        }
        return links.filter { (location, lemma) ->
            mainRoot.getValue(lemma)?.let { it.root == roots[location] } == true || isWritten(lemma, location)
        }
    }

    /** A lemma's main root; null means its words have none. */
    private class Main(val root: Int?)

    private fun isWritten(lemma: Int, location: String): Boolean {
        val letters = consonants(morphology.lemmas.getValue(lemma).second)
        return letters.length >= MIN_LETTERS && letters in consonants(drawn.getValue(location))
    }

    private fun consonants(text: String) = SharedPhrases.searchForm(text).filterNot { it == 'ا' || it.isWhitespace() }

    private fun filled(links: Map<String, Int>, roots: Map<String, Int>): Map<String, Int> {
        fun writing(location: String) = drawn.getValue(location).filterNot { it in PAUSE_MARKS || it == RUB } to
            roots[location]
        val known = links.entries.groupBy({ writing(it.key) }, { it.value }).mapValues { it.value.toSet().singleOrNull() }
        val found = drawn.keys.filter { it !in links }.mapNotNull { at -> known[writing(at)]?.let { at to it } }
        return links + found
    }

    companion object {
        /** «وَإِن تَفْعَلُوا۟»: the word before the verb has the verb's root too. */
        private const val EXTRA_ROOT = "2:282:116"

        /** Lemma links read by hand as another word's: nothing in the source contradicts them. */
        private val MISPLACED_LEMMAS = setOf(
            "4:162:19", "5:5:10", "5:5:13", "6:56:19", "28:79:12", "59:9:28", "60:10:24", "64:16:13",
        )

        /** «مِن» in the source, which has «مَن» under it too. */
        private const val FROM = 477
        private val WHO = "مَن" to "من"

        /** «أَنَّمَآ» under «إِنّ», and «لَمَّا» under «لَم»: read by hand, each with the lemma it is a word of. */
        private val ANOTHER_NAME = mapOf(
            4028 to listOf("8:28:2", "11:14:5", "13:19:3", "18:110:8", "21:108:5", "38:70:5", "41:6:8"),
            2986 to listOf("3:142:6", "9:16:5", "10:39:7", "38:8:13", "49:14:10", "62:3:3", "80:23:2"),
        ).flatMap { (lemma, places) -> places.map { it to lemma } }.toMap()
        private const val MIN_LETTERS = 2
        private const val RUB = '۞'
        private val PAUSE_MARKS = 'ۖ'..'ۭ'
    }
}
