package app.albayt.core.quran.search

import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.IndexedQuranSearch
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.PlatformTest
import app.albayt.core.quran.QuranDatabaseProvider
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.SmartResult
import app.albayt.core.quran.SqlQuranReader
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch
import app.albayt.core.quran.newTestStorage
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The v8 search (docs/specs/search-rules.md §2–§6) against the independent [SmartOracle], on the whole Quran: the step
 * chosen, the count at every step, every ayah and every highlighted word, and the places must all agree. Plus the
 * promises no oracle can vouch for on its own: every drawing of every word finds that word, the ladder only widens,
 * and the way a query is typed (marks, hamza, tatweel, spaces) never changes the answer.
 */
abstract class SmartSearchSuite : PlatformTest() {

    internal val sources = QuranSources.instance
    internal val oracle by lazy { SmartOracle(sources) }
    internal val engine by lazy {
        // Real dispatchers and runBlocking: these suites run for minutes, past runTest's virtual-time timeout.
        val dispatchers = DefaultDispatcherProvider()
        val provider = QuranDatabaseProvider(newTestStorage())
        IndexedQuranSearch(provider, SqlQuranReader(provider, dispatchers), dispatchers)
    }

    internal val vocabulary: List<String> by lazy { sources.ayahs.flatMap { it.tokens }.distinct() }

    /** Every drawing of every word: the simple text's, and the Mushaf's where the Mushaf word is that word alone. */
    internal val drawings: List<Triple<AyahKey, Int, String>> by lazy {
        sources.ayahs.flatMap { ayah ->
            val own = ayah.tokens.mapIndexed { w, token -> Triple(ayah.key, w, token) }
            val mushaf = ayah.groups.withIndex().filter { (_, g) -> g.first == g.last }
                .mapNotNull { (m, g) -> ayah.mushaf[m]?.let { Triple(ayah.key, g.first, it) } }
            own + mushaf
        }
    }

    internal fun everyWordAndDrawing() = runBlocking {
        val problems = mutableListOf<String>()
        val cache = HashMap<String, SmartResult>()
        val asWritten = HashMap<String, SmartResult>()
        vocabulary.forEach { word -> problems += compareSmart(word, cache) }
        drawings.forEach { (key, w, drawing) ->
            val shown = cache.getOrPut(drawing) { smart(drawing) }
            val narrow = asWritten.getOrPut(drawing) { at(SearchStep.AsWritten, drawing) }
            listOf(shown, narrow).forEach { result ->
                val hit = result.ayahs.firstOrNull { it.key == key }
                if (hit == null || hit.matches.none { w + 1 in it.first..it.last }) {
                    problems += "drawing «$drawing» does not find ${key.surah}:${key.ayah} word ${w + 1} ${result.step}"
                }
            }
            if (shown.step != SearchStep.Attached) problems += "drawing «$drawing» is answered at ${shown.step}"
        }
        report("every word (${vocabulary.size}) and every drawing of every word (${drawings.size})", problems)
    }

    internal fun pairsAndAyahs(part: Int) = runBlocking {
        val problems = mutableListOf<String>()
        val pairs = sources.ayahs.flatMap { a -> a.tokens.zipWithNext { x, y -> "$x $y" } }.distinct()
            .filterIndexed { i, _ -> i % PARTS == part }
        pairs.forEach { problems += compareSmart(it) }
        // Each ayah, quoted: step 1 compared in full (widening many words is covered by the pairs and random suites).
        val ayahs = sources.ayahs.filterIndexed { i, _ -> i % PARTS == part }
        ayahs.forEach { ayah ->
            val words = ayah.tokens.take(MAX_WORDS)
            val text = "«${words.joinToString(" ")}»"
            val cache = HashMap<String, SmartResult>()
            problems += compareSmart(text, cache)
            val hit = cache.getValue(text).ayahs.firstOrNull { it.key == ayah.key }
            if (hit == null || hit.matches.none { it.first == 1 && it.last >= words.size }) {
                problems += "${ayah.key.surah}:${ayah.key.ayah} does not find itself"
            }
        }
        report("${pairs.size} adjacent pairs and ${ayahs.size} ayahs (part ${part + 1} of $PARTS)", problems)
    }

    internal fun randomSmart() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED)
        repeat(SAMPLES) { i ->
            val words = List(1 + random.nextInt(MAX_RANDOM_WORDS)) { vocabulary[random.nextInt(vocabulary.size)] }
            val text = when (i % 5) {
                0 -> "«${words.joinToString(" ")}»"
                1 -> (words + List(MAX_WORDS) { vocabulary[random.nextInt(vocabulary.size)] }).joinToString(" ")
                else -> words.joinToString(" ")
            }
            problems += compareSmart(text, scope = randomScope(random))
        }
        report("$SAMPLES random smart queries", problems)
    }

    internal fun randomManual() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED + 1)
        repeat(SAMPLES) {
            val ayah = sources.ayahs[random.nextInt(sources.ayahs.size)]
            val fromAyah = random.nextBoolean() && ayah.tokens.size >= 2
            val words = if (fromAyah) {
                val start = random.nextInt(ayah.tokens.size - 1)
                ayah.tokens.subList(start, start + 2)
            } else {
                List(1 + random.nextInt(2)) { vocabulary[random.nextInt(vocabulary.size)] }
            }
            val query = ManualQuery(
                text = words.joinToString(" "),
                words = WordsMatch.entries[random.nextInt(WordsMatch.entries.size)],
                forms = WordForms.entries[random.nextInt(WordForms.entries.size)],
                scope = randomScope(random),
                exclude = if (random.nextInt(3) == 0) vocabulary[random.nextInt(vocabulary.size)] else "",
                exactMarks = random.nextInt(4) == 0,
            )
            problems += compareManual(query)
        }
        report("$SAMPLES random manual searches", problems)
    }

    internal fun typings() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED + 2)
        repeat(SAMPLES) {
            val word = vocabulary[random.nextInt(vocabulary.size)]
            val plain = OracleText.normalise(word)
            val base = smart(plain)
            val typings = listOf(
                word, // with every mark
                "  $plain  ", // spaces
                plain.replace("ا", "أ").takeIf { it != plain }, // a hamza the text does not have
                plain.chunked(2).joinToString("ـ"), // tatweel
            ).filterNotNull()
            typings.forEach { typed ->
                val other = smart(typed)
                if (other.ayahs != base.ayahs || other.step != base.step || other.counts != base.counts) {
                    problems += "«$typed» finds ${other.ayahs.size} ayahs at ${other.step}, " +
                        "«$plain» ${base.ayahs.size} at ${base.step}"
                }
            }
            val counts = LADDER.map { base.counts[it] ?: 0 }
            if (counts != counts.sorted()) problems += "«$plain»: the ladder narrows: $counts"
        }
        report("$SAMPLES words typed four ways", problems)
    }

    /** The engine's answer to the reader's own choices against the oracle's: ayahs, highlights, roots, corrections. */
    internal suspend fun compareManual(query: ManualQuery): List<String> {
        val result = (engine.manual(query) as AppResult.Success).value
        val expected = oracle.manual(query)
        val out = Comparison.problems(query.toString(), result.ayahs.toFound(), expected.found, sources).toMutableList()
        if (result.roots.toSet() != expected.roots) out += "$query: roots ${result.roots}, oracle ${expected.roots}"
        if (result.corrections != expected.corrections) {
            out += "$query: corrections ${result.corrections}, oracle ${expected.corrections}"
        }
        return out
    }

    internal suspend fun compareSmart(
        text: String,
        cache: MutableMap<String, SmartResult>? = null,
        scope: SearchScope = SearchScope.Quran,
        typing: Boolean = false,
    ): List<String> {
        val result = cache?.getOrPut(text) { smart(text, scope, typing) } ?: smart(text, scope, typing)
        val expected = oracle.smart(text, scope, typing)
        val out = mutableListOf<String>()
        if (result.step != expected.step) out += "«$text»: engine step ${result.step}, oracle ${expected.step}"
        if (result.counts != expected.counts) out += "«$text»: counts ${result.counts}, oracle ${expected.counts}"
        if (result.places != expected.places) out += "«$text»: places ${result.places}, oracle ${expected.places}"
        if (result.corrections != expected.corrections) {
            out += "«$text»: corrections ${result.corrections}, oracle ${expected.corrections}"
        }
        out += Comparison.problems(text, result.ayahs.toFound(), expected.found, sources)
        out += quickProblems(text, result, scope, typing)
        // What a chip opens is held to the same: its ayahs, its words lit, and nothing of it lost in what is shown.
        expected.chips.forEach { (step, ayahs) ->
            val opened = at(step, text, scope, typing).ayahs
            out += Comparison.problems("$text [$step]", opened.toFound(), ayahs, sources)
            if (step == SearchStep.AsWritten && !result.ayahs.map { it.key }.containsAll(opened.map { it.key })) {
                out += "«$text»: an ayah as written is not among those shown"
            }
        }
        return out
    }

    /** What the chip of [step] opens. */
    private suspend fun at(
        step: SearchStep,
        text: String,
        scope: SearchScope = SearchScope.Quran,
        typing: Boolean = false,
    ) = (engine.smart(text, scope, typing, everyCount = false, at = step) as AppResult.Success).value

    /** The app's quicker search, which counts only the steps it needs, gives the same answer as the whole one. */
    private suspend fun quickProblems(
        text: String,
        whole: SmartResult,
        scope: SearchScope,
        typing: Boolean,
    ): List<String> {
        val quick = (engine.smart(text, scope, typing, everyCount = false) as AppResult.Success).value
        val same = quick.copy(counts = whole.counts) == whole
        val counts = quick.counts.all { (step, count) -> whole.counts[step] == count }
        val needed = whole.step == null || whole.step in quick.counts
        return if (same && counts && needed) emptyList() else listOf("«$text»: the quick search differs: $quick")
    }

    internal suspend fun smart(text: String, scope: SearchScope = SearchScope.Quran, typing: Boolean = false) =
        (engine.smart(text, scope, typing) as AppResult.Success).value

    internal fun misspelled() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED + 3)
        val letters = vocabulary.flatMap { OracleText.normalise(it).toList() }.distinct().filter { it != ' ' }
        var corrected = 0
        val words = vocabulary.map(OracleText::normalise).filter { it.length >= MIN_CORRECTED }.distinct()
        words.forEach { word ->
            val at = random.nextInt(word.length)
            val letter = letters[random.nextInt(letters.size)]
            val typo = when (random.nextInt(3)) {
                0 -> word.removeRange(at, at + 1) // a letter missing
                1 -> word.replaceRange(at, at + 1, letter.toString()) // a letter wrong
                else -> word.substring(0, at) + letter + word.substring(at) // a letter extra
            }
            problems += compareSmart(typo)
            val result = smart(typo)
            if (result.step == SearchStep.NearSpelling) corrected++
            result.corrections.forEach { (typed, candidates) ->
                // Every suggestion is a spelling of the Quran exactly one letter away (checked by the oracle's table).
                if (candidates != oracle.candidates(typed)) problems += "«$typed»: suggestions $candidates"
            }
        }
        println("smart search: $corrected of ${words.size} misspellings answered by near spelling")
        report("${words.size} words misspelled by one letter", problems)
    }

    internal fun whileTyping() = runBlocking {
        val problems = mutableListOf<String>()
        val random = Random(SEED + 4)
        val words = vocabulary.map(OracleText::normalise).filter { it.length >= 3 }.distinct()
        words.forEach { word ->
            val cut = word.substring(0, 2 + random.nextInt(word.length - 2))
            problems += compareSmart(cut, typing = true)
            // Typing a whole word never loses an ayah the finished word finds (Wp only adds).
            val typed = smart(word, typing = true).ayahs.map { it.key }.toSet()
            val finished = smart(word).ayahs.map { it.key }
            if (!typed.containsAll(finished)) {
                problems += "«$word» typing finds ${typed.size} ayahs, finished ${finished.size}"
            }
        }
        val pairs = sources.ayahs
            .flatMap { a -> a.tokens.zipWithNext { x, y -> OracleText.normalise(x) to OracleText.normalise(y) } }
            .filter { it.second.length >= 3 }.distinct().shuffled(random).take(SAMPLES)
        pairs.forEach { (first, second) ->
            val text = "$first ${second.substring(0, 1 + random.nextInt(second.length - 1))}"
            problems += compareSmart(text, typing = true)
        }
        report("${words.size} words and $SAMPLES pairs cut while typing", problems)
    }

    internal fun List<app.albayt.core.quran.AyahMatch>.toFound(): Found =
        map { it.key to it.matches.map { r -> r.first..r.last }.toSet() }

    internal fun randomScope(random: Random): SearchScope = when (random.nextInt(6)) {
        0 -> SearchScope.Surah(1 + random.nextInt(AyahKey.SURAH_COUNT))
        1 -> SearchScope.Juz(1 + random.nextInt(JUZ))
        2 -> SearchScope.Hizb(1 + random.nextInt(HIZB))
        3 -> {
            val a = sources.ayahs[random.nextInt(sources.ayahs.size)].key
            val b = sources.ayahs[random.nextInt(sources.ayahs.size)].key
            if (Comparison.MUSHAF.compare(a, b) <= 0) SearchScope.Range(a, b) else SearchScope.Range(b, a)
        }
        else -> SearchScope.Quran
    }

    internal fun report(what: String, problems: List<String>) {
        println("smart search differential: $what: ${problems.size} problems")
        assertTrue(
            problems.isEmpty(),
            "$what: ${problems.size} problems, first ones:\n" + problems.take(SHOWN).joinToString("\n"),
        )
    }
}

private const val SEED = 20261203
private const val SAMPLES = 3000
private const val SHOWN = 30
private const val MAX_WORDS = 10
private const val MAX_RANDOM_WORDS = 3
private const val JUZ = 30
private const val HIZB = 60
private const val MIN_CORRECTED = 4
private val LADDER = listOf(SearchStep.AsWritten, SearchStep.Attached, SearchStep.AllForms, SearchStep.Root)
private const val PARTS = 2

// The suites as separate classes, so Gradle can run them side by side, one per core (-PsearchProof=true).

/** Every word and every drawing of it; random smart and manual searches; the same word typed four ways. */
class SmartWordsProof : SmartSearchSuite() {
    @Test
    fun `every word of the Quran, and every drawing of it finds it`() = everyWordAndDrawing()

    @Test
    fun `random queries across ayahs, quoted, scoped and too long`() = randomSmart()

    @Test
    fun `random manual searches`() = randomManual()

    @Test
    fun `how a query is typed never changes the answer, and the ladder only widens`() = typings()
}

/** Every adjacent pair of words and every ayah, first half. */
class SmartPairsProofA : SmartSearchSuite() {
    @Test
    fun `every pair of adjacent words, and every ayah, first half`() = pairsAndAyahs(part = 0)
}

/** Every adjacent pair of words and every ayah, second half. */
class SmartPairsProofB : SmartSearchSuite() {
    @Test
    fun `every pair of adjacent words, and every ayah, second half`() = pairsAndAyahs(part = 1)
}

/** Every word of four or more letters, misspelled by one letter. */
class SmartMisspellingProof : SmartSearchSuite() {
    @Test
    fun `every word misspelled by one letter`() = misspelled()
}

/** Every word, and word pairs, cut while typing. */
class SmartTypingProof : SmartSearchSuite() {
    @Test
    fun `words while they are being typed`() = whileTyping()
}
