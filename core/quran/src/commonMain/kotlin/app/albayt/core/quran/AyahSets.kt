package app.albayt.core.quran

import app.albayt.core.model.SearchArea
import app.albayt.core.model.WordRange

/** What both searches do with the words they found: the ayahs that hold them, together or in a row. */
internal class AyahSets(private val ayahs: List<IndexedAyah>) {

    /** Runs of adjacent words, the i-th word in the i-th set: ayah index → highlighted word indices. */
    fun adjacent(sets: List<Set<Long>>): Map<Int, Set<Int>> {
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
    fun together(sets: List<Set<Long>>, all: Boolean): Map<Int, Set<Int>> {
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

    fun inScope(found: Map<Int, Set<Int>>, scope: SearchScope): Map<Int, Set<Int>> =
        found.filterKeys { ayahs[it].isIn(scope) }

    /**
     * How many printed words [found] lights: a call joined to its word, «يَٰقَوْمِ», is one place (search-rules §10).
     */
    fun places(found: Map<Int, Set<Int>>): Int = found.entries.sumOf { (a, words) ->
        ayahs[a].groups.count { group -> group.any { it in words } }
    }

    /** Highlighted word indices as merged 1-based ranges, ayahs in Mushaf order. */
    fun matches(found: Map<Int, Set<Int>>): List<AyahMatch> = found.keys.sorted().map { a ->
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
}

/** A query's words in search form ([words], at most ten), as typed ([raw]), and those past the limit ([dropped]). */
internal class QueryWords private constructor(
    val words: List<String>,
    val raw: List<String>,
    val dropped: List<String>,
) {
    companion object {
        private const val MAX_WORDS = 10
        private val WHITESPACE = Regex("\\s+")

        /** One letter is enough: ص، ق and ن are whole words (search-rules §3). */
        const val MIN_LETTERS = 1

        fun of(text: String): QueryWords {
            val typed = text.trim().split(WHITESPACE).filter { QuranText.searchForm(it).isNotEmpty() }
            val raw = typed.take(MAX_WORDS)
            return QueryWords(raw.map(QuranText::searchForm), raw, typed.drop(MAX_WORDS))
        }
    }
}

/** Places in the order they are added; plain numbers, since the Quran's 77,000 words are added four times over. */
internal class Places {
    private var values = LongArray(START)
    private var size = 0

    fun add(place: Long) {
        if (size == values.size) values = values.copyOf(size * 2)
        values[size++] = place
    }

    fun addTo(set: MutableSet<Long>) {
        for (i in 0 until size) set.add(values[i])
    }

    private companion object {
        const val START = 4
    }
}

internal fun HashMap<String, Places>.add(key: String, place: Long) = getOrPut(key) { Places() }.add(place)

internal fun IndexedAyah.isIn(area: SearchArea): Boolean = when (area) {
    SearchArea.WholeQuran -> true
    is SearchArea.Surahs -> key.surah in area.numbers
    is SearchArea.Juz -> juz == area.number
    is SearchArea.Hizb -> hizb == area.number
    is SearchArea.Ayahs -> !key.isBefore(area.from) && !area.to.isBefore(key)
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
