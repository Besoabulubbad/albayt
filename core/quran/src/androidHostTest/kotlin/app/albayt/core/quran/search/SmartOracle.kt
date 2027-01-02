package app.albayt.core.quran.search

import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch

/**
 * What the oracle expects from a smart search: the step, the count at each step, the found ayahs and places, and the
 * ayahs of each step that a chip can show.
 */
internal data class SmartExpected(
    val step: SearchStep?,
    val counts: Map<SearchStep, Int>,
    val found: Found,
    val places: Int?,
    val corrections: Map<String, List<String>> = emptyMap(),
    val chips: Map<SearchStep, Found> = emptyMap(),
)

/**
 * The v8 search rules (docs/specs/search-rules.md §2–§6) written a second time, independently of the engine. Where the
 * engine *generates* every spelling a typed word allows and looks them up, this oracle *parses* each text word back
 * into prefix + article + word + ending and checks the parts, so a slip in either direction shows up as a disagreement.
 */
internal class SmartOracle(private val sources: QuranSources = QuranSources.instance) {

    private class Word(val ayah: Int, val index: Int, val variants: List<String>, val drawings: List<String>)

    private val ayahs = sources.ayahs

    /** Each word with every drawing of it: the simple text's, and the Mushaf's when that Mushaf word is it alone. */
    private val words: List<List<Word>> = ayahs.mapIndexed { a, ayah ->
        val drawings = ayah.groups.withIndex().filter { (_, g) -> g.first == g.last }
            .mapNotNull { (m, g) -> ayah.mushaf[m]?.let { g.first to it } }.toMap()
        ayah.tokens.mapIndexed { w, token ->
            val all = listOfNotNull(token, drawings[w])
            val lemma = ayah.groups.indexOfFirst { w in it }.takeIf { ayah.groups[it].let { g -> g.first == g.last } }
                ?.let { ayah.lemmas[it] }?.let { OracleText.normalise(it.filterNot(Char::isWhitespace)) }
            val spellings = all.flatMap(::variants) + listOfNotNull(openTaa(OracleText.normalise(token), lemma))
            Word(a, w, spellings.distinct(), all)
        }
    }
    private val allWords = words.flatten()

    /** Distinct text spellings, each with the words written so. */
    private val bySpelling: Map<String, List<Word>> =
        allWords.flatMap { word -> word.variants.map { it to word } }.groupBy({ it.first }, { it.second })

    /** Per (ayah, word): the form (lemma + root) and root of the Mushaf word it is written in, without spaces. */
    private val lemmaOf = HashMap<Pair<Int, Int>, String>()
    private val rootOf = HashMap<Pair<Int, Int>, String>()

    init {
        ayahs.forEachIndexed { a, ayah ->
            ayah.groups.forEachIndexed { m, group ->
                for (w in group) {
                    ayah.lemmas[m]?.let { lemmaOf[a to w] = letters(it) + "/" + letters(ayah.roots[m].orEmpty()) }
                    ayah.roots[m]?.let { rootOf[a to w] = OracleText.normalise(it.filterNot(Char::isWhitespace)) }
                }
            }
        }
    }

    // §4: one typed word against one text spelling.

    private fun letters(text: String) = OracleText.normalise(text.filterNot(Char::isWhitespace))

    /** One of و ف ب ك ل س; or و before ب ك ل س, ف before ب ك ل س و, or ل before ب. */
    private fun validPrefix(p: String) = when (p.length) {
        0 -> true
        1 -> p in PREFIX_LETTERS
        2 -> (p[0] == 'و' && p[1] in "بكلس") || (p[0] == 'ف' && p[1] in "بكلسو") || p == "لب"
        else -> false
    }

    fun w1(q: String, t: String): Boolean {
        if (q.length == 1) return t == q // §4: a one-letter word matches only itself
        val plain = t.endsWith(q) && validPrefix(t.dropLast(q.length))
        // ل + ال written لل: t = p + ل + (q without ال), where p ends in ل.
        val rest = q.removePrefix("ال")
        val lam = q.startsWith("ال") && t.endsWith("ل$rest") &&
            t.dropLast(rest.length + 1).let { p -> p.endsWith('ل') && validPrefix(p) }
        return plain || lam
    }

    /** §4 W1p: attached letters, then a word that begins with the typed letters as they are. */
    private fun w1p(q: String, t: String): Boolean = (0..minOf(2, t.length)).any { cut ->
        val front = t.take(cut)
        val rest = t.drop(cut)
        val lam = q.startsWith("ال") && front.endsWith('ل') && rest.startsWith("ل" + q.removePrefix("ال"))
        validPrefix(front) && (rest.startsWith(q) || lam)
    }

    private fun bare(q: String): String = if (q.length >= 4 && q.take(2) in setOf("ال", "لل")) q.substring(2) else q

    /** [t] is [q] with an article in front of it, and attached letters before that or none. */
    private fun withArticle(q: String, t: String): Boolean =
        q.length > 1 && t.endsWith(q) && validFront(t.dropLast(q.length)) && !validPrefix(t.dropLast(q.length))

    /** Whether the source's own name of the word begins with ال, so that it is no article: «الذي», «إلى». */
    private fun namedWithAl(place: Pair<Int, Int>) = lemmaOf[place]?.startsWith("ال") == true

    /** [t] is [b] with an ending: what stands after it, or null when it is no ending of it. */
    private fun ending(b: String, t: String): String? =
        SUFFIXES.firstOrNull { s -> t.endsWith(b + s) && validFront(t.dropLast(b.length + s.length)) }

    private fun validFront(front: String) = validPrefix(front) ||
        (front.takeLast(2) in setOf("ال", "لل") && validPrefix(front.dropLast(2)))

    /** §4 W2. Every place is judged by itself: how its word is spelled, and then whether it is the word typed. */
    private fun attachedTo(q: String): Set<Pair<Int, Int>> {
        if (q.length == 1) return matching { it == q }
        val own = byW1(q) + matching { withArticle(q, it) }.filter { q.startsWith("ال") || !namedWithAl(it) }
        val named = own.mapNotNull { lemmaOf[it] }.toSet()
        val roots = own.mapNotNull { rootOf[it] }.toSet()
        // By its name; by its root where it, or every place of the typed word, has no name.
        val same = { place: Pair<Int, Int> ->
            val byRoot = lemmaOf[place] == null || named.isEmpty()
            if (byRoot) rootOf[place] in roots else lemmaOf[place] in named
        }
        val other = bySpelling.filterKeys { it.contains(bare(q)) }.flatMap { (t, words) ->
            val ends = setOf(q, bare(q)).mapNotNull { ending(it, t) }
            if (ends.isEmpty()) return@flatMap emptyList()
            val alifOnly = ends.all { it == "ا" } && listOf("ه", "هم", "كم", "تم").any(q::endsWith)
            words.filter { !alifOnly || "\u064B" in it.drawings.first() }.map { it.ayah to it.index }
        }
        return own + if (own.isEmpty()) other else other.filter(same)
    }

    // Which words of the Quran a typed word matches, by each rule.

    private fun matching(rule: (String) -> Boolean): Set<Pair<Int, Int>> =
        bySpelling.filterKeys(rule).values.flatten().map { it.ayah to it.index }.toSet()

    // Remembered per typed word: the exhaustive suites ask about the same words many thousands of times. The answer
    // is still found by scanning every spelling of the Quran; it is only not scanned twice.
    private val w1Seen = HashMap<String, Set<Pair<Int, Int>>>()
    private val w2Seen = HashMap<String, Set<Pair<Int, Int>>>()

    /** The latest widened sets (W3, W4), bounded: they can be large for common roots. */
    private val widened = object : LinkedHashMap<String, Set<Pair<Int, Int>>>(WIDENED, LOAD, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Set<Pair<Int, Int>>>) = size > WIDENED
    }

    fun byW1(q: String) = w1Seen.getOrPut(q) { matching { it.endsWith(q.takeLast(1)) && w1(q, it) } }
    fun byW2(q: String) = w2Seen.getOrPut(q) { attachedTo(q) }

    private val placesOfLemma = lemmaOf.entries.groupBy({ it.value }, { it.key })
    private val placesOfRoot = rootOf.entries.groupBy({ it.value }, { it.key })

    /** W3 from W2's matches: add every word sharing a lemma with one of them. */
    internal fun w3From(q: String, w2: Set<Pair<Int, Int>>): Set<Pair<Int, Int>> {
        val spelled = setOf(q, bare(q))
        val wanted = w2.mapNotNull { lemmaOf[it] }.toSet() +
            placesOfLemma.keys.filter { form -> form.substringBefore('/') in spelled }
        return w2 + wanted.flatMap { placesOfLemma.getValue(it) }
    }

    /** W4 from W3's matches: add every word sharing a root with one of them. */
    internal fun w4From(
        w3: Set<Pair<Int, Int>>,
    ) = w3 + w3.mapNotNull { rootOf[it] }.toSet().flatMap { placesOfRoot.getValue(it) }

    fun byW3(q: String) = w3From(q, byW2(q))
    fun byW4(q: String) = w4From(byW3(q))

    /** «طابق التشكيل»: every distinct drawing is held against the typed word, letter by letter. */
    fun byExact(raw: String, start: Boolean = false): Set<Pair<Int, Int>> {
        val typed = spell(raw)
        return byDrawing.filterKeys { drawing ->
            val text = spell(drawing)
            val lengths = if (start) typed.size <= text.size else typed.size == text.size
            lengths && typed.zip(text).all { (mine, theirs) -> allows(mine, theirs) }
        }.values.flatten().map { it.ayah to it.index }.toSet()
    }

    private val byDrawing: Map<String, List<Word>> by lazy {
        allWords.flatMap { word -> word.drawings.map { it to word } }.groupBy({ it.first }, { it.second })
    }

    private val spelled = HashMap<String, List<Pair<Char, String>>>()

    /** A word as letters, each with the marks written on it; tatweel and pause marks are not there. */
    private fun spell(word: String): List<Pair<Char, String>> = spelled.getOrPut(word) {
        Regex("""(\P{Mn})(\p{Mn}*)""").findAll(word.replace(Regex("[ـ۞\u06D6-\u06ED]"), ""))
            .map { it.groupValues[1].single() to it.groupValues[2] }.toList()
    }

    private fun allows(mine: Pair<Char, String>, theirs: Pair<Char, String>): Boolean {
        val letter = mine.first == theirs.first || (mine.first == 'ا' && theirs.first in "أإآٱ")
        val vowels = "\u064B\u064C\u064D\u064E\u064F\u0650\u0651"
        val quiet = mine.second == "\u0652" && theirs.second.none { it in vowels }
        return letter && (quiet || mine.second.all { it in theirs.second })
    }

    // §5: the ladder.

    /** Wp: t = p + a + x where x starts with the bare typed word (§4). */
    fun wp(q: String, t: String): Boolean {
        val b = bare(q)
        if (b.length < 2) return false
        return (0..minOf(2, t.length)).any { cut ->
            val rest = t.drop(cut)
            validPrefix(t.take(cut)) &&
                listOf("", "ال", "لل").any { a -> rest.startsWith(a) && rest.drop(a.length).startsWith(b) }
        }
    }

    /** W5's candidates: every distinct spelling at Levenshtein distance exactly 1, most words first, then letters. */
    fun candidates(q: String): List<String> {
        if (q.length < 4) return emptyList()
        return bySpelling.entries.filter { (t, _) -> levenshtein(q, t) == 1 }
            .sortedWith(compareByDescending<Map.Entry<String, List<Word>>> { it.value.size }.thenBy { it.key })
            .map { it.key }
    }

    /** The full edit-distance table (only distance 1 matters, so far-apart lengths stop early). */
    private fun levenshtein(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
            }
            previous = current
        }
        return previous[b.length]
    }

    fun smart(text: String, scope: SearchScope = SearchScope.Quran, typing: Boolean = false): SmartExpected {
        val trimmed = text.trim()
        val quoted = listOf("«»", "\"\"", "“”")
            .any { trimmed.length > 1 && trimmed.first() == it[0] && trimmed.last() == it[1] }
        val inner = if (quoted) trimmed.substring(1, trimmed.length - 1) else trimmed
        val q = OracleText.queryWords(inner).take(MAX_WORDS)
        if (q.isEmpty()) return SmartExpected(null, emptyMap(), emptyList(), null)
        val found = LinkedHashMap<SearchStep, Map<Int, Set<Int>>>()
        found[SearchStep.AsWritten] = stepOne(q, scope, mayBeBegun = q.size > 1 && !quoted)
        val corrections = if (quoted) emptyMap() else ladder(q, scope, partial = typing, found)
        val asked = if (quoted) found.keys else found.keys - SearchStep.AsWritten
        val step = asked.firstOrNull { found.getValue(it).isNotEmpty() }
        val chosen = step?.let(found::getValue).orEmpty()
        return SmartExpected(
            step = step,
            counts = found.mapValues { it.value.size },
            found = collect(chosen),
            places = if (q.size == 1 && step != null) printed(chosen) else null,
            corrections = corrections,
            chips = found.filterKeys { it in CHIPS }.mapValues { collect(it.value) },
        )
    }

    /**
     * §5 step 1: a run of words that each match by W2. One word alone counts as begun only when it is being typed and
     * is nowhere; the last of several, whenever the words as they were typed are nowhere in a row.
     */
    private fun attached(q: List<String>, scope: SearchScope, partial: Boolean): Map<Int, Set<Int>> {
        val typed = q.map(::byW2)
        val begun = typed.last() + byStart(q.last()) + matching { wp(q.last(), it) }
        val asFinished = adjacent(typed).filterKeys { inScope(it, scope) }
        val asBegun = { adjacent(typed.dropLast(1) + listOf(begun)).filterKeys { inScope(it, scope) } }
        if (q.size == 1) return if (partial && asFinished.isEmpty() && q.single().length > 1) asBegun() else asFinished
        val written = adjacent(q.map(::byW1)).keys.any { inScope(it, scope) }
        return if (written) asFinished else asBegun()
    }

    /** §5 «كما كتبتها»: the words in a row; or, when no ayah has them so, with the last one only begun. */
    private fun stepOne(q: List<String>, scope: SearchScope, mayBeBegun: Boolean): Map<Int, Set<Int>> {
        val whole = adjacent(q.map(::byW1)).filterKeys { inScope(it, scope) }
        if (whole.isNotEmpty() || !mayBeBegun) return whole
        return adjacent(q.dropLast(1).map(::byW1) + listOf(byStart(q.last()))).filterKeys { inScope(it, scope) }
    }

    /** §10: the printed words among the lit ones, each named by where its ayah's own list of printed words has it. */
    private fun printed(found: Map<Int, Set<Int>>): Int =
        found.flatMap { (a, lit) -> lit.map { w -> a to ayahs[a].groups.indexOfFirst { w in it } } }.distinct().size

    /** §5 steps 2–5 into [found]; returns step 5's corrections. */
    private fun ladder(
        q: List<String>,
        scope: SearchScope,
        partial: Boolean,
        found: MutableMap<SearchStep, Map<Int, Set<Int>>>,
    ): Map<String, List<String>> {
        val last = q.lastIndex
        val w2 = q.dropLast(1).map(::byW2) + listOf(if (partial) unfinished(q.last(), last == 0) else byW2(q.last()))
        val name = { i: Int -> if (partial && i == last) "partial:${q.size > 1}:${q[i]}" else q[i] }
        val w3 = w2.mapIndexed { i, set -> widened.getOrPut("3${name(i)}") { w3From(q[i], set) } }
        val w4 = w3.mapIndexed { i, set -> widened.getOrPut("4${name(i)}") { w4From(set) } }
        val attached = attached(q, scope, partial)
        found[SearchStep.Attached] = attached
        val near = if (attached.isEmpty()) nearest(q, w2, w3, w4, scope, partial) else null
        val together = together(w2, all = true).filterKeys { inScope(it, scope) }
        near?.takeIf { it.first <= 1 }?.let { found[SearchStep.Nearest] = it.second }
        if (q.size > 1) found[SearchStep.AllWords] = together
        near?.takeIf { it.first > 1 && (it.second.keys - together.keys).isNotEmpty() }
            ?.let { found[SearchStep.Nearest] = it.second }
        found[SearchStep.AllForms] = together(w3, all = true).filterKeys { inScope(it, scope) }
        found[SearchStep.Root] = together(w4, all = true).filterKeys { inScope(it, scope) }
        if (found.values.any { it.isNotEmpty() }) return emptyMap()
        val corrections = q.indices.filter { i -> w4[i].isEmpty() && !(partial && i == last) }
            .associate { i -> q[i] to candidates(q[i]) }.filterValues { it.isNotEmpty() }
        stepFive(q, w2, corrections)?.let { found[SearchStep.NearSpelling] = it.filterKeys { a -> inScope(a, scope) } }
        return corrections
    }

    private val startSeen = HashMap<String, Set<Pair<Int, Int>>>()
    private fun byStart(q: String) = startSeen.getOrPut(q) { matching { w1p(q, it) } }

    /** §5: the last word while it is being typed; one letter after other words is a word begun. */
    private fun unfinished(word: String, alone: Boolean) =
        byW2(word) + if (word.length == 1 && !alone) byStart(word) else matching { wp(word, it) }

    /** §5 «أقرب عبارة» for the typed words [q]; [w2], [w3] and [w4] hold what each step gives. Null for one word. */
    @Suppress("LongParameterList") // what the ladder has in hand
    private fun nearest(
        q: List<String>,
        w2: List<Set<Pair<Int, Int>>>,
        w3: List<Set<Pair<Int, Int>>>,
        w4: List<Set<Pair<Int, Int>>>,
        scope: SearchScope,
        partial: Boolean,
    ): Pair<Int, Map<Int, Set<Int>>>? {
        if (q.size == 1) return null
        val last = q.lastIndex
        val same = w2.mapIndexed { i, set -> if (i == last && q[i].length == 1) set + byStart(q[i]) else set }
        val kin = q.indices.map { i ->
            val nowhere = same[i].isEmpty() && w4[i].isEmpty()
            val fixed = if (nowhere && !(partial && i == last)) candidates(q[i]) else emptyList()
            if (fixed.isEmpty()) w3[i] else fixed.flatMap(::byW2).toSet()
        }
        return nearest(same, kin, scope)
    }

    /**
     * §5 «أقرب عبارة»: each ayah is read against the typed words from every one of its words on, trying all there is to
     * try: a typed word on this word of the ayah, a typed word left out, a word of the ayah passed over. Returns the
     * least cost in halves with the ayahs that have it, or null when none is near enough.
     */
    private fun nearest(
        same: List<Set<Pair<Int, Int>>>,
        kin: List<Set<Pair<Int, Int>>>,
        scope: SearchScope,
    ): Pair<Int, Map<Int, Set<Int>>>? {
        val n = same.size
        val allowed = if (n == 2) 1 else if (n <= 4) 2 else 4
        val holding = same.indices.map { i -> (same[i].map { it.first } + kin[i].map { it.first }).toSet() }
        val read = ayahs.indices.filter { a -> inScope(a, scope) && holding.count { a in it } >= n - allowed / 2 }
            .associateWith { a ->
                read(n, ayahs[a].tokens.size) { i, j -> if (a to j in same[i]) 0 else if (a to j in kin[i]) 1 else 2 }
            }
        val least = read.values.minOfOrNull { it.first } ?: return null
        if (least > allowed) return null
        return least to read.filterValues { it.first == least }.mapValues { it.value.second }
    }

    /** The least cost of [n] typed words on [m] words, and every word that stands for one in some reading so cheap. */
    private fun read(n: Int, m: Int, cost: (Int, Int) -> Int): Pair<Int, Set<Int>> {
        val known = HashMap<Pair<Int, Int>, Pair<Int, Set<Int>>>()
        fun cheapest(ways: List<Pair<Int, Set<Int>>>): Pair<Int, Set<Int>> {
            val least = ways.minOf { it.first }
            return least to ways.filter { it.first == least }.flatMap { it.second }.toSet()
        }
        fun from(i: Int, j: Int): Pair<Int, Set<Int>> = when {
            i == n -> 0 to emptySet()
            j == m -> 2 * (n - i) to emptySet()
            else -> known.getOrPut(i to j) {
                val here = cost(i, j)
                val rest = from(i + 1, j + 1)
                val leftOut = from(i + 1, j)
                val passed = from(i, j + 1)
                cheapest(
                    listOf(
                        here + rest.first to if (here < 2) rest.second + j else rest.second,
                        2 + leftOut.first to leftOut.second,
                        2 + passed.first to passed.second,
                    ),
                )
            }
        }
        return cheapest((0..m).map { from(0, it) })
    }

    /** §5 step 5: corrected words by W2 of any candidate, the rest as at step 2; null when nothing was corrected. */
    private fun stepFive(
        q: List<String>,
        w2: List<Set<Pair<Int, Int>>>,
        corrections: Map<String, List<String>>,
    ): Map<Int, Set<Int>>? {
        if (corrections.isEmpty()) return null
        return together(q.mapIndexed { i, word -> corrections[word]?.flatMap(::byW2)?.toSet() ?: w2[i] }, all = true)
    }

    // §6: the manual sheet.

    /** What «بحث متقدم» should find, the roots it should name, and the spellings it should offer. */
    class Manual(val found: Found, val roots: Set<String>, val corrections: Map<String, List<String>>)

    fun manual(query: ManualQuery): Manual {
        val typed = typedWords(query.text, query)
        if (typed.isEmpty()) return Manual(emptyList(), emptySet(), emptyMap())
        val phrase = query.words == WordsMatch.Phrase
        var sets = typed.map { byChoice(it, query, phrase) }
        var found = chosen(sets.map { it.first }, query)
        if (found.isEmpty() && query.typing) {
            sets = sets.dropLast(1) + listOf(begun(typed.last(), query, phrase))
            found = chosen(sets.map { it.first }, query)
        }
        val fixes = if (found.isNotEmpty() || query.typing) {
            emptyMap()
        } else {
            typed.filter { word ->
                val isRoot = query.forms == WordForms.Root && rootsLike(word).any { it in placesOfRoot }
                !isRoot && byW4(OracleText.normalise(word)).isEmpty()
            }.associateWith { candidates(OracleText.normalise(it)) }.filterValues { it.isNotEmpty() }
        }
        return Manual(collect(found), sets.flatMap { it.second }.toSet(), fixes)
    }

    private fun chosen(sets: List<Set<Pair<Int, Int>>>, query: ManualQuery): Map<Int, Set<Int>> {
        val found = when (query.words) {
            WordsMatch.Phrase -> adjacent(sets)
            WordsMatch.All -> together(sets, all = true)
            WordsMatch.Any -> together(sets, all = false)
        }
        val excluded = typedWords(query.exclude, query)
            .flatMap { byChoice(it, query, phrase = false).first }.map { it.first }.toSet()
        return found.filterKeys { it !in excluded && inScope(it, query.scope) }
    }

    /** The words typed; for the root, letters one by one are one word. */
    internal fun typedWords(text: String, query: ManualQuery): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { OracleText.normalise(it).isNotEmpty() }.take(MAX_WORDS)
        if (query.forms != WordForms.Root || query.exactMarks) return words
        val apart = text.map { if (it in "-–.،,/ـ") ' ' else it }.joinToString("")
        val letters = apart.split(' ').filter { it.isNotEmpty() }
        val least = if (query.typing) 2 else 3
        val oneByOne = letters.size in least..5 && letters.all { spell(it).size == 1 }
        return if (oneByOne) listOf(letters.joinToString("")) else words
    }

    /** Whether [word] is a root typed as it is (WR). */
    fun isRoot(word: String): Boolean = rootsLike(word).any { it in placesOfRoot }

    private fun rootsLike(word: String): Set<String> =
        setOf(OracleText.normalise(word), OracleText.normalise(word.replace(Regex("[ءأإآؤئ]"), "ا")))

    /** One word's places under the reader's choices, with the roots searched for it. */
    internal fun byChoice(word: String, query: ManualQuery, phrase: Boolean): Pair<Set<Pair<Int, Int>>, Set<String>> {
        val q = OracleText.normalise(word)
        if (query.exactMarks) return byExact(word) to emptySet()
        return when (query.forms) {
            WordForms.AsTyped -> (if (phrase) byW1(q) else byW2(q)) to emptySet()
            WordForms.AllForms -> byW3(q) to emptySet()
            WordForms.Root -> byRoots(rootsLike(word).filter { it in placesOfRoot }.toSet()) ?: byRootOf(byW3(q))
        }
    }

    /** The same for a word that is not finished: every word that begins with it. */
    private fun begun(word: String, query: ManualQuery, phrase: Boolean): Pair<Set<Pair<Int, Int>>, Set<String>> {
        val q = OracleText.normalise(word)
        if (query.exactMarks) return byExact(word, start = true) to emptySet()
        val from = (if (phrase) byW1(q) else byW2(q)) + matching { wp(q, it) }
        return when (query.forms) {
            WordForms.AsTyped -> from to emptySet()
            WordForms.AllForms -> w3From(q, from) to emptySet()
            WordForms.Root -> byRoots(placesOfRoot.keys.filter { r -> rootsLike(word).any(r::startsWith) }.toSet())
                ?: byRootOf(w3From(q, from))
        }
    }

    private fun byRoots(roots: Set<String>) =
        if (roots.isEmpty()) null else roots.flatMap { placesOfRoot.getValue(it) }.toSet() to roots

    private fun byRootOf(w3: Set<Pair<Int, Int>>) = w4From(w3) to w3.mapNotNull { rootOf[it] }.toSet()

    // Only the ayahs that hold a matching word are looked at; every other ayah cannot match.

    private fun adjacent(sets: List<Set<Pair<Int, Int>>>): Map<Int, Set<Int>> =
        sets.first().map { it.first }.toSet().associateWith { a ->
            (0..words[a].size - sets.size).filter { i -> sets.indices.all { j -> (a to i + j) in sets[j] } }
                .flatMap { i -> i until i + sets.size }.toSet()
        }.filterValues { it.isNotEmpty() }

    private fun together(sets: List<Set<Pair<Int, Int>>>, all: Boolean): Map<Int, Set<Int>> =
        sets.flatMap { set -> set.map { it.first } }.toSet().associateWith { a ->
            val hits = sets.map { set -> words[a].indices.filter { (a to it) in set }.toSet() }
            val ok = if (all) hits.all { it.isNotEmpty() } else hits.any { it.isNotEmpty() }
            if (ok) hits.flatten().toSet() else emptySet()
        }.filterValues { it.isNotEmpty() }

    private fun inScope(a: Int, scope: SearchScope): Boolean {
        val ayah = ayahs[a]
        fun before(x: app.albayt.core.model.AyahKey, y: app.albayt.core.model.AyahKey) =
            x.surah < y.surah || (x.surah == y.surah && x.ayah < y.ayah)
        return when (scope) {
            SearchScope.Quran -> true
            is SearchScope.Surah -> ayah.key.surah == scope.number
            is SearchScope.Juz -> ayah.juz == scope.number
            is SearchScope.Hizb -> ayah.hizb == scope.number
            is SearchScope.Range -> !before(ayah.key, scope.from) && !before(scope.to, ayah.key)
            SearchScope.Meccan -> ayah.meccan
            SearchScope.Medinan -> !ayah.meccan
        }
    }

    /** Word indices merged into maximal 1-based runs, ayahs in Mushaf order. */
    private fun collect(found: Map<Int, Set<Int>>): Found = found.keys.sorted().map { a ->
        val runs = mutableListOf<IntRange>()
        found.getValue(a).sorted().forEach { w ->
            val last = runs.lastOrNull()
            if (last != null && last.last == w) runs[runs.size - 1] = last.first..w + 1 else runs += w + 1..w + 1
        }
        ayahs[a].key to runs.toSet()
    }

    companion object {
        private val CHIPS = setOf(SearchStep.AsWritten, SearchStep.Nearest, SearchStep.AllWords)
        private const val MAX_WORDS = 10
        private const val WIDENED = 4000
        private const val LOAD = 0.75f
        private const val PREFIX_LETTERS = "وفبكلس"
        private val SUFFIXES = listOf("", "ه", "ها", "هم", "هما", "هن", "ك", "كم", "كن", "ي", "نا", "ا")

        /** §2: the open-taa nouns of the Uthmani rasm, in search form. */
        val OPEN_TAA =
            setOf(
                "رحمت", "نعمت", "امرات", "سنت", "لعنت", "معصيت", "كلمت", "بقيت",
                "قرت", "فطرت", "شجرت", "جنت", "ابنت", "مرضات", "غيابت", "بينت",
            )

        /** §2: an open-taa noun (prefixes allowed, nothing after) also spelled with ة, when its lemma is that noun. */
        fun openTaa(form: String, lemma: String?): String? {
            if (!form.endsWith("ت")) return null
            for (cut in 0..2) {
                val front = form.take(cut)
                val stem = form.drop(cut)
                val prefixOk = front.all { it in PREFIX_LETTERS } && front.toSet().size == front.length
                val isTheNoun = lemma == null || lemma == stem || lemma == stem.dropLast(1) + "ه"
                if (prefixOk && stem in OPEN_TAA && isTheNoun) {
                    return form.dropLast(1) + "ه"
                }
            }
            return null
        }

        /** §2: the small alif dropped, or read as ا in its place. */
        fun variants(token: String): List<String> =
            listOf(OracleText.normalise(token), OracleText.normalise(token.replace(Regex("(?<!ى)ٰ"), "ا"))).distinct()
    }
}
