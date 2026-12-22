package app.qurancommunity.core.quran

import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.WordRange

/** The ladder's steps (docs/specs/search-rules.md §5), narrowest first. */
enum class SearchStep {
    /** العبارة كما كتبتها: the typed words, adjacent, each with only attached letters in front (W1). */
    AsWritten,

    /** الكلمات معًا: every word anywhere in the ayah, with prefixes, article and endings (W2). */
    AllWords,

    /** بكل صيغها: every word in any form of its lemma (W3). */
    AllForms,

    /** بالجذر: every word as any word of its root (W4). */
    Root,

    /** أقرب نتيجة: a word the Quran does not have, read as its nearest spellings (W5); «هل تقصد». */
    NearSpelling,
}

/**
 * A smart search (search-rules §5). [step] is the first step that found something (null: nothing found); [ayahs] its
 * results in Mushaf order with every matched word highlighted; [counts] the ayah count at every step, for the chips.
 * [places] counts the highlighted words of a one-word query. [droppedWords] are the words past the 10-word limit.
 * [corrections] maps each typed word the Quran does not have to its nearest spellings, most common first (step 5).
 */
data class SmartResult(
    val step: SearchStep?,
    val ayahs: List<AyahMatch>,
    val counts: Map<SearchStep, Int>,
    val places: Int?,
    val quoted: Boolean,
    val droppedWords: List<String>,
    val corrections: Map<String, List<String>> = emptyMap(),
) {
    companion object {
        val NOTHING = SmartResult(null, emptyList(), emptyMap(), null, quoted = false, droppedWords = emptyList())
    }
}

/** «الكلمات» in the manual sheet (search-rules §6). */
enum class WordsMatch { Phrase, All, Any }

/** «صيغ الكلمة» in the manual sheet. */
enum class WordForms { AsTyped, AllForms, Root }

/** The manual sheet's choices (search-rules §6). [exclude] holds the words of «استبعد». */
data class ManualQuery(
    val text: String,
    val words: WordsMatch = WordsMatch.All,
    val forms: WordForms = WordForms.AllForms,
    val scope: SearchScope = SearchScope.Quran,
    val exclude: String = "",
    val exactMarks: Boolean = false,
)

data class ManualResult(val ayahs: List<AyahMatch>, val places: Int?, val droppedWords: List<String>)

/** A place typed instead of words (search-rules §8). */
sealed interface Reference {
    data class Ayah(val key: AyahKey) : Reference
    data class Ayahs(val from: AyahKey, val to: AyahKey) : Reference
    data class Page(val number: Int) : Reference
    data class Juz(val number: Int) : Reference
    data class Hizb(val number: Int) : Reference
    data class Surah(val number: Int) : Reference
}

/** The words that name a page, juz, hizb or surah, from the app's strings, so the parser carries no copy. */
data class ReferenceWords(val page: Set<String>, val juz: Set<String>, val hizb: Set<String>, val surah: Set<String>)

/**
 * The word index behind smart and manual search: for every spelling of every content word (each drawing of it: the
 * simple text and the Mushaf, search-rules §2), where it stands; and per
 * content word, the lemma and root of the Mushaf word it is written in. A typed word is turned into every text spelling
 * its rule allows (search-rules §4) and those are looked up, so no word of the Quran is scanned twice.
 */
internal class SearchVocabulary(val ayahs: List<IndexedAyah>) {

    private val at = HashMap<String, Places>(SPELLINGS)
    private val markedAt = HashMap<String, Places>(SPELLINGS)
    private val byLemma = HashMap<String, Places>()
    private val byRoot = HashMap<String, Places>()

    /** Per ayah, the lemma and the root of each content word. */
    private val lemmas = ayahs.map { arrayOfNulls<String>(it.tokens.size) }
    private val roots = ayahs.map { arrayOfNulls<String>(it.tokens.size) }

    init {
        // The same words come again and again: each spelling is prepared once.
        val prepared = HashMap<String, Drawing>(SPELLINGS)
        fun drawing(word: String) = prepared.getOrPut(word) { Drawing(word) }
        ayahs.forEachIndexed { a, ayah ->
            ayah.tokens.forEachIndexed { w, token ->
                val own = drawing(token)
                own.variants.forEach { at.add(it, place(a, w)) }
                markedAt.add(own.marked, place(a, w))
            }
            ayah.groups.forEachIndexed { m, group ->
                val lemma = ayah.lemmas.getOrNull(m)
                val root = ayah.roots.getOrNull(m)
                if (group.first == group.last) {
                    val place = place(a, group.first)
                    val own = drawing(ayah.tokens[group.first])
                    // The Mushaf's drawing of the word is a second spelling of it (search-rules §2), when the Mushaf
                    // word is one content word.
                    ayah.mushafTexts.getOrNull(m)?.let(::drawing)?.let { mushaf ->
                        mushaf.variants.forEach { if (it !in own.variants) at.add(it, place) }
                        if (mushaf.marked != own.marked) markedAt.add(mushaf.marked, place)
                    }
                    openTaa(ayah.words[group.first], lemma)?.let { at.add(it, place) }
                }
                for (w in group) {
                    if (lemma != null) {
                        lemmas[a][w] = lemma
                        byLemma.add(lemma, place(a, w))
                    }
                    if (root != null) {
                        roots[a][w] = root
                        byRoot.add(root, place(a, w))
                    }
                }
            }
        }
    }

    /** What a word can be found by: its search spellings, and itself with its marks. */
    private class Drawing(word: String) {
        val variants = QuranText.searchVariants(word)
        val marked = QuranText.markedForm(word)
    }

    /** Places in the order they are added; plain numbers, since the Quran's 77,000 words are added four times over. */
    private class Places {
        private var values = LongArray(4)
        private var size = 0

        fun add(place: Long) {
            if (size == values.size) values = values.copyOf(size * 2)
            values[size++] = place
        }

        fun addTo(set: MutableSet<Long>) {
            for (i in 0 until size) set.add(values[i])
        }
    }

    private fun HashMap<String, Places>.add(key: String, place: Long) = getOrPut(key) { Places() }.add(place)

    /**
     * The open taa (owner, 2026-12-02; search-rules §2): a noun of the closed Uthmani list written with ت where
     * ordinary spelling has ة, so «رحمة» finds «رحمت». Only when the word's lemma is that noun, which keeps out
     * the verb «لعنت» (7:38), or when QUL gives the word no lemma (مرضات at 4:114 and 66:1). Returns the ordinary
     * spelling.
     */
    private fun openTaa(form: String, lemma: String?): String? {
        val stem = OPEN_TAA.firstOrNull { form.endsWith(it) && form.dropLast(it.length) in PREFIXES } ?: return null
        val noun = stem.dropLast(1) + "ه"
        return if (lemma == null || lemma == stem || lemma == noun) form.dropLast(1) + "ه" else null
    }

    /** W1: the typed word with only attached letters in front (ل + ال written لل). */
    fun asWritten(q: String): Set<Long> {
        // A single letter is a whole word (ص، ق، ن) or nothing: letters in front would make «فوق» a «ق».
        if (q.length == 1) return lookUp(listOf(q))
        val candidates = PREFIXES.flatMap { p ->
            listOfNotNull(p + q, if (q.startsWith(ARTICLE) && p.endsWith('ل')) p + "ل" + q.drop(2) else null)
        }
        return lookUp(candidates)
    }

    /** W2: prefixes, the article and an attached pronoun or accusative alif around the bare word. */
    fun withAffixes(q: String): Set<Long> {
        val hasArticle = q.startsWith(ARTICLE) || q.startsWith(LAM_ARTICLE)
        val bare = if (hasArticle && q.length - 2 >= MIN_BARE) q.drop(2) else q
        if (bare.length < MIN_BARE) return emptySet()
        val candidates = PREFIXES.flatMap { p -> ARTICLES.flatMap { a -> SUFFIXES.map { s -> p + a + bare + s } } }
        return lookUp(candidates)
    }

    /** W3: W2, plus every word sharing a lemma with a W2 match. */
    fun allForms(q: String): Set<Long> = widenForms(withAffixes(q))

    /** W4: W3, plus every word sharing a root with a W3 match. */
    fun root(q: String): Set<Long> = widenRoot(allForms(q))

    fun widenForms(base: Set<Long>): Set<Long> = widen(base, lemmas, byLemma)
    fun widenRoot(base: Set<Long>): Set<Long> = widen(base, roots, byRoot)

    /**
     * Every spelling broken into what may stand in front (prefixes, article) and the rest, sorted by the rest, so a
     * partial word is found by binary search: (rest, spelling).
     */
    private val rests: List<Pair<String, String>> = at.keys.flatMap { t ->
        PREFIXES.filter { t.startsWith(it) }.flatMap { p ->
            val afterPrefix = t.drop(p.length)
            ARTICLES.filter { afterPrefix.startsWith(it) }.map { a -> afterPrefix.drop(a.length) to t }
        }
    }.filter { it.first.isNotEmpty() }.sortedBy { it.first }

    /** Wp: the bare typed word as the start of a word, with prefixes and article in front (a word being typed). */
    fun startingWith(q: String): Set<Long> {
        val hasArticle = q.startsWith(ARTICLE) || q.startsWith(LAM_ARTICLE)
        val bare = if (hasArticle && q.length - 2 >= MIN_BARE) q.drop(2) else q
        if (bare.length < MIN_BARE) return emptySet()
        var low = 0
        var high = rests.size
        while (low < high) {
            val mid = (low + high) / 2
            if (rests[mid].first < bare) low = mid + 1 else high = mid
        }
        val spellings = generateSequence(low) { it + 1 }
            .takeWhile { it < rests.size && rests[it].first.startsWith(bare) }
            .map { rests[it].second }.toSet()
        return lookUp(spellings.toList())
    }

    /** W5's candidates: spellings one letter away (wrong, missing or extra), most common first, then by letters. */
    fun nearSpellings(q: String): List<String> {
        if (q.length < MIN_CORRECTED) return emptyList()
        val words = { t: String -> lookUp(listOf(t)).size }
        return at.keys.filter { oneEditApart(q, it) }
            .sortedWith(compareByDescending(words).thenBy { it })
    }

    private fun oneEditApart(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1 || a == b) return false
        val (short, long) = if (a.length <= b.length) a to b else b to a
        var i = 0
        while (i < short.length && short[i] == long[i]) i++
        return if (short.length == long.length) {
            short.substring(i + 1) == long.substring(i + 1)
        } else {
            short.substring(i) == long.substring(i + 1)
        }
    }

    /** «طابق التشكيل»: the word letter for letter and mark for mark. */
    fun exact(raw: String): Set<Long> =
        LinkedHashSet<Long>().also { markedAt[QuranText.markedForm(raw)]?.addTo(it) }

    private fun widen(base: Set<Long>, valueOf: List<Array<String?>>, places: Map<String, Places>): Set<Long> {
        val values = base.mapNotNullTo(HashSet()) { valueOf[ayahOf(it)][wordOf(it)] }
        return LinkedHashSet(base).also { all -> values.forEach { places[it]?.addTo(all) } }
    }

    private fun lookUp(candidates: List<String>): Set<Long> =
        LinkedHashSet<Long>().also { found -> candidates.forEach { at[it]?.addTo(found) } }

    companion object {
        private const val ARTICLE = "ال"
        private const val LAM_ARTICLE = "لل"
        private const val MIN_BARE = 2
        private const val MIN_CORRECTED = 4
        private const val WORD_BITS = 16

        /** About how many spellings the Quran's words have, so the maps need not grow. */
        private const val SPELLINGS = 40_000
        private const val WORD_MASK = 0xFFFF

        private val PREFIX_LETTERS = listOf("و", "ف", "ب", "ك", "ل", "س")

        /** Nothing, one attached letter, or two different ones (search-rules §4). */
        val PREFIXES: List<String> = listOf("") + PREFIX_LETTERS +
            PREFIX_LETTERS.flatMap { x -> PREFIX_LETTERS.filter { it != x }.map { x + it } }

        val ARTICLES = listOf("", ARTICLE, LAM_ARTICLE)

        /** The Uthmani open taa in search form: the closed list of nouns the Mushaf writes with ت (search-rules §2). */
        val OPEN_TAA = listOf(
            "رحمت", "نعمت", "امرات", "سنت", "لعنت", "معصيت", "كلمت", "بقيت",
            "قرت", "فطرت", "شجرت", "جنت", "ابنت", "مرضات", "غيابت", "بينت",
        )
        val SUFFIXES = listOf("", "ه", "ها", "هم", "هما", "هن", "ك", "كم", "كن", "ي", "نا", "ا")

        fun place(ayah: Int, word: Int): Long = (ayah.toLong() shl WORD_BITS) or word.toLong()
        fun ayahOf(place: Long): Int = (place shr WORD_BITS).toInt()
        fun wordOf(place: Long): Int = (place and WORD_MASK.toLong()).toInt()
    }
}

/** Smart and manual search over a [SearchVocabulary] (search-rules §3–§7). */
internal class SmartSearchEngine(private val vocabulary: SearchVocabulary) {

    private val ayahs get() = vocabulary.ayahs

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
        val (words, dropped) = queryWords(inner)
        if (words.sumOf { it.length } < MIN_LETTERS) return SmartResult.NOTHING.copy(quoted = quoted)
        val found = LinkedHashMap<SearchStep, Map<Int, Set<Int>>>()
        found[SearchStep.AsWritten] = inScope(adjacent(words.map(vocabulary::asWritten)), scope)
        val corrections = if (quoted) emptyMap() else widen(words, scope, partial = typing, everyCount, found)
        val step = found.keys.firstOrNull { found.getValue(it).isNotEmpty() }
        val chosen = step?.let(found::getValue).orEmpty()
        return SmartResult(
            step = step,
            ayahs = matches(chosen),
            counts = found.mapValues { it.value.size },
            places = if (words.size == 1 && step != null) chosen.values.sumOf { it.size } else null,
            quoted = quoted,
            droppedWords = dropped,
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
        found[SearchStep.AllWords] = inScope(together(w2, all = true), scope)
        if (!everyCount && found.values.any { it.isNotEmpty() }) return emptyMap()
        val w3 = w2.map(vocabulary::widenForms)
        val w4 = w3.map(vocabulary::widenRoot)
        found[SearchStep.AllForms] = inScope(together(w3, all = true), scope)
        found[SearchStep.Root] = inScope(together(w4, all = true), scope)
        if (found.values.any { it.isNotEmpty() }) return emptyMap()
        val fixable = words.indices.filter { i -> w4[i].isEmpty() && !(partial && i == words.lastIndex) }
        val corrections = fixable.associate { i -> words[i] to vocabulary.nearSpellings(words[i]) }
            .filterValues { it.isNotEmpty() }
        nearSpelling(words, w2, corrections)?.let { found[SearchStep.NearSpelling] = inScope(it, scope) }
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
        val sets = words.mapIndexed { i, w -> corrections[w]?.flatMap(vocabulary::withAffixes)?.toSet() ?: w2[i] }
        return together(sets, all = true)
    }

    fun manual(query: ManualQuery): ManualResult {
        val (words, dropped) = queryWords(query.text)
        if (words.sumOf { it.length } < MIN_LETTERS) return ManualResult(emptyList(), null, dropped)
        val raw = query.text.trim().split(WHITESPACE).filter { QuranText.searchForm(it).isNotEmpty() }.take(MAX_WORDS)
        val sets = if (query.exactMarks) {
            raw.map(vocabulary::exact)
        } else {
            words.map { word -> places(word, query.forms, phrase = query.words == WordsMatch.Phrase) }
        }
        var found = when (query.words) {
            WordsMatch.Phrase -> adjacent(sets)
            WordsMatch.All -> together(sets, all = true)
            WordsMatch.Any -> together(sets, all = false)
        }
        val excluded = query.exclude.trim().split(WHITESPACE).filter { QuranText.searchForm(it).isNotEmpty() }
            .flatMap { word ->
                val set = if (query.exactMarks) {
                    vocabulary.exact(word)
                } else {
                    places(QuranText.searchForm(word), query.forms, phrase = false)
                }
                set.map(SearchVocabulary::ayahOf)
            }.toSet()
        found = inScope(found.filterKeys { it !in excluded }, query.scope)
        return ManualResult(
            ayahs = matches(found),
            places = if (words.size == 1) found.values.sumOf { it.size } else null,
            droppedWords = dropped,
        )
    }

    private fun places(word: String, forms: WordForms, phrase: Boolean): Set<Long> = when (forms) {
        WordForms.AsTyped -> if (phrase) vocabulary.asWritten(word) else vocabulary.withAffixes(word)
        WordForms.AllForms -> vocabulary.allForms(word)
        WordForms.Root -> vocabulary.root(word)
    }

    /** Runs of adjacent words, the i-th word in the i-th set: ayah index → highlighted word indices. */
    private fun adjacent(sets: List<Set<Long>>): Map<Int, Set<Int>> {
        val result = HashMap<Int, MutableSet<Int>>()
        sets.first().forEach { start ->
            val a = SearchVocabulary.ayahOf(start)
            val w = SearchVocabulary.wordOf(start)
            if (sets.indices.all { j -> SearchVocabulary.place(a, w + j) in sets[j] }) {
                result.getOrPut(a) { mutableSetOf() }.addAll(w until w + sets.size)
            }
        }
        return result
    }

    /** Ayahs holding a word of every set ([all]) or of any set; every word of any set is highlighted. */
    private fun together(sets: List<Set<Long>>, all: Boolean): Map<Int, Set<Int>> {
        val ayahSets = sets.map { set -> set.map(SearchVocabulary::ayahOf).toSet() }
        val chosen = ayahSets.reduce { acc, s -> if (all) acc intersect s else acc union s }
        val result = HashMap<Int, MutableSet<Int>>()
        sets.forEach { set ->
            set.forEach { place ->
                val a = SearchVocabulary.ayahOf(place)
                if (a in chosen) result.getOrPut(a) { mutableSetOf() } += SearchVocabulary.wordOf(place)
            }
        }
        return result
    }

    private fun inScope(found: Map<Int, Set<Int>>, scope: SearchScope): Map<Int, Set<Int>> =
        found.filterKeys { ayahs[it].isIn(scope) }

    /** Highlighted word indices as merged 1-based ranges, ayahs in Mushaf order. */
    private fun matches(found: Map<Int, Set<Int>>): List<AyahMatch> = found.keys.sorted().map { a ->
        val key = ayahs[a].key
        val runs = mutableListOf<WordRange>()
        found.getValue(a).sorted().forEach { w ->
            val last = runs.lastOrNull()
            if (last != null && last.last == w) {
                runs[runs.size - 1] = WordRange(key, last.first, w + 1)
            } else {
                runs += WordRange(key, w + 1, w + 1)
            }
        }
        AyahMatch(key, runs)
    }

    /** The query's words in search form, at most [MAX_WORDS]; the raw words past the limit are returned too. */
    private fun queryWords(text: String): Pair<List<String>, List<String>> {
        val raw = text.trim().split(WHITESPACE).filter { QuranText.searchForm(it).isNotEmpty() }
        return raw.take(MAX_WORDS).map(QuranText::searchForm) to raw.drop(MAX_WORDS)
    }

    private companion object {
        const val MAX_WORDS = 10

        /** One letter is enough: ص، ق and ن are whole words (search-rules §3). */
        const val MIN_LETTERS = 1
        val WHITESPACE = Regex("\\s+")
        val QUOTES = listOf('«' to '»', '"' to '"', '“' to '”')
    }
}

internal fun IndexedAyah.isIn(scope: SearchScope): Boolean = when (scope) {
    SearchScope.Quran -> true
    is SearchScope.Surah -> key.surah == scope.number
    is SearchScope.Juz -> juz == scope.number
    is SearchScope.Hizb -> hizb == scope.number
    is SearchScope.Range -> !key.isBefore(scope.from) && !scope.to.isBefore(key)
    SearchScope.Meccan -> meccan
    SearchScope.Medinan -> !meccan
}
