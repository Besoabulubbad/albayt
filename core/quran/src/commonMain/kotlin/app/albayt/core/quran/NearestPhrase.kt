package app.albayt.core.quran

/**
 * «أقرب عبارة» (docs/specs/search-rules.md §5): how far a typed phrase is from the words of an ayah, read in order. A
 * word that is there costs nothing, one there in another form half a word, and a word wrong, missing or extra a whole
 * one. Costs are counted in halves. The ayahs nearest to the phrase are the result, when they are near enough.
 *
 * [same] holds, per typed word, its places as typed; [kin] its places in another form, or by a near spelling.
 */
internal class NearestPhrase(
    private val ayahs: List<IndexedAyah>,
    private val same: List<Set<Long>>,
    private val kin: List<Set<Long>>,
) {
    private val typed = same.size

    /** The most a phrase of this many words may differ, in halves. */
    private val limit = when {
        typed < FEW_WORDS -> HALF
        typed < MANY_WORDS -> WORD
        else -> 2 * WORD
    }

    /** The ayahs at the least [cost] (in halves), each with the words lit: those of every best reading of it. */
    class Found(val cost: Int, val ayahs: Map<Int, Set<Int>>) {
        /** The phrase itself, with one word in another form at most. */
        val isThePhrase: Boolean get() = cost <= HALF
    }

    fun find(inScope: (Int) -> Boolean): Found? {
        var least = limit
        val found = LinkedHashMap<Int, Reading>()
        candidates().filterKeys(inScope).forEach { (ayah, costs) ->
            val reading = Reading(costs)
            if (reading.cost > least) return@forEach
            if (reading.cost < least) found.clear()
            least = reading.cost
            found[ayah] = reading
        }
        return if (found.isEmpty()) null else Found(least, found.mapValues { it.value.lit() })
    }

    /** The ayahs that hold enough of the typed words to be near, each with what every word of it costs. */
    private fun candidates(): Map<Int, Array<IntArray>> {
        val held = IntArray(ayahs.size)
        for (i in 0 until typed) {
            val bit = 1 shl i
            same[i].forEach { place -> SearchVocabulary.ayahOf(place).let { held[it] = held[it] or bit } }
            kin[i].forEach { place -> SearchVocabulary.ayahOf(place).let { held[it] = held[it] or bit } }
        }
        val needed = typed - limit / WORD
        val costs = HashMap<Int, Array<IntArray>>()
        held.forEachIndexed { a, words ->
            if (words.countOneBits() >= needed) {
                costs[a] = Array(typed) { IntArray(ayahs[a].tokens.size) { WORD } }
            }
        }
        for (i in 0 until typed) {
            kin[i].forEach { place ->
                costs[SearchVocabulary.ayahOf(place)]?.let { it[i][SearchVocabulary.wordOf(place)] = HALF }
            }
            same[i].forEach { place ->
                costs[SearchVocabulary.ayahOf(place)]?.let { it[i][SearchVocabulary.wordOf(place)] = 0 }
            }
        }
        return costs
    }

    /** One ayah read against the phrase, which may begin and end at any word of it. */
    private class Reading(private val costs: Array<IntArray>) {
        private val typed = costs.size
        private val words = costs.first().size

        /** The least cost of the first i typed words read up to the ayah's j-th word. */
        private val before = Array(typed + 1) { i -> IntArray(words + 1) { if (i == 0) 0 else i * WORD } }

        init {
            for (i in 1..typed) for (j in 1..words) {
                before[i][j] = minOf(
                    before[i - 1][j - 1] + costs[i - 1][j - 1],
                    before[i - 1][j] + WORD,
                    before[i][j - 1] + WORD,
                )
            }
        }

        val cost: Int = before[typed].min()

        /** The words that stand for a typed word in any reading of the least cost. */
        fun lit(): Set<Int> {
            val after = Array(typed + 1) { i -> IntArray(words + 1) { (typed - i) * WORD } }
            val lit = mutableSetOf<Int>()
            for (i in typed - 1 downTo 0) for (j in words - 1 downTo 0) {
                after[i][j] = minOf(after[i + 1][j + 1] + costs[i][j], after[i + 1][j] + WORD, after[i][j + 1] + WORD)
                val whole = before[i][j] + costs[i][j] + after[i + 1][j + 1]
                if (costs[i][j] < WORD && whole == cost) lit += j
            }
            return lit
        }
    }

    private companion object {
        const val HALF = 1
        const val WORD = 2
        const val FEW_WORDS = 3
        const val MANY_WORDS = 5
    }
}
