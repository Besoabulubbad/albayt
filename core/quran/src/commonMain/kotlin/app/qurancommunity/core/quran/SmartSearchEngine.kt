package app.qurancommunity.core.quran

/** Smart search over a [SearchVocabulary]: the ladder (search-rules §3–§5), and [manual] beside it. */
internal class SmartSearchEngine(private val vocabulary: SearchVocabulary) {

    private val sets = AyahSets(vocabulary.ayahs)
    private val own = ManualSearchEngine(vocabulary, sets)

    fun manual(query: ManualQuery): ManualResult = own.manual(query)

    /**
     * [typing]: the last word is still being typed, so it also matches as the start of a word (search-rules §5).
     * Without [everyCount], the forms and roots are looked up only when the words themselves find nothing: the same
     * answer, sooner.
     */
    fun smart(text: String, scope: SearchScope, typing: Boolean = false, everyCount: Boolean = true): SmartResult {
        val trimmed = text.trim()
        val quoted = trimmed.length > 1 &&
            QUOTES.any { (open, close) -> trimmed.startsWith(open) && trimmed.endsWith(close) }
        val inner = if (quoted) trimmed.substring(1, trimmed.length - 1) else trimmed
        val query = QueryWords.of(inner)
        val words = query.words
        if (words.sumOf { it.length } < QueryWords.MIN_LETTERS) return SmartResult.NOTHING.copy(quoted = quoted)
        val found = LinkedHashMap<SearchStep, Map<Int, Set<Int>>>()
        found[SearchStep.AsWritten] = sets.inScope(sets.adjacent(words.map(vocabulary::asWritten)), scope)
        val corrections = if (quoted) emptyMap() else widen(words, scope, partial = typing, everyCount, found)
        val step = found.keys.firstOrNull { found.getValue(it).isNotEmpty() }
        val chosen = step?.let(found::getValue).orEmpty()
        return SmartResult(
            step = step,
            ayahs = sets.matches(chosen),
            counts = found.mapValues { it.value.size },
            places = if (words.size == 1 && step != null) chosen.values.sumOf { it.size } else null,
            quoted = quoted,
            droppedWords = query.dropped,
            corrections = corrections,
        )
    }

    /** Steps 2–5 into [found]; returns step 5's corrections (empty unless it ran). */
    private fun widen(
        words: List<String>,
        scope: SearchScope,
        partial: Boolean,
        everyCount: Boolean,
        found: MutableMap<SearchStep, Map<Int, Set<Int>>>,
    ): Map<String, List<String>> {
        val w2 = words.mapIndexed { i, w ->
            val exact = vocabulary.withAffixes(w)
            if (partial && i == words.lastIndex) exact + vocabulary.startingWith(w) else exact
        }
        found[SearchStep.AllWords] = sets.inScope(sets.together(w2, all = true), scope)
        if (!everyCount && found.values.any { it.isNotEmpty() }) return emptyMap()
        val w3 = w2.mapIndexed { i, set -> vocabulary.allForms(words[i], set) }
        val w4 = w3.map(vocabulary::widenRoot)
        found[SearchStep.AllForms] = sets.inScope(sets.together(w3, all = true), scope)
        found[SearchStep.Root] = sets.inScope(sets.together(w4, all = true), scope)
        if (found.values.any { it.isNotEmpty() }) return emptyMap()
        val fixable = words.indices.filter { i -> w4[i].isEmpty() && !(partial && i == words.lastIndex) }
        val corrections = fixable.associate { i -> words[i] to vocabulary.nearSpellings(words[i]) }
            .filterValues { it.isNotEmpty() }
        nearSpelling(words, w2, corrections)?.let { found[SearchStep.NearSpelling] = sets.inScope(it, scope) }
        return corrections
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
