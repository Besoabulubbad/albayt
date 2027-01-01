package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch
import java.text.Normalizer

/** What an ayah should answer with: its lit printed words, those that are places, and the ayahs beside it. */
internal data class StudyExpected(
    val ayah: Int,
    val lit: Set<Int>,
    val places: Set<IntRange>,
    val beside: Map<Int, Set<Int>>,
)

/**
 * The search of whoever studies (docs/specs/search-rules.md §11) written a second time, without the engine's code. The
 * engine starts from the places of the words; this one goes through the ayahs, and asks each what was asked.
 */
internal class StudyOracle(private val sources: QuranSources, private val smart: SmartOracle) {

    private val ayahs = sources.ayahs

    /** A word's letters, by the standard's own composition of a hamza with the letter under it. */
    fun shape(word: String): String = shapes.getOrPut(word) {
        val letters = word.replace(Regex("[\\p{Mn}\u06E5\u06E6\u06DE\u06E9 &&[^\u0654\u0655]]"), "")
            .replace(Regex("ـ(?![\u0654\u0655])"), "")
        // A hamza on a letter that carries none stands by itself, on a stroke of its own.
        Normalizer.normalize(letters, Normalizer.Form.NFC).replace(Regex("(?<!ـ)([\u0654\u0655])"), "ـ$1")
    }
    private val shapes = HashMap<String, String>()

    /**
     * The word's own letters. One written word of one form has them once: as it is cut in most of its places, and the
     * longer of two that are even.
     */
    fun core(a: Int, m: Int): String = cores.getValue(written(a, m)).first()

    private fun written(a: Int, m: Int) =
        listOf(
            ayahs[a].names[m]?.replaceFirst(Regex("^(.)ّ"), "$1"),
            ayahs[a].roots[m],
            shape(ayahs[a].mushaf.getValue(m)),
        )

    private val cores by lazy {
        ayahs.flatMapIndexed { a, ayah -> ayah.groups.indices.map { m -> written(a, m) to cut(a, m) } }
            .groupBy({ it.first }, { it.second }).mapValues { (_, cuts) ->
                val most = cuts.groupingBy { it }.eachCount()
                most.keys.sortedWith(compareByDescending<String> { most[it] }.thenByDescending { it.length })
            }
    }

    /** Where a word's stem's letters are first found in it, each alif and each ya taken for one. */
    private fun cut(a: Int, m: Int): String {
        val whole = shape(ayahs[a].mushaf.getValue(m))
        val stem = ayahs[a].stems[m]?.let(::shape) ?: return whole
        return listOf(stem, stem.filter { it != 'ى' }).firstNotNullOfOrNull { letters ->
            val pattern = letters.replace("ـٔ", "ء").map { letter ->
                when (letter) {
                    'ا', 'ٱ' -> "[اٱ]"
                    'ي', 'ى' -> "[يى]"
                    'ء' -> "(?:ء|ـٔ)"
                    else -> Regex.escape(letter.toString())
                }
            }
            if (pattern.isEmpty()) null else Regex(pattern.joinToString("")).find(whole)?.value
        } ?: whole
    }

    /** «كما رُسمت»: [word], a shape, is a typed one with no more than attached letters before it. */
    fun drawnSo(typed: String, word: String): Boolean {
        val q = shape(typed)
        val own = pattern(q)
        val front = "(?:[وفبكلس]|و[بكلس]|ف[بكلسو]|لب)?"
        val afterLam = if (Regex("[اٱ]ل.+").matches(q)) "|(?:[وفب]?ل)" + pattern(q.drop(1)) else ""
        // A word of one letter is a whole word and nothing else.
        return if (q.length == 1) Regex(own).matches(word) else Regex("$front$own$afterLam").matches(word)
    }

    private fun pattern(shape: String) = shape.replace("ـٔ", "ٔ").map { letter ->
        when (letter) {
            'ا' -> "[اٱأإآ]"
            'ء' -> "(?:ء|ـٔ)"
            'ٔ' -> "ـٔ"
            else -> Regex.escape(letter.toString())
        }
    }.joinToString("")

    private val distinctShapes: Map<String, List<Pair<Int, Int>>> by lazy {
        ayahs.flatMapIndexed { a, ayah -> ayah.groups.indices.map { m -> shape(ayah.mushaf.getValue(m)) to (a to m) } }
            .groupBy({ it.first }, { it.second })
    }

    private val drawn = HashMap<String, Set<Pair<Int, Int>>>()

    /** Per ayah, the matches of a typed word or phrase: each the written words it is, and the printed ones. */
    private fun matches(word: SoughtWord): Map<Int, List<Pair<IntRange, IntRange>>> = when (word.way) {
        WordWay.AsDrawn -> {
            val typed = word.text.trim().split(Regex("\\s+")).filter { OracleText.normalise(it).isNotEmpty() }.take(MAX)
            val sets = typed.map { one ->
                drawn.getOrPut(one) {
                    distinctShapes.filterKeys { drawnSo(one, it) }.values.flatten().toSet()
                }
            }
            rows(sets) { a -> ayahs[a].groups.size }.mapValues { (a, rows) ->
                rows.map { ayahs[a].groups[it.first].first..ayahs[a].groups[it.last].last to it }
            }
        }
        else -> {
            val query = ManualQuery(
                word.text,
                WordsMatch.Phrase,
                when (word.way) {
                    WordWay.AllForms -> WordForms.AllForms
                    WordWay.Root -> WordForms.Root
                    else -> WordForms.AsTyped
                },
                exactMarks = word.way == WordWay.Marked,
            )
            val sets = smart.typedWords(word.text, query).map { one ->
                val taa = one.replace(Regex("\\p{Mn}"), "").endsWith("ة")
                (if (taa) withTaa(one, word.way) else null) ?: smart.byChoice(one, query, phrase = true).first
            }
            rows(sets) { a -> ayahs[a].tokens.size }.mapValues { (a, rows) ->
                rows.map { row -> row to printedOf(a, row.first)..printedOf(a, row.last) }
            }
        }
    }

    /** A typed ة is a ة or a ت, wherever a word written so is found at all. */
    private fun withTaa(word: String, way: WordWay): Set<Pair<Int, Int>>? {
        val q = OracleText.normalise(word)
        val ending = Regex("[ةت]\\p{Mn}*$")
        fun written(found: Set<Pair<Int, Int>>) =
            found.filter { (a, w) -> ending.containsMatchIn(ayahs[a].tokens[w]) }.toSet().ifEmpty { found }
        return when (way) {
            WordWay.AsTyped -> written(smart.byW1(q))
            WordWay.AllForms -> smart.w3From(q, written(smart.byW2(q)))
            WordWay.Root -> if (smart.isRoot(word)) null else smart.w4From(smart.w3From(q, written(smart.byW2(q))))
            else -> null
        }
    }

    private fun printedOf(a: Int, w: Int) = ayahs[a].groups.indexOfFirst { w in it }

    private fun rows(sets: List<Set<Pair<Int, Int>>>, size: (Int) -> Int): Map<Int, List<IntRange>> =
        sets.firstOrNull().orEmpty().map { it.first }.distinct().associateWith { a ->
            (0..size(a) - sets.size).filter { i -> sets.withIndex().all { (j, set) -> (a to i + j) in set } }
                .map { it..it + sets.lastIndex }
        }.filterValues { it.isNotEmpty() }

    /** How far apart two matches are in printed words: the words of one that are not of the other. */
    private fun follows(one: Pair<IntRange, IntRange>, next: Pair<IntRange, IntRange>, within: Int): Boolean =
        (one.first.last + 1..one.first.last + LONGEST).any { it == next.first.first } &&
            (next.second.first - one.second.last in 0..within)

    fun find(search: StudySearch): List<StudyExpected> {
        val first = matches(search.first)
        val added = search.added.filter { it.word.text.isNotBlank() }.map { it.tie to matches(it.word) }
        val without = search.without?.let(::matches).orEmpty()
        return ayahs.indices.mapNotNull { a ->
            if (a in without || !inArea(a, search.area)) return@mapNotNull null
            val last = ayahs[a].groups.lastIndex
            val own = first[a].orEmpty().filter { (_, printed) ->
                when (search.standing) {
                    WordStanding.Anywhere -> true
                    WordStanding.First -> 0 in printed
                    WordStanding.Last -> last in printed
                }
            }
            answer(a, own, added)
        }
    }

    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth") // the rules in one place, as §11 says them in one page
    private fun answer(
        a: Int,
        own: List<Pair<IntRange, IntRange>>,
        added: List<Pair<WordTie, Map<Int, List<Pair<IntRange, IntRange>>>>>,
    ): StudyExpected? {
        val lit = mutableSetOf<Int>()
        val places = mutableSetOf<IntRange>()
        val beside = mutableMapOf<Int, MutableSet<Int>>()
        val next = { b: Int -> ayahs.getOrNull(b)?.key?.surah == ayahs[a].key.surah }
        val whole = added.filter { it.first == WordTie.SameAyah || it.first == WordTie.NextAyah }
        val holds = whole.all { (tie, its) ->
            a in its || (tie == WordTie.NextAyah && listOf(a - 1, a + 1).any { next(it) && it in its })
        }
        val here = own.filter { one ->
            added.all { (tie, its) ->
                when (tie) {
                    WordTie.RightAfter -> its[a].orEmpty().any { follows(one, it, 1) }
                    WordTie.Near -> its[a].orEmpty().any { follows(one, it, NEAR) || follows(it, one, NEAR) }
                    else -> true
                }
            }
        }
        if (holds && here.isNotEmpty()) {
            here.forEach { places += it.second }
            added.forEach { (tie, its) ->
                its[a].orEmpty().filter { other ->
                    when (tie) {
                        WordTie.RightAfter -> here.any { follows(it, other, 1) }
                        WordTie.Near -> here.any { follows(it, other, NEAR) || follows(other, it, NEAR) }
                        WordTie.Either -> false
                        else -> true
                    }
                }.forEach { lit += it.second }
                if (tie == WordTie.NextAyah && a !in its) {
                    listOf(a - 1, a + 1).filter(next).forEach { b ->
                        its[b]?.forEach { beside.getOrPut(b, ::mutableSetOf) += it.second }
                    }
                }
            }
        }
        added.filter { it.first == WordTie.Either }.forEach { (_, its) -> its[a]?.forEach { places += it.second } }
        places.forEach { lit += it }
        return if (places.isEmpty()) null else StudyExpected(a, lit, places, beside)
    }

    private fun inArea(a: Int, area: SearchArea): Boolean {
        val ayah = ayahs[a]
        fun order(key: AyahKey) = key.surah * 1000 + key.ayah
        return when (area) {
            SearchArea.WholeQuran -> true
            is SearchArea.Surahs -> area.numbers.any { it == ayah.key.surah }
            is SearchArea.Juz -> ayah.juz == area.number
            is SearchArea.Hizb -> ayah.hizb == area.number
            is SearchArea.Ayahs -> order(ayah.key) in order(area.from)..order(area.to)
        }
    }

    private companion object {
        const val MAX = 10
        const val NEAR = 5
        const val LONGEST = 300
    }
}
