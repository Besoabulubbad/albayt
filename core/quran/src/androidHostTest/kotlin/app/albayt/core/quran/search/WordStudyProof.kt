package app.albayt.core.quran.search

import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.getOrNull
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudyWord
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.QuranDatabaseProvider
import app.albayt.core.quran.SqlQuranStudy
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.newTestStorage
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The study of a word (docs/specs/search-rules.md §10; design v10, STUDY.md §5.7) over the whole Quran: what each of
 * its counts must be is counted here a second time from the source files, and held against the search as well.
 */
class WordStudyProof : ManualSearchSuite() {

    private val study by lazy { SqlQuranStudy(QuranDatabaseProvider(newTestStorage()), DefaultDispatcherProvider()) }

    /** Every printed word with what the files say of it: its root, its form's name, its form's letters. */
    private class Printed(val key: AyahKey, val at: Int, val root: String?, val name: String?, val letters: String?) {
        val place = key to at
    }

    private val printed: List<Printed> by lazy {
        sources.ayahs.flatMap { ayah ->
            ayah.groups.indices.map { m ->
                // A shadda on a name's first letter is the article's doing, and is not of the name.
                val name = ayah.names[m]?.let { if (it.getOrNull(1) == 'ّ') it.take(1) + it.drop(2) else it }
                val letters = ayah.lemmas[m]?.let { OracleText.normalise(it.filterNot(Char::isWhitespace)) }
                Printed(ayah.key, m, ayah.roots[m]?.filterNot(Char::isWhitespace), name, letters)
            }
        }
    }

    private val groups by lazy { sources.ayahs.associate { it.key to it.groups } }

    /** Where the study says [word] is, as printed words. */
    private fun placesOf(word: StudyWord): List<Pair<AyahKey, Int>> =
        runBlocking { study.placesOf(word) }.getOrNull()?.places.orEmpty().map { range ->
            val group = groups.getValue(range.key).indexOfFirst { range.first - 1 in it }
            check(groups.getValue(range.key)[group].last == range.last - 1) { "$range is not one printed word" }
            range.key to group
        }

    @Test
    fun `every form has exactly the words the files give it`() {
        val problems = mutableListOf<String>()
        val forms = printed.filter { it.name != null }.groupBy { it.name!! to it.root }
        forms.forEach { (form, words) ->
            val found = placesOf(StudyWord.Form(form.first, form.second))
            if (found != words.map { it.place }) problems += "«${form.first}» of ${form.second}: ${found.size}"
        }
        report("${forms.size} forms", problems)
    }

    @Test
    fun `every root has the places the search finds and its forms add up to it`() {
        val problems = mutableListOf<String>()
        val roots = printed.filter { it.root != null }.groupBy { it.root!! }
        assertEquals(ROOTS, roots.size)
        roots.forEach { (root, words) ->
            val expected = words.map { it.place }
            if (placesOf(StudyWord.Root(root)) != expected) problems += "places of $root"
            val search = find(ManualQuery(root, forms = WordForms.Root))
            val forms = (runBlocking { study.formsOf(root) } as AppResult.Success).value
            val ayahs = words.distinctBy { it.key }.size
            if (search.places != expected.size || search.ayahs.size != ayahs) problems += "the search of $root"
            if (forms.places != expected.size || forms.ayahs != ayahs) problems += "the counts of $root"
            val together = forms.forms.flatMap { placesOf(it.word) }
            if (together.size != expected.size || together.toSet() != expected.toSet()) problems += "forms of $root"
            if (forms.forms.any { placesOf(it.word).size != it.places }) problems += "a form's count of $root"
            val inOrder = forms.forms.filter { it.word is StudyWord.Form }.map { it.places }
            if (inOrder != inOrder.sortedDescending()) problems += "the order of $root"
        }
        report("${roots.size} roots", problems)
    }

    /** The search reads letters and the study reads marks: the study's forms of one spelling are the search's form. */
    @Test
    fun `the forms of one spelling and root are together what the search calls one form`() {
        val problems = mutableListOf<String>()
        val spellings = printed.filter { it.letters != null }.groupBy { it.letters!! to it.root }
        spellings.forEach { (spelling, words) ->
            val apart = words.map { StudyWord.Form(it.name!!, it.root) }.distinct().flatMap(::placesOf)
            val whole = words.map { it.place }.toSet()
            if (apart.size != whole.size || apart.toSet() != whole) problems += "«${spelling.first}»"
            val lit = highlighted(ManualQuery(spelling.first, forms = WordForms.AllForms))
            val all = whole.flatMapTo(HashSet()) { (key, m) -> groups.getValue(key)[m].map { key to it + 1 } }
            if (!lit.containsAll(all)) problems += "the search of «${spelling.first}» misses ${(all - lit).size}"
        }
        report("${spellings.size} spellings", problems)
    }

    @Test
    fun `every word of every ayah opens places it is one of and its count is theirs`() {
        val problems = mutableListOf<String>()
        val counts = HashMap<StudyWord, List<Pair<AyahKey, Int>>>()
        fun places(word: StudyWord) = counts.getOrPut(word) { placesOf(word) }
        val inOrder = printed.groupBy { it.key }
        inOrder.forEach { (key, words) ->
            val listed = (runBlocking { study.wordsOf(key) } as AppResult.Success).value
            if (listed.map { it.position } != words.map { it.at + 1 }) problems += "the words of $key"
            listed.zip(words).forEach { (row, word) ->
                if (row.root != word.root) problems += "the root of $key ${word.at}"
                if (word.place !in places(row.word).asReversedSet()) problems += "$key ${word.at} is not in its own"
                val counted = row.root?.let(StudyWord::Root) ?: row.word
                if (places(counted).size != row.places) problems += "the count of $key ${word.at}"
                if (StudyWord.of(row.word.code) != row.word) problems += "the code of $key ${word.at}"
            }
        }
        report("${printed.size} words", problems)
    }

    private companion object {
        const val ROOTS = 1642
    }

    private val sets = HashMap<List<Pair<AyahKey, Int>>, Set<Pair<AyahKey, Int>>>()

    private fun List<Pair<AyahKey, Int>>.asReversedSet() = sets.getOrPut(this) { toSet() }
}
