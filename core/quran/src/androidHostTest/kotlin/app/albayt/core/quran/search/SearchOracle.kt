package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import app.albayt.core.quran.Join
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchTerm
import app.albayt.core.quran.TermMode

/** What a search found: per ayah, in result order, the content-word ranges highlighted (1-based, inclusive). */
internal typealias Found = List<Pair<AyahKey, Set<IntRange>>>

/**
 * A deliberately plain re-implementation of the search, from docs/specs/search-rules.md and the raw sources, used
 * only to check the engine. It keeps a few lookup tables so the exhaustive suites finish in minutes, but every answer
 * is the obvious one. Today it covers the engine's current modes (letters, phrase, root, lemma, joins and scopes); the
 * v8 ladder is added with the engine.
 */
internal class SearchOracle(
    private val sources: QuranSources = QuranSources.instance,
    private val normalise: (String) -> String = OracleText::normalise,
) {
    private val ayahs = sources.ayahs
    private val forms: List<List<String>> = ayahs.map { a -> a.tokens.map(normalise) }
    private val joined: List<String> = forms.map { it.joinToString(" ") }

    /** Every (ayah index, word index) where a normalised word stands. */
    private val wordAt: Map<String, List<Pair<Int, Int>>> =
        forms.flatMapIndexed { a, words -> words.mapIndexed { w, form -> form to (a to w) } }
            .groupBy({ it.first }, { it.second })

    /** Every (ayah index, Mushaf word) with this normalised root or lemma. */
    private val rootAt = mushafIndex { it.roots }
    private val lemmaAt = mushafIndex { it.lemmas }

    private fun mushafIndex(of: (QuranSources.OracleAyah) -> Map<Int, String>): Map<String, List<Pair<Int, Int>>> =
        ayahs.flatMapIndexed { a, ayah ->
            of(ayah).map { (m, value) -> normalise(value.filterNot(Char::isWhitespace)) to (a to m) }
        }.groupBy({ it.first }, { it.second })

    /** «كلمة»: the query's letters (words joined by one space) anywhere, also across words; every occurrence. */
    fun letters(query: String): Found = collect(letterRanges(query, ayahs.indices))

    fun advanced(query: SearchQuery): Found {
        val scoped = ayahs.indices.filter { ayahs[it].isIn(query.scope) }.toSet()
        var result: Map<Int, Set<IntRange>>? = null
        for (term in query.terms) {
            val found = term(term, scoped) ?: continue
            val current = result.orEmpty()
            result = when (if (result == null) Join.Or else term.join) {
                Join.Or -> (current.keys + found.keys).associateWith { current[it].orEmpty() + found[it].orEmpty() }
                Join.And -> current.filterKeys { it in found }.mapValues { (k, v) -> v + found.getValue(k) }
                Join.Not -> current.filterKeys { it !in found }
            }
        }
        return collect(result.orEmpty())
    }

    /** One term's matches among the [scoped] ayahs (by index); null when the term has no words and is skipped. */
    private fun term(term: SearchTerm, scoped: Set<Int>): Map<Int, Set<IntRange>>? {
        val words = words(term.text)
        if (words.isEmpty()) return null
        return when (term.mode) {
            TermMode.Letters -> letterRanges(term.text, scoped)
            TermMode.Phrase -> wordAt[words.first()].orEmpty()
                .filter { (a, w) -> a in scoped && w + words.size <= forms[a].size }
                .filter { (a, w) -> forms[a].subList(w, w + words.size) == words }
                .groupBy({ it.first }, { (_, w) -> w + 1..w + words.size })
                .mapValues { it.value.toSet() }
            TermMode.Root -> mushafRanges(rootAt[normalise(term.text.filterNot(Char::isWhitespace))], scoped)
            TermMode.Lemma -> mushafRanges(lemmaAt[words.joinToString("")], scoped)
        }
    }

    private fun letterRanges(query: String, among: Iterable<Int>): Map<Int, Set<IntRange>> {
        val wanted = words(query).joinToString(" ")
        if (wanted.isEmpty()) return emptyMap()
        return among.mapNotNull { a ->
            val text = joined[a]
            val starts = generateSequence(text.indexOf(wanted).takeIf { it >= 0 }) { prev ->
                text.indexOf(wanted, prev + 1).takeIf { it >= 0 }
            }
            val ranges = starts.map { s -> wordOf(text, s) + 1..wordOf(text, s + wanted.length - 1) + 1 }.toSet()
            ranges.takeIf { it.isNotEmpty() }?.let { a to it }
        }.toMap()
    }

    private fun mushafRanges(at: List<Pair<Int, Int>>?, scoped: Set<Int>): Map<Int, Set<IntRange>> =
        at.orEmpty().filter { it.first in scoped }.groupBy({ it.first }) { (a, m) ->
            ayahs[a].groups[m].first + 1..ayahs[a].groups[m].last + 1
        }.mapValues { it.value.toSet() }

    /** Ayah indices are in Mushaf order, so sorting them gives the result order. */
    private fun collect(found: Map<Int, Set<IntRange>>): Found =
        found.keys.sorted().map { ayahs[it].key to found.getValue(it) }

    fun words(query: String) = query.trim().split(Regex("\\s+")).map(normalise).filter { it.isNotEmpty() }

    /** The 0-based word holding character [offset] of words joined by single spaces. */
    private fun wordOf(text: String, offset: Int) = text.substring(0, offset).count { it == ' ' }

    private fun QuranSources.OracleAyah.isIn(scope: SearchScope): Boolean = when (scope) {
        SearchScope.Quran -> true
        is SearchScope.Surah -> key.surah == scope.number
        is SearchScope.Juz -> juz == scope.number
        is SearchScope.Hizb -> hizb == scope.number
        is SearchScope.Range -> !before(key, scope.from) && !before(scope.to, key)
        SearchScope.Meccan -> meccan
        SearchScope.Medinan -> !meccan
    }

    private fun before(a: AyahKey, b: AyahKey) = a.surah < b.surah || (a.surah == b.surah && a.ayah < b.ayah)
}
