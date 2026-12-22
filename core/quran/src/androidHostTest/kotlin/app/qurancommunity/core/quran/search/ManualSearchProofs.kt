package app.qurancommunity.core.quran.search

import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.quran.ManualQuery
import app.qurancommunity.core.quran.SearchScope
import app.qurancommunity.core.quran.WordForms
import app.qurancommunity.core.quran.WordsMatch
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * «بحث متقدم» (docs/specs/search-rules.md §6), over everything a reader could type rather than a sample: every root,
 * every dictionary form, every word under every choice. What each must find is read from the source files; the engine
 * is also held against the independent [SmartOracle].
 */
abstract class ManualSearchSuite : SmartSearchSuite() {

    internal fun find(query: ManualQuery) = runBlocking { (engine.manual(query) as AppResult.Success).value }

    internal fun ayahs(query: ManualQuery): Set<AyahKey> = find(query).ayahs.map { it.key }.toSet()

    /** Per root or lemma: every content word written with it, as ayah to 1-based word. */
    internal fun wordsOf(link: (QuranSources.OracleAyah) -> Map<Int, String>): Map<String, Set<Pair<AyahKey, Int>>> {
        val all = HashMap<String, MutableSet<Pair<AyahKey, Int>>>()
        sources.ayahs.forEach { ayah ->
            link(ayah).forEach { (m, value) ->
                val own = all.getOrPut(value) { mutableSetOf() }
                ayah.groups[m].forEach { own += ayah.key to it + 1 }
            }
        }
        return all
    }

    internal fun highlighted(query: ManualQuery): Set<Pair<AyahKey, Int>> =
        find(query).ayahs.flatMapTo(HashSet()) { ayah ->
            ayah.matches.flatMap { r -> (r.first..r.last).map { ayah.key to it } }
        }

    internal val plainWords: List<String> by lazy { vocabulary.map(OracleText::normalise).distinct() }
}

/** The tests quick enough to run with every check. */
class ManualSearchTest : ManualSearchSuite() {

    @Test
    fun `every root, however it is typed, finds all of its words and nothing else`() {
        val problems = mutableListOf<String>()
        val roots = wordsOf { it.roots }.mapKeys { it.key.filterNot(Char::isWhitespace) }
        assertEquals(ROOTS, roots.size)
        roots.forEach { (root, words) ->
            val typings = listOf(
                root,
                root.toList().joinToString(" "),
                root.toList().joinToString("-"),
                root.toList().joinToString(" - "),
                root.replace('ا', 'أ'),
                root.replace('ا', 'ء'),
            ).distinct()
            typings.forEach { typed ->
                val query = ManualQuery(typed, forms = WordForms.Root)
                val found = highlighted(query)
                if (found != words) {
                    problems += "root «$typed»: ${(words - found).size} words missing, ${(found - words).size} foreign"
                }
                if (find(query).roots != listOf(root)) problems += "root «$typed» named ${find(query).roots}"
            }
        }
        report("${roots.size} roots", problems)
    }

    @Test
    fun `every dictionary form finds all of its words`() {
        val problems = mutableListOf<String>()
        val lemmas = wordsOf { it.lemmas }
        lemmas.forEach { (lemma, words) ->
            val typed = lemma.filterNot(Char::isWhitespace)
            val missing = words - highlighted(ManualQuery(typed, forms = WordForms.AllForms))
            if (missing.isNotEmpty()) problems += "«$lemma»: ${missing.size} missing, such as ${missing.first()}"
        }
        report("${lemmas.size} dictionary forms", problems)
    }

    @Test
    fun `the surahs, the juz and the hizbs each add up to the whole Quran`() {
        val kinds = listOf(
            (1..AyahKey.SURAH_COUNT).map(SearchScope::Surah),
            (1..JUZ).map(SearchScope::Juz),
            (1..HIZBS).map(SearchScope::Hizb),
        )
        val problems = mutableListOf<String>()
        listOf("الله", "صبر", "رحمة", "الصلاة", "موسى").forEach { word ->
            val whole = find(ManualQuery(word)).ayahs
            kinds.forEach { parts ->
                val pieces = parts.flatMap { find(ManualQuery(word, scope = it)).ayahs }
                if (pieces != whole) problems += "«$word» by ${parts.first()}…: ${pieces.size} of ${whole.size}"
            }
        }
        report("every surah, juz and hizb", problems)
    }

    private val rootNames by lazy { wordsOf { it.roots }.keys.map { it.filterNot(Char::isWhitespace) }.toSet() }

    @Test
    fun `each choice does what it says, whatever the words`() {
        val random = Random(SEED)
        val problems = mutableListOf<String>()
        repeat(SAMPLES) {
            val ayah = sources.ayahs.filter { it.tokens.size > 2 }.random(random)
            val (one, two) = List(2) { ayah.tokens.random(random) }
            val left = sources.ayahs.random(random).tokens.random(random)
            val forms = WordForms.entries.random(random)
            val base = ManualQuery("$one $two", WordsMatch.All, forms)
            val all = ayahs(base)
            val first = ayahs(base.copy(text = one))
            val second = ayahs(base.copy(text = two))
            val any = ayahs(base.copy(words = WordsMatch.Any))
            val without = ayahs(base.copy(words = WordsMatch.Any, exclude = left))
            val excluded = ayahs(base.copy(text = left))
            val phrase = ayahs(base.copy(words = WordsMatch.Phrase))
            if (all != first intersect second) problems += "$base: «كلها» is not both words"
            if (any != first union second) problems += "$base: «أي منها» is not either word"
            if (without != any - excluded) problems += "$base: «$left» is not left out"
            if (!all.containsAll(phrase)) problems += "$base: «العبارة» finds what «كلها» does not"
            // «وقد» is also a root (to kindle): under «الجذر» the root is meant, not the word in this ayah.
            val asRoots = forms == WordForms.Root && listOf(one, two).any { OracleText.normalise(it) in rootNames }
            if (!asRoots && ayah.key !in all) problems += "$base does not find ${ayah.key}, where both words stand"
        }
        report("$SAMPLES pairs of words, by the meaning of each choice", problems)
    }

    private companion object {
        const val ROOTS = 1642
        const val JUZ = 30
        const val HIZBS = 60
        const val SEED = 20261222
        const val SAMPLES = 300
    }
}

/** Every word of the Quran under every form of «صيغ الكلمة», against the oracle. */
class ManualWordsProof : ManualSearchSuite() {
    @Test
    fun `every word under every choice of forms`() = runBlocking {
        val problems = mutableListOf<String>()
        plainWords.forEach { word ->
            WordForms.entries.forEach { forms ->
                problems += compareManual(ManualQuery(word, WordsMatch.All, forms))
                problems += compareManual(ManualQuery(word, WordsMatch.Phrase, forms))
            }
        }
        report("${plainWords.size} words, six ways each", problems)
    }
}

/** «طابق التشكيل» on every drawing of every word. */
class ManualMarksProof : ManualSearchSuite() {
    @Test
    fun `a word is found with all of its marks, with some, and with none`() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED)
        drawings.groupBy { it.third }.forEach { (drawing, places) ->
            val isMark = { c: Char -> Character.getType(c) == Character.NON_SPACING_MARK.toInt() }
            val bare = drawing.filterNot(isMark)
            val some = drawing.filter { !isMark(it) || random.nextBoolean() }
            listOf(drawing, bare, some).distinct().forEach { typed ->
                val query = ManualQuery(typed, exactMarks = true)
                problems += compareManual(query)
                val found = highlighted(query)
                val lost = places.filter { (key, w, _) -> key to w + 1 !in found }
                if (lost.isNotEmpty()) problems += "«$typed» does not find ${lost.first().first}, written «$drawing»"
            }
        }
        report("${drawings.size} drawings, three ways each", problems)
    }

    private companion object {
        const val SEED = 20261223
    }
}

/** What the reader sees at every letter. */
class ManualTypingProof : ManualSearchSuite() {
    @Test
    fun `a word of the Quran always has results on the way to being finished`() = runBlocking {
        val problems = mutableListOf<String>()
        val cuts = plainWords.flatMap { word -> (2..word.length).map(word::take) }.distinct()
        cuts.forEach { cut ->
            WordForms.entries.forEach { forms ->
                val query = ManualQuery(cut, forms = forms, typing = true)
                if (find(query).ayahs.isEmpty()) problems += "«$cut» ($forms) shows nothing while typing"
            }
        }
        cuts.shuffled(Random(SEED)).take(COMPARED).forEach { cut ->
            WordForms.entries.forEach { forms ->
                problems += compareManual(ManualQuery(cut, forms = forms, typing = true))
                problems += compareManual(ManualQuery(cut, WordsMatch.Phrase, forms, typing = true))
            }
            problems += compareManual(ManualQuery(cut, exactMarks = true, typing = true))
        }
        report("${cuts.size} unfinished words", problems)
    }

    private companion object {
        const val SEED = 20261224
        const val COMPARED = 3000
    }
}
