package app.albayt.core.quran

import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.FoundForm
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.FoundShape
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay

/**
 * The search of whoever studies (search-rules §11): each word is taken by its own way, and stands to the first as it
 * was asked to. What it counts and lights is the printed word, as the study of a word does (§10).
 */
internal class StudySearchEngine(vocabulary: SearchVocabulary, private val drawn: MushafShapes) {

    private val ayahs = vocabulary.ayahs
    private val typing = ManualSearchEngine(vocabulary, AyahSets(ayahs))
    private val at: Map<AyahKey, Int> = ayahs.withIndex().associate { (a, ayah) -> ayah.key to a }

    /** The words of one match, one typed word or several in a row: as written in [ayah], and as printed. */
    private class Match(val ayah: Int, val written: IntRange, val printed: IntRange)

    fun find(search: StudySearch): StudyFound {
        val asked = search.tidy
        if (asked.first.isBlank) return StudyFound.NOTHING
        val dropped = mutableListOf<String>()
        val first = matches(asked.first, dropped).filter { stands(it, asked.standing) }.groupBy { it.ayah }
        val added = asked.added.take(StudySearch.MOST_WORDS - 1).map { Added(it, matches(it.word, dropped)) }
        val (either, tied) = added.partition { it.tie == WordTie.Either }
        val without = asked.without?.let { word -> matches(word, dropped).mapTo(HashSet()) { it.ayah } }.orEmpty()
        val joined = first.mapNotNull { (a, here) -> joined(a, here, tied) }.associateBy { it.ayah }
        val found = (joined.keys + either.flatMap { it.byAyah.keys })
            .filter { it !in without && ayahs[it].isIn(asked.area) }.sorted()
            .map { a ->
                val others = either.flatMap { it.byAyah[a].orEmpty() }
                val own = joined[a] ?: Joined(a, emptyList(), emptyList(), emptyList())
                Joined(a, own.first + others, own.lit + others, own.beside)
            }
        return StudyFound(
            ayahs = found.map { StudyMatch(lit(it.ayah, it.lit), it.beside.map { (a, words) -> lit(a, words) }) },
            places = found.flatMap { it.first.map(::range).distinct().sortedWith(IN_ORDER) },
            dropped = dropped.distinct(),
        )
    }

    private class Added(word: AddedWord, matches: List<Match>) {
        val tie = word.tie
        val byAyah = matches.groupBy { it.ayah }
    }

    /**
     * An ayah with everything it was asked for: the matches of the [first] word that have it, all that is [lit], and
     * the ayahs [beside] it that hold the second word.
     */
    private class Joined(
        val ayah: Int,
        val first: List<Match>,
        val lit: List<Match>,
        val beside: List<Pair<Int, List<Match>>>,
    )

    /** The ayah [a], where the first word stands at [here], if each of the [added] words stands to it as asked. */
    private fun joined(a: Int, here: List<Match>, added: List<Added>): Joined? {
        // One and the same place of the first word has all that is asked of it.
        val first = here.filter { one -> added.all { it.tie !in BY_PLACE || it.near(one).isNotEmpty() } }
        val lit = mutableListOf<Match>()
        val beside = mutableListOf<Pair<Int, List<Match>>>()
        val all = first.isNotEmpty() && added.filter { it.tie !in BY_PLACE }.all { word ->
            val own = word.byAyah[a].orEmpty()
            val next = if (word.tie == WordTie.NextAyah && own.isEmpty()) neighbours(a, word) else emptyList()
            lit += own
            beside += next
            own.isNotEmpty() || next.isNotEmpty()
        }
        if (!all) return null
        added.filter { it.tie in BY_PLACE }.forEach { word -> first.forEach { lit += word.near(it) } }
        val together = beside.groupBy({ it.first }, { it.second }).map { (b, words) -> b to words.flatten() }
        return Joined(a, first, first + lit, together.sortedBy { it.first })
    }

    private fun Added.near(first: Match): List<Match> = byAyah[first.ayah].orEmpty().filter { other ->
        val steps = steps(first, other)
        when (tie) {
            WordTie.RightAfter -> steps == 1
            else -> steps != 0 && steps in -NEAR..NEAR
        }
    }

    /**
     * How many printed words [other] stands after [first], from the end of one to the start of the next; below zero
     * when it stands before; 0 when they share a word. Two words the Mushaf prints as one are next to each other.
     */
    private fun steps(first: Match, other: Match): Int = when {
        other.written.first > first.written.last -> (other.printed.first - first.printed.last).coerceAtLeast(1)
        first.written.first > other.written.last -> (other.printed.last - first.printed.first).coerceAtMost(-1)
        else -> 0
    }

    private fun neighbours(a: Int, word: Added): List<Pair<Int, List<Match>>> = listOf(a - 1, a + 1)
        .filter { ayahs.getOrNull(it)?.key?.surah == ayahs[a].key.surah }
        .mapNotNull { b -> word.byAyah[b]?.let { b to it } }

    private fun stands(match: Match, standing: WordStanding) = when (standing) {
        WordStanding.Anywhere -> true
        WordStanding.First -> match.printed.first == 0
        WordStanding.Last -> match.printed.last == ayahs[match.ayah].groups.lastIndex
    }

    private fun matches(word: SoughtWord, dropped: MutableList<String>): List<Match> {
        if (word.way == WordWay.AsDrawn) {
            val typed = QueryWords.of(word.text).also { dropped += it.dropped }
            return inARow(typed.raw.map(drawn::places)).map { (a, printed) ->
                val groups = ayahs[a].groups
                Match(a, groups[printed.first].first..groups[printed.last].last, printed)
            }
        }
        val typed = typing.inARow(word.text, word.way).also { dropped += it.dropped }
        return inARow(typed.places).map { (a, written) ->
            val groups = ayahs[a].groups
            val from = groups.indexOfFirst { written.first in it }
            val to = groups.indexOfFirst { written.last in it }
            Match(a, written, from..to)
        }
    }

    /** Where a word of the first set is followed by one of the second, and so on, each right after the other. */
    private fun inARow(sets: List<Set<Long>>): List<Pair<Int, IntRange>> = sets.firstOrNull().orEmpty().mapNotNull {
        val a = SearchVocabulary.ayahOf(it)
        val w = SearchVocabulary.wordOf(it)
        val all = sets.indices.all { j -> SearchVocabulary.place(a, w + j) in sets[j] }
        if (all) a to (w until w + sets.size) else null
    }

    private fun range(match: Match): WordRange {
        val ayah = ayahs[match.ayah]
        val last = ayah.groups[match.printed.last].last
        return WordRange(ayah.key, ayah.groups[match.printed.first].first + 1, last + 1)
    }

    private fun lit(a: Int, matches: List<Match>): AyahMatch {
        val runs = mutableListOf<WordRange>()
        matches.map(::range).sortedWith(IN_ORDER).forEach { range ->
            val last = runs.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                runs[runs.lastIndex] = last.copy(last = maxOf(last.last, range.last))
            } else {
                runs += range
            }
        }
        return AyahMatch(ayahs[a].key, runs)
    }

    fun groups(places: List<WordRange>): FoundGroups {
        val printed = places.map { place ->
            val a = at.getValue(place.key)
            a to ayahs[a].groups.indices.filter { ayahs[a].groups[it].first + 1 in place.first..place.last }
        }
        val forms = places.indices.groupBy { i -> printed[i].let { (a, words) -> words.map(ayahs[a]::studyWord) } }
            .map { (words, its) -> FoundForm(words, its.map(places::get)) }
        val shapes = places.indices
            .groupBy { i -> printed[i].let { (a, words) -> words.joinToString(" ") { drawn.core(a, it) } } }
            .map { (letters, its) -> FoundShape(WrittenShapes.drawn(letters), its.map(places::get)) }
        return FoundGroups(
            forms.sortedWith(
                compareByDescending<FoundForm> { it.places.size }.thenBy { it.words.joinToString { w -> w.code } },
            ),
            shapes.sortedWith(compareByDescending<FoundShape> { it.places.size }.thenBy { it.letters }),
        )
    }

    fun writings(text: String): List<MushafWriting> {
        val word = SoughtWord(text, WordWay.AsTyped)
        if (word.isBlank) return emptyList()
        return matches(word, mutableListOf())
            .groupingBy { match -> match.printed.joinToString(" ") { drawn.whole(match.ayah, it) } }.eachCount()
            .map { (letters, count) -> MushafWriting(WrittenShapes.drawn(letters), count) }
            .sortedWith(compareByDescending(MushafWriting::places).thenBy { it.letters })
    }

    private companion object {
        /** «حتى خمس كلمات». */
        const val NEAR = 5

        /** The ties that hold between two places, and not between an ayah and a word. */
        val BY_PLACE = setOf(WordTie.RightAfter, WordTie.Near)

        val IN_ORDER = compareBy<WordRange>({ it.first }, { it.last })
    }
}
