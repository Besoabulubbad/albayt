package app.albayt.core.quran

import app.albayt.core.model.WordWay

/** «بحث متقدم» (search-rules §6): exactly what the reader chose, with nothing widened. */
internal class ManualSearchEngine(private val vocabulary: SearchVocabulary, private val sets: AyahSets) {

    fun manual(query: ManualQuery): ManualResult {
        val typed = words(query.text, query)
        if (typed.words.isEmpty()) return ManualResult(emptyList(), null, typed.dropped)
        var asked = typed.words.map { matching(it, query, phrase = query.words == WordsMatch.Phrase) }
        var found = found(asked, query)
        if (found.isEmpty() && query.typing) {
            asked = asked.dropLast(1) + unfinished(typed.words.last(), query)
            found = found(asked, query)
        }
        return ManualResult(
            ayahs = sets.matches(found),
            places = if (typed.words.size == 1) sets.places(found) else null,
            droppedWords = typed.dropped,
            roots = asked.flatMap { it.roots }.distinct(),
            corrections = if (found.isEmpty() && !query.typing) corrections(typed.words, query) else emptyMap(),
        )
    }

    /** The places of each word of a phrase, by one of the ways a word is taken, and the words past the limit. */
    class InARow(val places: List<Set<Long>>, val dropped: List<String>)

    /** [text] as the study's search takes it (§11): one word, or several that stand in a row. */
    fun inARow(text: String, way: WordWay): InARow {
        val typed = words(
            text,
            ManualQuery(text, forms = if (way == WordWay.Root) WordForms.Root else WordForms.AsTyped),
        )
        return InARow(typed.words.map { places(it, way) }, typed.dropped)
    }

    private fun places(word: Typed, way: WordWay): Set<Long> = when (way) {
        WordWay.Marked -> vocabulary.exact(word.raw)
        WordWay.AllForms -> forms(word)
        WordWay.Root -> ofRoots(vocabulary.typedRoots(word.asRoot))?.places ?: vocabulary.widenRoot(forms(word))
        else -> own(word, vocabulary.asWritten(word.form))
    }

    private fun forms(word: Typed) =
        vocabulary.allForms(word.form, own(word, vocabulary.withAffixes(word.form)))

    /**
     * Whoever studies «الزكاة» does not mean «زكاها»: a typed ة is a ة, or the ت the Mushaf writes for some, and not
     * the ه that the simple search takes it for. Where no word is written so, it is taken for both.
     */
    private fun own(word: Typed, found: Set<Long>): Set<Long> = when {
        !word.endsWithTaa -> found
        else -> found.filterTo(LinkedHashSet()) { place ->
            val token = vocabulary.ayahs[SearchVocabulary.ayahOf(place)].tokens[SearchVocabulary.wordOf(place)]
            QuranText.skeleton(token).last() in TAA
        }.ifEmpty { found }
    }

    private fun found(asked: List<Matching>, query: ManualQuery): Map<Int, Set<Int>> {
        val places = asked.map { it.places }
        val found = when (query.words) {
            WordsMatch.Phrase -> sets.adjacent(places)
            WordsMatch.All -> sets.together(places, all = true)
            WordsMatch.Any -> sets.together(places, all = false)
        }
        if (query.exclude.isBlank()) return sets.inScope(found, query.scope)
        val excluded = words(query.exclude, query).words
            .flatMapTo(HashSet()) { word -> matching(word, query, phrase = false).places.map(SearchVocabulary::ayahOf) }
        return sets.inScope(found.filterKeys { it !in excluded }, query.scope)
    }

    /** The words a typed one stands for, and the roots searched for it, when «الجذر» was chosen. */
    private class Matching(val places: Set<Long>, val roots: List<String> = emptyList())

    private fun matching(word: Typed, query: ManualQuery, phrase: Boolean): Matching = when {
        query.exactMarks -> Matching(vocabulary.exact(word.raw))
        query.forms == WordForms.AsTyped && phrase -> Matching(vocabulary.asWritten(word.form))
        query.forms == WordForms.AsTyped -> Matching(vocabulary.withAffixes(word.form))
        query.forms == WordForms.AllForms -> Matching(vocabulary.allForms(word.form))
        else -> ofRoots(vocabulary.typedRoots(word.asRoot)) ?: withRoots(vocabulary.allForms(word.form))
    }

    /** The word still being typed: any that begins with it. */
    private fun unfinished(word: Typed, query: ManualQuery): Matching {
        if (query.exactMarks) return Matching(vocabulary.exact(word.raw, partial = true))
        val whole = matching(word, query.copy(forms = WordForms.AsTyped), phrase = query.words == WordsMatch.Phrase)
        val started = whole.places + vocabulary.startingWith(word.form)
        return when (query.forms) {
            WordForms.AsTyped -> Matching(started)
            WordForms.AllForms -> Matching(vocabulary.allForms(word.form, started))
            WordForms.Root -> ofRoots(vocabulary.typedRoots(word.asRoot, partial = true))
                ?: withRoots(vocabulary.allForms(word.form, started))
        }
    }

    private fun ofRoots(roots: Set<String>): Matching? =
        if (roots.isEmpty()) null else Matching(vocabulary.ofRoots(roots), roots.toList())

    private fun withRoots(base: Set<Long>) = Matching(vocabulary.widenRoot(base), vocabulary.rootsOf(base).toList())

    /** The nearest spellings of each word the Quran does not have (search-rules §5, step 5). */
    private fun corrections(words: List<Typed>, query: ManualQuery): Map<String, List<String>> = words
        .filter { vocabulary.allForms(it.form).isEmpty() }
        .filterNot { query.forms == WordForms.Root && vocabulary.typedRoots(it.asRoot).isNotEmpty() }
        .associate { it.raw to vocabulary.nearSpellings(it.form) }
        .filterValues { it.isNotEmpty() }

    private fun words(text: String, query: ManualQuery): TypedWords {
        val byRoot = query.forms == WordForms.Root && !query.exactMarks
        val spelledOut = if (byRoot) rootLetters(text, query.typing) else null
        if (spelledOut != null) return TypedWords(listOf(Typed(spelledOut)), emptyList())
        val typed = QueryWords.of(text)
        return TypedWords(typed.raw.map(::Typed), typed.dropped)
    }

    /** «ص ب ر» or «ص-ب-ر»: three to five letters, one by one, are a root (two while typing); else null. */
    private fun rootLetters(text: String, typing: Boolean): String? {
        val letters = text.trim().split(SEPARATORS).filter { it.isNotEmpty() }
        val single = letters.all { part -> part.count { !QuranText.isCombining(it) } == 1 }
        val enough = if (typing) MIN_ROOT - 1 else MIN_ROOT
        return if (single && letters.size in enough..MAX_ROOT) letters.joinToString("") else null
    }

    private class TypedWords(val words: List<Typed>, val dropped: List<String>)

    private class Typed(val raw: String) {
        val form = QuranText.searchForm(raw)
        val endsWithTaa = QuranText.skeleton(raw).endsWith('ة')

        /** Read as a root: every hamza is an ا, as QUL writes them; or by its search form. */
        val asRoot: Set<String> =
            setOf(QuranText.searchForm(raw.map { if (it in HAMZAS) 'ا' else it }.joinToString("")), form)
    }

    private companion object {
        const val TAA = "ةت"
        const val HAMZAS = "ءأإآؤئ"
        const val MIN_ROOT = 3
        const val MAX_ROOT = 5
        val SEPARATORS = Regex("[\\s\\-–.،,/ـ]+")
    }
}
