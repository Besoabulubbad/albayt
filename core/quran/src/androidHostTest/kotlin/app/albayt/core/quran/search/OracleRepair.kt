package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey

private typealias Links = Map<AyahKey, Map<Int, String>>

/**
 * The repair of slipped links (docs/specs/search-rules.md §1) written a second time from the raw files, so a fault in
 * the database build's own repair shows up as a disagreement. [lemmas] are «id|spelling|name». Which word is under the
 * name of another the build reads from the Mushaf's vowels and from a list; here the source's own [stems] say it.
 */
internal class OracleRepair(
    private val mushaf: Links,
    private val roots: Links,
    private val lemmas: Links,
    private val stems: Links,
) {

    private class Word(val key: AyahKey, val at: Int, val drawn: String, val root: String?, var lemma: String?)

    /** Every word's root, and of every word's lemma its spelling, and its name with its marks. */
    fun links(): Triple<Links, Links, Links> {
        val words = mushaf.flatMap { (key, drawings) ->
            // The last word of an ayah is its end marker.
            (0 until drawings.keys.max()).map { w ->
                val root = roots[key]?.get(w).takeIf { Triple(key.surah, key.ayah, w + 1) != EXTRA_ROOT }
                val lemma = lemmas[key]?.get(w).takeIf { Triple(key.surah, key.ayah, w + 1) !in READ_BY_HAND }
                Word(key, w, drawings.getValue(w), root, lemma)
            }
        }
        dropSlipped(words)
        fillGaps(words)
        words.forEach { it.lemma = renamed(it) }
        return Triple(
            collect(words) { it.root },
            collect(words) { word -> word.lemma?.let(::spelling) },
            collect(words) { word -> word.lemma?.substringAfterLast('|') },
        )
    }

    private fun dropSlipped(words: List<Word>) {
        val byLemma = words.filter { it.lemma != null }.groupBy { it.lemma }
        val slipped = byLemma.values.flatMap { of ->
            of.filter { word ->
                val mine = of.count { it.root == word.root }
                val others = of.filter { it.root != word.root }.groupBy { it.root }.values
                val another = others.maxOfOrNull { it.size } ?: 0
                val letters = letters(word.lemma?.let(::spelling).orEmpty())
                mine <= another && !(letters.length > 1 && letters(word.drawn).contains(letters))
            }
        }
        slipped.forEach { it.lemma = null }
    }

    private fun fillGaps(words: List<Word>) {
        val drawnAlike = words.groupBy { word -> word.drawn.filter { it != '۞' && it !in 'ۖ'..'ۭ' } to word.root }
        drawnAlike.values.forEach { same ->
            val answers = same.mapNotNull { it.lemma }.distinct()
            if (answers.size == 1) same.forEach { it.lemma = answers.single() }
        }
    }

    private fun renamed(word: Word): String? {
        val stem = stems[word.key]?.get(word.at).orEmpty().filter { it != 'ّ' }
        return when (word.lemma?.substringAfterLast('|')) {
            // «أَمَّن» has the stem of its first part.
            "مِن" -> if (stem.startsWith("مَ") || stem.startsWith("أَ")) "0|من|مَن" else word.lemma
            "إِنّ" -> if (stem.startsWith("أَن")) "0|ان|أَنّ" else word.lemma
            "لَم" -> if (OracleText.normalise(stem) == "لما") "0|لما|لَمَّا" else word.lemma
            else -> word.lemma
        }
    }

    private fun spelling(lemma: String) = lemma.split('|')[1]

    private fun letters(text: String) = OracleText.normalise(text).filter { it != 'ا' && !it.isWhitespace() }

    private fun collect(words: List<Word>, value: (Word) -> String?): Links = words.groupBy { it.key }
        .mapValues { (_, of) -> of.mapNotNull { word -> value(word)?.let { word.at to it } }.toMap() }

    private companion object {
        val EXTRA_ROOT = Triple(2, 282, 116)
        val READ_BY_HAND = setOf(
            Triple(4, 162, 19),
            Triple(5, 5, 10),
            Triple(5, 5, 13),
            Triple(6, 56, 19),
            Triple(28, 79, 12),
            Triple(59, 9, 28),
            Triple(60, 10, 24),
            Triple(64, 16, 13),
        )
    }
}
