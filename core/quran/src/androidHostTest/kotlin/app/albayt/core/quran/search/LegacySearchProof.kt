package app.albayt.core.quran.search

import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.IndexedQuranSearch
import app.albayt.core.quran.Join
import app.albayt.core.quran.PlatformTest
import app.albayt.core.quran.QuranDatabaseProvider
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchTerm
import app.albayt.core.quran.SqlQuranReader
import app.albayt.core.quran.TermMode
import app.albayt.core.quran.newTestStorage
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The engine against the independent [SearchOracle] on the whole Quran (docs/specs/search-rules.md): every distinct
 * word as written in the text (with its marks, so the query's normalisation is tested too), every root and lemma,
 * sampled word pairs and triples, every full ayah, and random advanced queries with joins and scopes. Any difference
 * in the ayahs, their order or a single highlighted word fails, with the query and the ayah named.
 */
class LegacySearchProof : PlatformTest() {

    private val sources = QuranSources.instance
    private val oracle = SearchOracle(sources)
    private val engine by lazy {
        // Real dispatchers and runBlocking: these suites run for minutes, past runTest's virtual-time timeout.
        val dispatchers = DefaultDispatcherProvider()
        val provider = QuranDatabaseProvider(newTestStorage())
        IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers)
    }

    /** Every distinct word of the text exactly as shipped, marks and all. */
    private val vocabulary: List<String> by lazy { sources.ayahs.flatMap { it.tokens }.distinct() }

    @Test
    fun `every word of the Quran by letters`() = runBlocking {
        val problems = mutableListOf<String>()
        val byWord = HashMap<String, Found>()
        vocabulary.forEach { word ->
            val found = letters(word)
            byWord[word] = found
            problems += Comparison.problems(word, found, oracle.letters(word))
        }
        // Nothing missed, from the other side: every single word occurrence finds its own ayah, highlighting itself.
        sources.ayahs.forEach { ayah ->
            ayah.tokens.forEachIndexed { i, token ->
                val ranges = byWord.getValue(token).firstOrNull { it.first == ayah.key }?.second
                if (ranges == null || ranges.none { i + 1 in it }) {
                    problems += "«$token» does not find itself at ${ayah.key.surah}:${ayah.key.ayah} word ${i + 1}"
                }
            }
        }
        report(
            "letters, every word (${vocabulary.size} queries, ${sources.ayahs.sumOf { it.tokens.size }} occurrences)",
            problems,
        )
    }

    @Test
    fun `every word of the Quran as a phrase`() = runBlocking {
        val problems = mutableListOf<String>()
        vocabulary.forEach { word -> problems += compare(SearchQuery(listOf(SearchTerm(word, TermMode.Phrase)))) }
        report("phrase, every word (${vocabulary.size} queries)", problems)
    }

    @Test
    fun `every ayah finds itself as a phrase, and pairs and triples agree`() = runBlocking {
        val problems = mutableListOf<String>()
        sources.ayahs.forEach { ayah ->
            val text = ayah.tokens.joinToString(" ")
            val query = SearchQuery(listOf(SearchTerm(text, TermMode.Phrase)))
            val found = advanced(query)
            problems += Comparison.problems(text, found, oracle.advanced(query))
            if (found.none { it.first == ayah.key && 1..ayah.tokens.size in it.second }) {
                problems += "${ayah.key.surah}:${ayah.key.ayah} does not find itself in full"
            }
        }
        val random = Random(SEED)
        repeat(SAMPLES) {
            val ayah = sources.ayahs[random.nextInt(sources.ayahs.size)]
            val size = 2 + random.nextInt(2)
            if (ayah.tokens.size >= size) {
                val start = random.nextInt(ayah.tokens.size - size + 1)
                val text = ayah.tokens.subList(start, start + size).joinToString(" ")
                problems += compare(SearchQuery(listOf(SearchTerm(text, TermMode.Phrase))))
                problems += Comparison.problems(text, letters(text), oracle.letters(text))
            }
        }
        report("phrase, ${sources.ayahs.size} ayahs and $SAMPLES pairs and triples", problems)
    }

    @Test
    fun `every root and every lemma`() = runBlocking {
        val problems = mutableListOf<String>()
        val roots = sources.ayahs.flatMap { it.roots.values }.distinct()
        roots.forEach { root ->
            problems += compare(SearchQuery(listOf(SearchTerm(root, TermMode.Root))))
            problems += compare(SearchQuery(listOf(SearchTerm(root.filterNot(Char::isWhitespace), TermMode.Root))))
        }
        val lemmas = sources.ayahs.flatMap { it.lemmas.values }.distinct()
        lemmas.forEach { lemma -> problems += compare(SearchQuery(listOf(SearchTerm(lemma, TermMode.Lemma)))) }
        // QUL's own links, counted directly: each root and lemma highlights exactly its words, no more, no fewer.
        val rootWords = sources.ayahs.flatMap { it.roots.values }.groupingBy { it }.eachCount()
        rootWords.forEach { (root, count) ->
            val found = advanced(SearchQuery(listOf(SearchTerm(root, TermMode.Root))))
            val highlighted = found.sumOf { (key, ranges) -> mushafWordsIn(key, ranges) }
            if (highlighted != count) {
                problems += "root «$root»: $highlighted Mushaf words highlighted, QUL links $count"
            }
        }
        report("${roots.size} roots (two spellings each) and ${lemmas.size} lemmas", problems)
    }

    @Test
    fun `random advanced queries with joins and scopes`() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED)
        val roots = sources.ayahs.flatMap { it.roots.values }.distinct()
        val lemmas = sources.ayahs.flatMap { it.lemmas.values }.distinct()
        repeat(SAMPLES) {
            val terms = List(1 + random.nextInt(3)) { i ->
                val mode = TermMode.entries[random.nextInt(TermMode.entries.size)]
                val text = when (mode) {
                    TermMode.Root -> roots[random.nextInt(roots.size)]
                    TermMode.Lemma -> lemmas[random.nextInt(lemmas.size)]
                    else -> vocabulary[random.nextInt(vocabulary.size)]
                }
                SearchTerm(text, mode, if (i == 0) Join.And else Join.entries[random.nextInt(Join.entries.size)])
            }
            problems += compare(SearchQuery(terms, randomScope(random)))
        }
        report("$SAMPLES random advanced queries", problems)
    }

    private fun randomScope(random: Random): SearchScope = when (random.nextInt(7)) {
        0 -> SearchScope.Surah(1 + random.nextInt(AyahKey.SURAH_COUNT))
        1 -> SearchScope.Juz(1 + random.nextInt(JUZ))
        2 -> SearchScope.Hizb(1 + random.nextInt(HIZB))
        3 -> {
            val a = sources.ayahs[random.nextInt(sources.ayahs.size)].key
            val b = sources.ayahs[random.nextInt(sources.ayahs.size)].key
            if (Comparison.MUSHAF.compare(a, b) <= 0) SearchScope.Range(a, b) else SearchScope.Range(b, a)
        }
        4 -> SearchScope.Meccan
        5 -> SearchScope.Medinan
        else -> SearchScope.Quran
    }

    private fun mushafWordsIn(key: AyahKey, ranges: Set<IntRange>): Int {
        val ayah = sources.ayahs.first { it.key == key }
        return ayah.groups.count { group -> ranges.any { group.first + 1 in it } }
    }

    private suspend fun letters(query: String): Found =
        (engine.words(query, limit = Int.MAX_VALUE) as AppResult.Success).value.ayahs
            .map { it.key to it.matches.map { r -> r.first..r.last }.toSet() }

    private suspend fun advanced(query: SearchQuery): Found =
        (engine.advanced(query, limit = Int.MAX_VALUE) as AppResult.Success).value.groups
            .flatMap { it.ayahs }.map { it.key to it.matches.map { r -> r.first..r.last }.toSet() }

    private suspend fun compare(query: SearchQuery): List<String> =
        Comparison.problems(query.toString(), advanced(query), oracle.advanced(query))

    private fun report(what: String, problems: List<String>) {
        println("search differential: $what: ${problems.size} problems")
        assertTrue(
            problems.isEmpty(),
            "$what: ${problems.size} problems, first ones:\n" + problems.take(SHOWN).joinToString("\n"),
        )
    }

    private companion object {
        const val SEED = 20261202
        const val SAMPLES = 3000
        const val SHOWN = 30
        const val JUZ = 30
        const val HIZB = 60
    }
}
