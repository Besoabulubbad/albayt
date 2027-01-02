package app.albayt.core.quran

/** Smart search over a [SearchVocabulary]: the ladder (search-rules §3–§5), and [manual] beside it. */
internal class SmartSearchEngine(val vocabulary: SearchVocabulary) {

    private val sets = AyahSets(vocabulary.ayahs)
    private val own = ManualSearchEngine(vocabulary, sets)

    fun manual(query: ManualQuery): ManualResult = own.manual(query)

    /**
     * [typing]: the last word is still being typed, so it also matches as the start of a word (search-rules §5).
     * Without [everyCount], the forms and roots are looked up only when the words themselves find nothing: the same
     * answer, sooner. With [at], the ayahs are that step's, whichever step found something first.
     */
    @Suppress("LongParameterList") // the question as a person asks it
    fun smart(
        text: String,
        scope: SearchScope,
        typing: Boolean = false,
        everyCount: Boolean = true,
        at: SearchStep? = null,
    ): SmartResult {
        val trimmed = text.trim()
        val quoted = trimmed.length > 1 &&
            QUOTES.any { (open, close) -> trimmed.startsWith(open) && trimmed.endsWith(close) }
        val inner = if (quoted) trimmed.substring(1, trimmed.length - 1) else trimmed
        val query = QueryWords.of(inner)
        val words = query.words
        if (words.sumOf { it.length } < QueryWords.MIN_LETTERS) return SmartResult.NOTHING.copy(quoted = quoted)
        val found = LinkedHashMap<SearchStep, Map<Int, Set<Int>>>()
        val whole = sets.inScope(sets.adjacent(words.map(vocabulary::asWritten)), scope)
        found[SearchStep.AsWritten] = if (whole.isEmpty() && !quoted) lastBegun(words, scope) else whole
        val corrections = when {
            quoted -> emptyMap()
            else -> Ladder(words, scope, typing, finished = whole.isNotEmpty()).climb(everyCount, found)
        }
        // The words alone are a narrower reading of the words with what is attached to them, which are what is shown.
        val step = at ?: found.keys.firstOrNull {
            (quoted || it != SearchStep.AsWritten) && found.getValue(it).isNotEmpty()
        }
        val chosen = step?.let(found::get).orEmpty()
        return SmartResult(
            step = step,
            ayahs = sets.matches(chosen),
            counts = found.mapValues { it.value.size },
            places = if (words.size == 1 && step != null) sets.places(chosen) else null,
            quoted = quoted,
            droppedWords = query.dropped,
            corrections = corrections,
        )
    }

    /**
     * The words as typed where no ayah has them in a row: the last of several is read as the start of a word.
     * «الرجال شه» is «الرجال شهوة» not yet finished, also when a person stops there.
     */
    private fun lastBegun(words: List<String>, scope: SearchScope): Map<Int, Set<Int>> {
        if (words.size == 1) return emptyMap()
        val first = words.dropLast(1).map(vocabulary::asWritten)
        return sets.inScope(sets.adjacent(first + listOf(vocabulary.begun(words.last()))), scope)
    }

    /**
     * The steps, for [words] of which the last is still being typed when [partial]; [finished] when an ayah has them
     * in a row as they were typed.
     */
    private inner class Ladder(
        private val words: List<String>,
        private val scope: SearchScope,
        private val partial: Boolean,
        private val finished: Boolean,
    ) {
        private val last = words.lastIndex
        private val affixed = words.map(vocabulary::withAffixes)
        private val w2 = words.mapIndexed { i, w ->
            val exact = affixed[i]
            when {
                !partial || i != last -> exact
                // One letter after other words is a word just begun; alone it is the letter itself (§4).
                w.length == 1 && last > 0 -> exact + vocabulary.begun(w)
                else -> exact + vocabulary.startingWith(w)
            }
        }
        private val w3 by lazy { w2.mapIndexed { i, set -> vocabulary.allForms(words[i], set) } }
        private val w4 by lazy { w3.map(vocabulary::widenRoot) }

        /** Every step into [found]; returns the corrected words (empty unless the last step ran). */
        fun climb(everyCount: Boolean, found: MutableMap<SearchStep, Map<Int, Set<Int>>>): Map<String, List<String>> {
            found[SearchStep.Attached] = if (last == 0) oneAttached() else rowAttached()
            if (last > 0) apart(found)
            if (!everyCount && found.values.any { it.isNotEmpty() }) return emptyMap()
            found[SearchStep.AllForms] = sets.inScope(sets.together(w3, all = true), scope)
            found[SearchStep.Root] = sets.inScope(sets.together(w4, all = true), scope)
            if (found.values.any { it.isNotEmpty() }) return emptyMap()
            val corrections = words.indices.associate { i -> words[i] to spellings(i) }.filterValues { it.isNotEmpty() }
            nearSpelling(words, w2, corrections)?.let { found[SearchStep.NearSpelling] = sets.inScope(it, scope) }
            return corrections
        }

        /** One word with what is attached to it; a word begun only while it is typed, and where no ayah has it. */
        private fun oneAttached(): Map<Int, Set<Int>> {
            val whole = sets.inScope(sets.adjacent(affixed), scope)
            val word = words.single()
            // A letter by itself is that letter, never a word begun (§4).
            if (whole.isNotEmpty() || !partial || word.length == 1) return whole
            return sets.inScope(sets.adjacent(listOf(w2.single() + vocabulary.begun(word))), scope)
        }

        /** Several words in a row, each with what is attached to it. */
        private fun rowAttached(): Map<Int, Set<Int>> {
            val end = words.last()
            val begun = if (finished) emptySet() else vocabulary.begun(end) + vocabulary.startingWith(end)
            return sets.inScope(sets.adjacent(affixed.dropLast(1) + listOf(affixed[last] + begun)), scope)
        }

        /** Several words apart in an ayah, and the nearest phrase where none has them in a row. */
        private fun apart(found: MutableMap<SearchStep, Map<Int, Set<Int>>>) {
            val nearest = if (found.values.all { it.isEmpty() }) nearest() else null
            if (nearest?.isThePhrase == true) found[SearchStep.Nearest] = nearest.ayahs
            val together = sets.inScope(sets.together(w2, all = true), scope)
            found[SearchStep.AllWords] = together
            // Farther than a form away, it follows the words together, and only where it has an ayah they have not.
            if (nearest?.isThePhrase == false && !together.keys.containsAll(nearest.ayahs.keys)) {
                found[SearchStep.Nearest] = nearest.ayahs
            }
        }

        /** The nearest spellings of a word the Quran has nowhere; none for the word still being typed. */
        private fun spellings(i: Int): List<String> =
            if (w4[i].isEmpty() && !(partial && i == last)) vocabulary.nearSpellings(words[i]) else emptyList()

        private fun nearest(): NearestPhrase.Found? {
            val same = w2.mapIndexed { i, set ->
                // One letter at the end is a word begun.
                if (i == last && words[i].length == 1) set + vocabulary.begun(words[i]) else set
            }
            val kin = words.indices.map { i ->
                val spellings = if (same[i].isEmpty()) spellings(i) else emptyList()
                if (spellings.isEmpty()) w3[i] else spellings.flatMapTo(LinkedHashSet(), vocabulary::withAffixes)
            }
            return NearestPhrase(vocabulary.ayahs, same, kin).find { vocabulary.ayahs[it].isIn(scope) }
        }
    }

    /**
     * Step 5 (search-rules §5): each corrected word read as any of its candidates, the others as at step 2. Only words
     * the Quran has nowhere are corrected, never the word still being typed; null when no word could be corrected.
     */
    private fun nearSpelling(
        words: List<String>,
        w2: List<Set<Long>>,
        corrections: Map<String, List<String>>,
    ): Map<Int, Set<Int>>? {
        if (corrections.isEmpty()) return null
        val corrected = words.mapIndexed { i, w -> corrections[w]?.flatMap(vocabulary::withAffixes)?.toSet() ?: w2[i] }
        return sets.together(corrected, all = true)
    }

    private companion object {
        val QUOTES = listOf('«' to '»', '"' to '"', '“' to '”')
    }
}
