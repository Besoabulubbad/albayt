package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import app.albayt.core.quran.SearchStep
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test

/**
 * Whether the simple search brings what a person means (docs/testing/search.md, "Intention"). Every ayah of the Quran
 * is looked for as people do: some of its words, typed the ways people type them. The ayah that was meant must be among
 * the results, and the results few. Each of these questions is also held against the oracle, a sample at a time.
 */
abstract class IntentionSuite : SmartSearchSuite() {

    /** One way of typing [words], the words of an ayah in a row; null when they cannot be typed so. */
    internal class Way(
        val name: String,
        val words: IntRange,
        /** The least share of the ayahs meant that are found, in percent: what was measured, rounded down. */
        val least: Double,
        val typing: Boolean = false,
        val type: (words: List<String>, random: Random) -> List<String>?,
    )

    internal val ways = listOf(
        Way("as they are", 3..5, 100.0) { words, _ -> words },
        Way("the last one begun, while typing", 2..5, 99.0, typing = true) { words, random ->
            words.dropLast(1) + words.last().let { it.take(1 + random.nextInt(it.length)) }
        },
        Way("the last one begun, and search pressed", 3..5, 99.5) { words, random ->
            words.dropLast(1) + words.last().let { it.take(1 + random.nextInt(it.length)) }
        },
        Way("one word wrong", 4..6, 99.5) { words, random ->
            words.toMutableList().also { it[random.nextInt(it.size)] = plain.random(random) }
        },
        Way("one word left out", 5..7, 99.0) { words, random ->
            words.toMutableList().also { it.removeAt(1 + random.nextInt(it.size - 2)) }
        },
        Way("one word too many", 4..6, 99.9) { words, random ->
            words.toMutableList().also { it.add(1 + random.nextInt(it.size - 1), plain.random(random)) }
        },
        Way("one letter wrong", 3..5, 99.0) { words, random ->
            val at = words.indices.filter { words[it].length >= LONG }.randomOrNull(random)
            at?.let { words.toMutableList().also { all -> all[it] = misspell(all[it], random) } }
        },
        Way("the opening «و» left out", 3..5, 100.0) { words, _ ->
            words.takeIf { it.first().length > LONG && it.first().startsWith("و") }
                ?.let { listOf(it.first().drop(1)) + it.drop(1) }
        },
        Way("an opening «و» too many", 3..5, 98.0) { words, _ ->
            words.takeIf { it.first().first() !in "وفبكلس" }?.let { listOf("و" + it.first()) + it.drop(1) }
        },
    )

    private val plain by lazy { vocabulary.map(OracleText::normalise).distinct() }
    private val letters by lazy { plain.flatMap { it.toList() }.distinct() }

    private fun misspell(word: String, random: Random): String {
        val at = random.nextInt(word.length)
        return when (random.nextInt(3)) {
            0 -> word.removeRange(at, at + 1)
            1 -> word.replaceRange(at, at + 1, letters.random(random).toString())
            else -> word.substring(0, at) + letters.random(random) + word.substring(at)
        }
    }

    internal fun meant(way: Way) = runBlocking {
        val random = Random(way.name.hashCode())
        val lost = mutableListOf<String>()
        val sizes = mutableListOf<Int>()
        val problems = mutableListOf<String>()
        val steps = HashMap<SearchStep?, Int>()
        var elsewhere = 0
        sources.ayahs.forEach { ayah ->
            val many = way.words.first + random.nextInt(way.words.last - way.words.first + 1)
            if (ayah.tokens.size < many) return@forEach
            val start = random.nextInt(ayah.tokens.size - many + 1)
            val words = ayah.tokens.subList(start, start + many).map(OracleText::normalise)
            val text = way.type(words, random)?.joinToString(" ") ?: return@forEach
            val result = smart(text, typing = way.typing)
            steps.merge(result.step, 1, Int::plus)
            sizes += result.ayahs.size
            if (result.ayahs.none { it.key == ayah.key }) {
                if ((result.counts[SearchStep.AsWritten] ?: 0) > 0) elsewhere++
                lost += lostLine(ayah.key, words, text, result.step, result.ayahs.size)
            }
            if (sizes.size % SAMPLE == 0) problems += compareSmart(text, typing = way.typing)
        }
        sizes.sort()
        val found = sizes.size - lost.size
        val share = PERCENT * found / sizes.size
        if (share < way.least) problems += "only $share% of the ayahs meant are found"
        if (sizes[sizes.size * 9 / 10] > FEW) problems += "one search in ten gives more than $FEW ayahs"
        println(
            "INTENTION ${way.name}: meant ayah found $found of ${sizes.size} " +
                "(${"%.2f".format(share)}%), half have at most ${sizes[sizes.size / 2]} ayahs, " +
                "nine in ten at most ${sizes[sizes.size * 9 / 10]}; steps $steps; " +
                "of the lost ones, $elsewhere were typed exactly as another ayah has them",
        )
        lost.shuffled(Random(1)).take(SHOWN_LOST).forEach { println("INTENTION   lost $it") }
        report("${sizes.size / SAMPLE} searches typed with ${way.name}", problems)
    }

    private fun lostLine(key: AyahKey, words: List<String>, text: String, step: SearchStep?, size: Int) =
        "${key.surah}:${key.ayah} «${words.joinToString(" ")}» typed «$text»: $step, $size ayahs"

    private companion object {
        const val LONG = 4
        const val SAMPLE = 4
        const val FEW = 10
        const val SHOWN_LOST = 12
        const val PERCENT = 100.0
    }
}

class IntentionAsTypedProof : IntentionSuite() {
    @Test
    fun `every ayah is found by words of it, as they are or not yet finished`() = ways.take(3).forEach(::meant)
}

class IntentionWrongWordProof : IntentionSuite() {
    @Test
    fun `every ayah is found with a word wrong, left out or too many`() = ways.subList(3, 6).forEach(::meant)
}

class IntentionWrongLetterProof : IntentionSuite() {
    @Test
    fun `every ayah is found with a letter wrong, or its opening letter`() = ways.drop(6).forEach(::meant)
}
