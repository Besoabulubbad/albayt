package app.albayt.core.quran

import app.albayt.core.model.AyahKey

/** The ladder's steps (docs/specs/search-rules.md §5), narrowest first; [Nearest] may come after [AllWords]. */
enum class SearchStep {
    /**
     * العبارة كما كتبتها: the typed words, adjacent, each with only attached letters in front (W1). Counted beside
     * [Attached], which holds every ayah of it; the answer itself only for quoted words.
     */
    AsWritten,

    /** وما اتصل بها: the typed words, adjacent, each with prefixes, article and endings (W2). What a search shows. */
    Attached,

    /** أقرب عبارة: the ayahs nearest to several words read in order, a word wrong, missing or in another form. */
    Nearest,

    /** الكلمات معًا: several words, each anywhere in the ayah, with prefixes, article and endings (W2). */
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

/**
 * The manual sheet's choices (search-rules §6). [exclude] holds the words of «استبعد». While [typing], when the
 * finished words find nothing, the last one is read as the start of a word.
 */
data class ManualQuery(
    val text: String,
    val words: WordsMatch = WordsMatch.All,
    val forms: WordForms = WordForms.AllForms,
    val scope: SearchScope = SearchScope.Quran,
    val exclude: String = "",
    val exactMarks: Boolean = false,
    val typing: Boolean = false,
)

/**
 * What the reader's own choices found. [roots] are the roots searched, when «الجذر» was chosen. When nothing was found,
 * [corrections] are the nearest spellings of the words the Quran does not have.
 */
data class ManualResult(
    val ayahs: List<AyahMatch>,
    val places: Int?,
    val droppedWords: List<String>,
    val roots: List<String> = emptyList(),
    val corrections: Map<String, List<String>> = emptyMap(),
)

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
    private val marked = MarkedWords()
    private val byForm = HashMap<String, Places>()
    private val byRoot = HashMap<String, Places>()

    /** The places of a form that begins with ال, which is no article there: «الذي», «إلى», «الله», «ألقى». */
    private val ownArticle = HashSet<Long>()

    /** The places of a word written with two vowels at its end, «صبرًا»: an alif after it is not of another word. */
    private val accusative = HashSet<Long>()

    /** The forms (lemma and root, search-rules §1) whose lemma is spelled so. */
    private val formsOf = HashMap<String, MutableSet<String>>()

    /** Per ayah, the form and the root of each content word. */
    private val forms = ayahs.map { arrayOfNulls<String>(it.tokens.size) }
    private val roots = ayahs.map { arrayOfNulls<String>(it.tokens.size) }

    init {
        // The same words come again and again: each spelling is prepared once.
        val prepared = HashMap<String, Drawing>(SPELLINGS)
        fun drawing(word: String) = prepared.getOrPut(word) { Drawing(word) }
        ayahs.forEachIndexed { a, ayah ->
            ayah.tokens.forEachIndexed { w, token ->
                val own = drawing(token)
                own.variants.forEach { at.add(it, place(a, w)) }
                marked.add(own.marked, place(a, w))
                if (TWO_FATHAS in token) accusative += place(a, w)
            }
            ayah.groups.forEachIndexed { m, group ->
                val lemma = ayah.lemmas.getOrNull(m)
                val root = ayah.roots.getOrNull(m)
                val form = lemma?.let { "$it $root" }
                if (form != null) formsOf.getOrPut(lemma) { mutableSetOf() } += form
                if (group.first == group.last) {
                    val place = place(a, group.first)
                    val own = drawing(ayah.tokens[group.first])
                    // The Mushaf's drawing of the word is a second spelling of it (search-rules §2), when the Mushaf
                    // word is one content word.
                    ayah.mushafTexts.getOrNull(m)?.let(::drawing)?.let { mushaf ->
                        mushaf.variants.forEach { if (it !in own.variants) at.add(it, place) }
                        if (mushaf.marked != own.marked) marked.add(mushaf.marked, place)
                    }
                    openTaa(ayah.words[group.first], lemma)?.let { at.add(it, place) }
                }
                for (w in group) {
                    if (form != null) {
                        forms[a][w] = form
                        if (lemma.startsWith(ARTICLE)) ownArticle += place(a, w)
                        byForm.add(form, place(a, w))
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

    /** W1p: the letters of [q] as the start of a word, one letter too, with only attached letters in front. */
    fun begun(q: String): Set<Long> {
        val starts = PREFIXES.flatMap { p ->
            listOfNotNull(p + q, if (q.startsWith(ARTICLE) && p.endsWith('ل')) p + "ل" + q.drop(2) else null)
        }
        return LinkedHashSet<Long>().also { found ->
            starts.forEach { start -> beginning(spellings, start) { it }.forEach { at.getValue(it).addTo(found) } }
        }
    }

    /**
     * W2: prefixes and the article in front of the typed word; and an attached pronoun or accusative alif after it, or
     * its own typed article taken off, where it is still the same word. «الذل» is not «ذلك», nor «إذ» «إذا».
     */
    fun withAffixes(q: String): Set<Long> {
        if (q.length == 1) return asWritten(q)
        val itself = asWritten(q) + lookUp(PREFIXES.flatMap { p -> ARTICLES.drop(1).map { a -> p + a + q } })
            .filter { q.startsWith(ARTICLE) || it !in ownArticle }
        val changed = PREFIXES.flatMap { p ->
            ARTICLES.flatMap { a -> setOf(q, bare(q)).flatMap { b -> SUFFIXES.map { s -> p + a + b + s } } }
        }
        val alif = PREFIXES.flatMap { p -> ARTICLES.flatMap { a -> setOf(q, bare(q)).map { b -> p + a + b + ALIF } } }
        val endings = lookUp(changed) + lookUp(alif).filter { !endsInPronoun(q) || it in accusative }
        return if (itself.isEmpty()) endings else itself + endings.filter(SameWord(itself)::holds)
    }

    /** «عليه» with an alif is «عليها», another pronoun, unless the alif is the accusative's: «إلهًا». */
    private fun endsInPronoun(q: String): Boolean = PRONOUNS_OF_AN_ALIF.any(q::endsWith)

    /** The word that stands at [places]: its forms; or its root, where the data gives it or the other no form. */
    private inner class SameWord(places: Set<Long>) {
        private val itsForms = places.mapNotNullTo(HashSet(), ::formAt)
        private val itsRoots = places.mapNotNullTo(HashSet(), ::rootAt)

        fun holds(place: Long): Boolean {
            val form = formAt(place)
            return if (form == null || itsForms.isEmpty()) rootAt(place) in itsRoots else form in itsForms
        }
    }

    private fun formAt(place: Long): String? = forms[ayahOf(place)][wordOf(place)]

    private fun rootAt(place: Long): String? = roots[ayahOf(place)][wordOf(place)]

    /** The typed word without its article, if enough of it remains. */
    private fun bare(q: String): String {
        val hasArticle = q.startsWith(ARTICLE) || q.startsWith(LAM_ARTICLE)
        return if (hasArticle && q.length - 2 >= MIN_BARE) q.drop(2) else q
    }

    /** W3: [base] (W2), and every word of their forms, or of a form whose lemma is spelled [q]. */
    fun allForms(q: String, base: Set<Long> = withAffixes(q)): Set<Long> {
        val named = listOf(q, bare(q)).flatMap { formsOf[it].orEmpty() }
        return widen(base, base.mapNotNullTo(LinkedHashSet(named), ::formAt), byForm)
    }

    /** W4: W3, plus every word sharing a root with a W3 match. */
    fun widenRoot(base: Set<Long>): Set<Long> = widen(base, rootsOf(base), byRoot)

    /** The roots of [places], in the order they come. */
    fun rootsOf(places: Set<Long>): Set<String> = places.mapNotNullTo(LinkedHashSet(), ::rootAt)

    /** WR: the typed [letters] as roots themselves (search-rules §6), or with [partial], every root they begin. */
    fun typedRoots(letters: Set<String>, partial: Boolean = false): Set<String> = when {
        partial -> byRoot.keys.filterTo(LinkedHashSet()) { root -> letters.any(root::startsWith) }
        else -> letters intersect byRoot.keys
    }

    /** Every word of [roots]. */
    fun ofRoots(roots: Set<String>): Set<Long> = widen(emptySet(), roots, byRoot)

    private val spellings: List<String> = at.keys.sorted()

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
        val bare = bare(q)
        if (bare.length < MIN_BARE) return emptySet()
        return lookUp(beginning(rests, bare) { it.first }.map { it.second }.distinct())
    }

    /** The items of [sorted] whose [text] starts with [start], by binary search. */
    private fun <T> beginning(sorted: List<T>, start: String, text: (T) -> String): List<T> {
        var low = 0
        var high = sorted.size
        while (low < high) {
            val mid = (low + high) / 2
            if (text(sorted[mid]) < start) low = mid + 1 else high = mid
        }
        var end = low
        while (end < sorted.size && text(sorted[end]).startsWith(start)) end++
        return sorted.subList(low, end)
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

    /** «طابق التشكيل»: the words that have every letter and mark of [raw]; with [partial], its letters so far. */
    fun exact(raw: String, partial: Boolean = false): Set<Long> = marked.matching(raw, partial)

    private fun widen(base: Set<Long>, values: Set<String>, places: Map<String, Places>): Set<Long> =
        LinkedHashSet(base).also { all -> values.forEach { places[it]?.addTo(all) } }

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

        /** What Arabic attaches in front of a word: nothing, one letter, or one of these pairs (search-rules §4). */
        val PREFIXES = listOf(
            "", "و", "ف", "ب", "ك", "ل", "س",
            "وب", "وك", "ول", "وس", "فب", "فك", "فل", "فس", "فو", "لب",
        )

        val ARTICLES = listOf("", ARTICLE, LAM_ARTICLE)

        /** The Uthmani open taa in search form: the closed list of nouns the Mushaf writes with ت (search-rules §2). */
        val OPEN_TAA = listOf(
            "رحمت", "نعمت", "امرات", "سنت", "لعنت", "معصيت", "كلمت", "بقيت",
            "قرت", "فطرت", "شجرت", "جنت", "ابنت", "مرضات", "غيابت", "بينت",
        )
        val SUFFIXES = listOf("", "ه", "ها", "هم", "هما", "هن", "ك", "كم", "كن", "ي", "نا")
        private const val ALIF = "ا"
        private const val TWO_FATHAS = '\u064B'

        /** The ends of a word that an alif after them makes another pronoun: ها، هما، كما، تما. */
        private val PRONOUNS_OF_AN_ALIF = listOf("ه", "هم", "كم", "تم")

        fun place(ayah: Int, word: Int): Long = (ayah.toLong() shl WORD_BITS) or word.toLong()
        fun ayahOf(place: Long): Int = (place shr WORD_BITS).toInt()
        fun wordOf(place: Long): Int = (place and WORD_MASK.toLong()).toInt()
    }
}
