package app.albayt.core.quran.search

import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.quran.IndexedStudySearches
import app.albayt.core.quran.QuranDatabaseProvider
import app.albayt.core.quran.QuranTextIndex
import app.albayt.core.quran.SqlQuranStudy
import app.albayt.core.quran.StudyFound
import app.albayt.core.quran.newTestStorage
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test

/**
 * The search of whoever studies (docs/specs/search-rules.md §11; design v10, STUDY.md §5.7) over the whole Quran:
 * every ayah, every lit word and every place held against the independent [StudyOracle], and every count of a word's
 * study against the search that asks the same.
 */
abstract class StudySearchSuite : ManualSearchSuite() {

    private val index by lazy {
        QuranTextIndex(QuranDatabaseProvider(newTestStorage()), DefaultDispatcherProvider())
    }
    internal val searches by lazy { IndexedStudySearches(engine, index, DefaultDispatcherProvider()) }
    internal val study by lazy { SqlQuranStudy(QuranDatabaseProvider(newTestStorage()), DefaultDispatcherProvider()) }
    internal val expected by lazy { StudyOracle(sources, oracle) }

    internal fun <T> AppResult<T>.value(): T = (this as AppResult.Success).value

    internal fun find(search: StudySearch): StudyFound = runBlocking { searches.find(search).value() }

    internal fun find(text: String, way: WordWay) = find(StudySearch(SoughtWord(text, way)))

    /** What differs between the engine and the second count, or nothing. */
    internal fun compare(search: StudySearch): List<String> {
        val found = find(search)
        val answer = expected.find(search)
        fun range(a: Int, printed: IntRange) = sources.ayahs[a].let { ayah ->
            WordRange(ayah.key, ayah.groups[printed.first].first + 1, ayah.groups[printed.last].last + 1)
        }
        fun words(a: Int, printed: Set<Int>) =
            sources.ayahs[a].key to printed.flatMapTo(HashSet()) { m -> sources.ayahs[a].groups[m].map { it + 1 } }
        fun words(match: app.albayt.core.quran.AyahMatch) =
            match.key to match.matches.flatMapTo(HashSet()) { it.first..it.last }
        val problem = when {
            found.ayahs.map { it.match.key } != answer.map { sources.ayahs[it.ayah].key } ->
                "ayahs ${found.ayahs.size}, not ${answer.size}"
            found.ayahs.map { words(it.match) } != answer.map { words(it.ayah, it.lit) } -> "the light"
            found.ayahs.map { it.beside.map(::words) } !=
                answer.map { one -> one.beside.toSortedMap().map { (b, lit) -> words(b, lit) } } -> "the ayahs beside"
            found.places.size != found.places.toSet().size -> "a place twice"
            found.places.toSet() != answer.flatMapTo(HashSet()) { one -> one.places.map { range(one.ayah, it) } } ->
                "the places"
            StudySearch.of(search.code) != search -> "its line of text"
            else -> null
        }
        return listOfNotNull(problem?.let { "$it: $search" })
    }

    internal val shapesInTheQuran: List<String> by lazy {
        sources.ayahs.flatMap { ayah ->
            ayah.groups.indices.map {
                expected.shape(
                    ayah.mushaf.getValue(it),
                )
            }
        }.distinct()
    }

    internal fun randomSearches(seed: Int, count: Int): List<String> {
        val random = Random(seed)
        val ayahs = sources.ayahs
        val numbers = 1..SURAHS

        // Words that stand near each other in the Quran, so that most searches find something.
        fun word(): SoughtWord {
            val ayah = ayahs[random.nextInt(ayahs.size)]
            return word(random, ayah, random.nextInt(ayah.tokens.size))
        }
        return (1..count).flatMap {
            val a = random.nextInt(ayahs.size)
            val ayah = ayahs[a]
            val first = word(random, ayah, random.nextInt(ayah.tokens.size))
            val added = List(random.nextInt(0, 4)) {
                val from = ayahs[(a + random.nextInt(-1, 2)).coerceIn(ayahs.indices)]
                AddedWord(word(random, from, random.nextInt(from.tokens.size)), WordTie.entries.random(random))
            }
            val area = when (random.nextInt(8)) {
                0 -> SearchArea.Surahs(setOf(ayah.key.surah, numbers.random(random)))
                1 -> SearchArea.Juz(ayah.juz)
                2 -> SearchArea.Hizb(ayah.hizb)
                3 -> SearchArea.Ayahs(AyahKey(ayah.key.surah, 1), ayah.key)
                else -> SearchArea.WholeQuran
            }
            val standing = if (random.nextInt(3) == 0) WordStanding.entries.random(random) else WordStanding.Anywhere
            val without = if (random.nextInt(4) == 0) word() else null
            compare(StudySearch(first, added, area, standing, without))
        }
    }

    private fun word(random: Random, ayah: QuranSources.OracleAyah, at: Int): SoughtWord {
        val several = random.nextInt(6) == 0 && at + 1 < ayah.tokens.size
        val way = WordWay.entries.random(random)
        val m = ayah.groups.indexOfFirst { at in it }
        val text = when {
            way == WordWay.AsDrawn && several && m + 1 < ayah.groups.size ->
                listOf(m, m + 1).joinToString(" ") { expected.shape(ayah.mushaf.getValue(it)) }
            way == WordWay.AsDrawn -> expected.shape(ayah.mushaf.getValue(m))
            several -> ayah.tokens[at] + " " + ayah.tokens[at + 1]
            else -> ayah.tokens[at]
        }
        return SoughtWord(if (way == WordWay.Marked) text else text.filterNot { it in '\u064B'..'\u0652' }, way)
    }

    private companion object {
        const val SURAHS = 114
    }
}

/** Quick enough to run with every check. */
class StudySearchTest : StudySearchSuite() {

    @Test
    fun `what people ask agrees with the second count`() {
        val salah = SoughtWord("الصلاة")
        val zakah = SoughtWord("الزكاة")
        val searches = WordTie.entries.map { StudySearch(salah, listOf(AddedWord(zakah, it))) } +
            WordWay.entries.map { StudySearch(salah.copy(way = it)) } +
            WordStanding.entries.map { StudySearch(salah, standing = it) } +
            listOf(
                StudySearch(salah, without = zakah),
                StudySearch(salah, area = SearchArea.Surahs(setOf(2, 20))),
                StudySearch(SoughtWord("الصلوة", WordWay.AsDrawn)),
                StudySearch(SoughtWord("يا أيها الذين آمنوا", WordWay.AsTyped)),
                StudySearch(
                    SoughtWord("قال", WordWay.AsTyped),
                    listOf(AddedWord(SoughtWord("قوم"), WordTie.RightAfter)),
                ),
                StudySearch(SoughtWord("ص ل و", WordWay.Root), listOf(AddedWord(SoughtWord("على"), WordTie.Near))),
            )
        report("${searches.size} searches", searches.flatMap(::compare))
    }

    @Test
    fun `a hundred searches at random agree with the second count`() = report("random", randomSearches(SEED, 100))

    private companion object {
        const val SEED = 20270101
    }
}

class StudySearchProof : StudySearchSuite() {

    @Test
    fun `every way the Mushaf writes a word finds all the places written so`() {
        report(
            "${shapesInTheQuran.size} shapes",
            shapesInTheQuran.flatMap { compare(StudySearch(SoughtWord(it, WordWay.AsDrawn))) },
        )
    }

    /** STUDY.md §5.7: whole shapes, «كما رُسمت», and the shapes of a word's own letters all add up to the form. */
    @Suppress("NestedBlockDepth") // every whole of every shape of every form
    @Test
    fun `every shape of every form is counted as the search counts it and they add up to the form`() {
        val problems = mutableListOf<String>()
        val forms = forms()
        val drawn = HashMap<String, Set<WordRange>>()
        forms.forEach { (form, printed) ->
            val shapes = runBlocking { study.shapesOf(form).value() }
            val mine = printed.groupBy { (a, m) -> expected.core(a, m) }
            if (shapes.associate { it.letters to it.places } != mine.mapValues { it.value.size }) {
                problems += "«${form.name}» ${form.root}: ${shapes.map { it.letters to it.places }}"
            }
            val whole = runBlocking { study.placesOf(form).value() }.places.toSet()
            shapes.forEach { shape ->
                if (shape.wholes.sumOf { it.places } != shape.places) problems += "the wholes of ${shape.letters}"
                shape.wholes.forEach { one ->
                    val places = runBlocking { study.placesOf(one.word).value() }.places
                    // The search may put attached letters before the word; here the word is written so and no more.
                    val found = drawn.getOrPut(one.word.letters) {
                        find(one.word.letters, WordWay.AsDrawn).places.filterTo(HashSet()) { place ->
                            expected.shape(mushafAt(place)) == one.word.letters
                        }
                    }
                    if (places.size != one.places || places.toSet() != found.intersect(whole)) {
                        problems += "«${one.word.letters}» of «${form.name}»: ${places.size}"
                    }
                    if (StudyWord.of(one.word.code) != one.word) problems += "the code of ${one.word}"
                }
            }
        }
        report("the shapes of ${forms.size} forms", problems)
    }

    @Test
    fun `every form and every root is counted as the search counts it`() {
        val problems = mutableListOf<String>()
        val spellings = spellings()
        spellings.keys.forEach { form ->
            val places = runBlocking { study.placesOf(form).value() }.places
            val found = find(spellings.getValue(form), WordWay.AllForms)
            if (!found.places.toSet().containsAll(places)) problems += "the search of «${form.name}» misses some"
            val groups = runBlocking { searches.groups(found.places).value() }.forms
            val own = groups.singleOrNull { it.words == listOf(form) }
            if (own?.places != places) {
                problems += "«${form.name}» among the forms: ${own?.places?.size}, not ${places.size}"
            }
        }
        val roots = sources.ayahs.flatMap { it.roots.values }.map { it.filterNot(Char::isWhitespace) }.distinct()
        roots.forEach { root ->
            val places = runBlocking { study.placesOf(StudyWord.Root(root)).value() }.places
            if (find(root, WordWay.Root).places != places) problems += "the root $root"
        }
        report("every form and ${roots.size} roots", problems)
    }

    @Test
    fun `every word as it was typed and by its marks agrees with the second count`() {
        report(
            "${vocabulary.size} words",
            plainWords.flatMap { compare(StudySearch(SoughtWord(it, WordWay.AsTyped))) } +
                vocabulary.flatMap { compare(StudySearch(SoughtWord(it, WordWay.Marked))) },
        )
    }

    @Test
    fun `the groups of a search hold each of its places once`() {
        val problems = plainWords.filterIndexed { i, _ -> i % 5 == 0 }.flatMap { word ->
            val places = find(word, WordWay.AllForms).places
            val groups = runBlocking { searches.groups(places).value() }
            listOfNotNull(
                "the forms of $word".takeIf { groups.forms.flatMap { it.places }.sortedWith(ORDER) != places },
                "the shapes of $word".takeIf { groups.shapes.flatMap { it.places }.sortedWith(ORDER) != places },
            )
        }
        report("groups", problems)
    }

    /** Every form with its name as it is typed, without its marks. */
    private fun spellings(): Map<StudyWord.Form, String> = forms().mapValues { (_, words) ->
        words.first().let { (a, m) -> sources.ayahs[a].lemmas.getValue(m) }.filterNot(Char::isWhitespace)
    }

    private fun mushafAt(place: WordRange): String {
        val ayah = byKey.getValue(place.key)
        return ayah.mushaf.getValue(ayah.groups.indexOfFirst { place.first - 1 in it })
    }

    private val byKey by lazy { sources.ayahs.associateBy { it.key } }

    /** Every form of the source files, with its printed words. */
    private fun forms(): Map<StudyWord.Form, List<Pair<Int, Int>>> = sources.ayahs.flatMapIndexed { a, ayah ->
        ayah.names.map { (m, text) ->
            val name = if (text.getOrNull(1) == 'ّ') text.take(1) + text.drop(2) else text
            StudyWord.Form(name, ayah.roots[m]?.filterNot(Char::isWhitespace)) to (a to m)
        }
    }.groupBy({ it.first }, { it.second })

    private companion object {
        val ORDER = compareBy<WordRange>({ it.key.surah }, { it.key.ayah }, { it.first }, { it.last })
    }
}

/** Searches of up to four words by every way, tie, area and standing, in two halves that run side by side. */
class StudyRandomProofA : StudySearchSuite() {
    @Test
    fun `four thousand searches at random agree with the second count`() = report("random A", randomSearches(1, 4000))
}

class StudyRandomProofB : StudySearchSuite() {
    @Test
    fun `four thousand more agree with it too`() = report("random B", randomSearches(2, 4000))
}
