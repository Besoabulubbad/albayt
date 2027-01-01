package app.albayt.core.quran.search

import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Neighbour
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordSide
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test

/**
 * Words together (docs/specs/search-rules.md §12) over the whole Quran: what stands beside every form, counted a second
 * time from the source files, and every ayah like every other, found a second time by another way.
 */
class WordsTogetherProof : StudySearchSuite() {

    /** A printed word as the files have it: its form, or its writing where they name none. */
    private val printed: List<List<Neighbour>> by lazy {
        sources.ayahs.map { ayah ->
            ayah.groups.indices.map { m ->
                val form = ayah.names[m]?.let { text ->
                    val name = if (text.getOrNull(1) == 'ّ') text.take(1) + text.drop(2) else text
                    StudyWord.Form(name, ayah.roots[m]?.filterNot(Char::isWhitespace))
                }
                form?.let(Neighbour::Word) ?: Neighbour.Letters(expected.shape(ayah.mushaf.getValue(m)))
            }
        }
    }

    private val places: Map<StudyWord.Form, List<Pair<Int, Int>>> by lazy {
        printed.flatMapIndexed { a, words ->
            words.mapIndexedNotNull { m, word -> (word as? Neighbour.Word)?.let { it.form to (a to m) } }
        }.groupBy({ it.first }, { it.second })
    }

    private fun range(a: Int, m: Int) = sources.ayahs[a].let { ayah ->
        WordRange(ayah.key, ayah.groups[m].first + 1, ayah.groups[m].last + 1)
    }

    /** What stands on [side] of a place, with where it stands: an ayah's edge stands nowhere. */
    private fun beside(side: WordSide, a: Int, m: Int): List<Pair<Neighbour, WordRange?>> = when (side) {
        WordSide.Before, WordSide.After -> {
            val next = if (side == WordSide.Before) m - 1 else m + 1
            val word = printed[a].getOrNull(next)
            listOf(if (word == null) Neighbour.Edge to null else word to range(a, next))
        }
        WordSide.With -> printed[a].mapIndexedNotNull { i, word ->
            val rooted = word is Neighbour.Word && word.form.root != null && word != printed[a][m]
            if (rooted) word to range(a, i) else null
        }
    }

    private class Stands(val places: MutableMap<WordRange, MutableSet<WordRange>> = LinkedHashMap())

    private fun expected(form: StudyWord.Form, side: WordSide): Map<Neighbour, Stands> {
        val stands = HashMap<Neighbour, Stands>()
        places.getValue(form).forEach { (a, m) ->
            beside(side, a, m).forEach { (word, where) ->
                val lit = stands.getOrPut(word, ::Stands).places.getOrPut(range(a, m), ::HashSet)
                if (where != null) lit += where
            }
        }
        return stands
    }

    @Suppress("NestedBlockDepth") // every row of every list of every form
    @Test
    fun `what stands beside every form is counted as the files have it and each row opens its places`() {
        val problems = mutableListOf<String>()
        var rows = 0
        var opened = 0
        places.forEach { (form, all) ->
            val found = runBlocking { study.neighboursOf(form).value() }
            WordSide.entries.forEach { side ->
                val stands = expected(form, side)
                val listed = found.of(side)
                rows += listed.size
                val counts = stands.mapValues { (_, one) ->
                    if (side == WordSide.With) one.places.keys.distinctBy { it.key }.size else one.places.size
                }
                if (listed.size != counts.size || listed.associate { it.word.by to it.count } != counts) {
                    problems += "$side «${form.name}» ${form.root}"
                }
                if (listed.map { it.count } != listed.map { it.count }.sortedDescending()) problems += "order $form"
                if (side != WordSide.With && listed.sumOf { it.count } != all.size) problems += "the sum of $form"
                // A form of a thousand places has as many neighbours: the ones a list begins with stand for them.
                val asked = if (side == WordSide.With && all.size > MANY) listed.take(SOME) else listed
                opened += asked.size
                asked.forEach { if (!opens(it, stands.getValue(it.word.by))) problems += "the places of ${it.word}" }
            }
        }
        report("${places.size} forms, $rows rows, $opened of them opened", problems)
    }

    private fun opens(row: NeighbourCount, stands: Stands): Boolean {
        val found = runBlocking { study.placesOf(row.word).value() }
        val light = found.places.associateWith { found.lit(it).toSet() }
        return found.places.toSet() == stands.places.keys && found.places.size == stands.places.size &&
            light == stands.places.mapValues { (place, lit) -> lit + place } && StudyWord.of(row.word.code) == row.word
    }

    /** The rows that are drawn, each against the search that asks the same of the two words. */
    @Test
    fun `the first of every list are what the search finds of the two words`() {
        val problems = mutableListOf<String>()
        var asked = 0
        val at = sources.ayahs.indices.associateBy { sources.ayahs[it].key }
        fun form(place: WordRange, by: Int): Neighbour? {
            val a = at.getValue(place.key)
            val groups = sources.ayahs[a].groups
            return printed[a].getOrNull(groups.indexOfFirst { place.first - 1 in it } + by)
        }
        places.keys.forEach { form ->
            val found = runBlocking { study.neighboursOf(form).value() }
            (found.after.take(DRAWN) + found.with.take(DRAWN)).forEach { row ->
                val by = (row.word.by as? Neighbour.Word)?.form ?: return@forEach
                asked++
                val tie = if (row.word.side == WordSide.After) WordTie.RightAfter else WordTie.SameAyah
                val search = StudySearch(typed(form), listOf(AddedWord(typed(by), tie)))
                val mine = runBlocking { study.placesOf(row.word).value() }.places.toSet()
                val theirs = find(search).places.filterTo(HashSet()) { place ->
                    form(place, 0) == Neighbour.Word(form) && when (row.word.side) {
                        WordSide.After -> form(place, 1) == row.word.by
                        else -> row.word.by in printed[at.getValue(place.key)]
                    }
                }
                if (mine != theirs) problems += "${row.word}: ${mine.size}, not ${theirs.size}"
            }
        }
        report("$asked pairs", problems)
    }

    /** A form as it is typed: its letters, without their marks. */
    private fun typed(form: StudyWord.Form): SoughtWord = places.getValue(form).first().let { (a, m) ->
        SoughtWord(sources.ayahs[a].lemmas.getValue(m).filterNot(Char::isWhitespace), WordWay.AllForms)
    }

    @Test
    fun `two words part the ayahs in three lists that share none and are together every ayah of either`() {
        val random = Random(SEED)
        val frequent = places.entries.sortedByDescending { it.value.size }.take(MANY).map { it.key }
        val pairs = List(PAIRS) { frequent.random(random) to frequent.random(random) } +
            List(PAIRS) { places.keys.random(random) to places.keys.random(random) }
        val ways = listOf(WordWay.AllForms, WordWay.Root, WordWay.AsTyped)
        fun ayahs(search: StudySearch) = find(search).ayahs.map { it.match.key }
        val problems = pairs.flatMap { (one, other) ->
            val way = ways.random(random)
            val (first, second) = typed(one).copy(way = way) to typed(other).copy(way = way)
            val together = ayahs(StudySearch(first, listOf(AddedWord(second))))
            val alone = ayahs(StudySearch(first, without = second))
            val left = ayahs(StudySearch(second, without = first))
            val either = ayahs(StudySearch(first, listOf(AddedWord(second, WordTie.Either))))
            val all = together + alone + left
            listOfNotNull(
                "$first and $second".takeIf { all.size != all.toSet().size || all.toSet() != either.toSet() },
                "$first alone".takeIf { ayahs(StudySearch(first)).toSet() != (together + alone).toSet() },
                "$second alone".takeIf { ayahs(StudySearch(second)).toSet() != (together + left).toSet() },
            )
        }
        report("${pairs.size} pairs", problems)
    }

    // The ayahs alike

    private val words: List<List<String>> by lazy {
        sources.ayahs.map { ayah -> ayah.tokens.map(OracleText::normalise) }
    }

    /** Where each four words in a row stand: the ayah, and the first of them. */
    private val fours: Map<List<String>, List<Pair<Int, Int>>> by lazy {
        words.flatMapIndexed { a, ayah -> ayah.windowed(LEAST).mapIndexed { i, four -> four to (a to i) } }
            .groupBy({ it.first }, { it.second })
    }

    @Test
    fun `the ayahs like every ayah are those that share four words in a row with it`() {
        val problems = mutableListOf<String>()
        var alike = 0
        sources.ayahs.forEachIndexed { a, ayah ->
            val found = runBlocking { study.ayahsLike(ayah.key).value() }
            val own = HashSet<Int>()
            val theirs = HashMap<Int, MutableSet<Int>>()
            words[a].windowed(LEAST).forEachIndexed { i, four ->
                val elsewhere = fours.getValue(four).filter { it.first != a }
                if (elsewhere.isNotEmpty()) own += i until i + LEAST
                elsewhere.forEach { (b, j) -> theirs.getOrPut(b, ::HashSet) += j until j + LEAST }
            }
            if (found.shared.words() != own) problems += "what ${ayah.key} shares"
            if (found.ayahs.associate { it.key to it.shared.words() } != theirs.mapKeys { sources.ayahs[it.key].key }) {
                problems += "the ayahs like ${ayah.key}"
            }
            val longest = theirs.keys.associate { b -> sources.ayahs[b].key to longest(a, b) }
            val order = longest.entries.sortedWith(
                compareByDescending<Map.Entry<AyahKey, Int>> { it.value }
                    .thenBy { it.key.surah }.thenBy { it.key.ayah },
            )
            if (found.ayahs.map { it.key to it.longest } != order.map { it.key to it.value }) {
                problems += "the order of those like ${ayah.key}"
            }
            alike += found.ayahs.size
        }
        report("${sources.ayahs.size} ayahs with $alike like them", problems)
    }

    private fun List<WordRange>.words(): Set<Int> = flatMapTo(HashSet()) { it.first - 1 until it.last }

    /** The longest run that two ayahs share, by trying every pair of beginnings. */
    private fun longest(a: Int, b: Int): Int = words[a].indices.maxOf { i ->
        words[b].indices.maxOf { j -> shared(words[a], i, words[b], j) }
    }

    private fun shared(one: List<String>, i: Int, other: List<String>, j: Int): Int {
        var n = 0
        while (i + n < one.size && j + n < other.size && one[i + n] == other[j + n]) n++
        return n
    }

    @Test
    fun `every run that ayahs share is listed once with all its places`() {
        val problems = mutableListOf<String>()
        val runs = runsOfTwo()
        val listed = runBlocking { study.sharedRuns().value() }
        val at = sources.ayahs.indices.associateBy { sources.ayahs[it].key }
        fun said(place: WordRange) = words[at.getValue(place.key)].subList(place.first - 1, place.last)
        val texts = listed.map { said(it.word.at) }
        if (texts.size != texts.toSet().size) problems += "a run twice"
        if (texts.toSet() != runs) problems += "the runs: ${texts.size}, not ${runs.size}"
        if (listed != listed.sortedWith(ORDER)) problems += "the order"
        listed.zip(texts).forEach { (run, text) ->
            val expected = fours.getValue(text.take(LEAST))
                .filter { (a, i) -> i + text.size <= words[a].size && words[a].subList(i, i + text.size) == text }
                .map { (a, i) -> WordRange(sources.ayahs[a].key, i + 1, i + text.size) }
            val found = runBlocking { study.placesOf(run.word).value() }.places
            if (found != expected) problems += "the places of ${run.word}"
            if (run.ayahs != expected.distinctBy { it.key }.size) problems += "the count of ${run.word}"
            if (StudyWord.of(run.word.code) != run.word) problems += "the code of ${run.word}"
        }
        report("${listed.size} runs", problems)
    }

    /** Every run that two ayahs share: it goes as far as they agree on both sides. */
    private fun runsOfTwo(): Set<List<String>> {
        val runs = HashSet<List<String>>()
        fours.values.forEach { places ->
            places.forEachIndexed { n, (a, i) ->
                places.drop(n + 1).filter { it.first != a }.forEach { (b, j) ->
                    val begins = i == 0 || j == 0 || words[a][i - 1] != words[b][j - 1]
                    if (begins) runs += words[a].subList(i, i + shared(words[a], i, words[b], j)).toList()
                }
            }
        }
        return runs
    }

    private companion object {
        const val LEAST = 4
        const val MANY = 200
        const val SOME = 20
        const val DRAWN = 3
        const val PAIRS = 1500
        const val SEED = 20270102
        val ORDER = compareByDescending<SharedRun> { it.word.words }
            .thenBy { it.word.at.key.surah }.thenBy { it.word.at.key.ayah }.thenBy { it.word.at.first }
    }
}
