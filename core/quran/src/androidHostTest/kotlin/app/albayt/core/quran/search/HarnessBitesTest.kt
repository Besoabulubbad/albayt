package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The differential suites are only as strict as the comparison behind them. Each test here feeds a known fault into
 * [Comparison] or into the oracle, and checks it is caught: a test suite that cannot fail proves nothing.
 */
class HarnessBitesTest {

    private val sources = QuranSources.instance
    private val oracle = SearchOracle(sources)
    private val truth: Found = oracle.letters(PROBE)

    @Test
    fun `the probe finds enough to mutate`() {
        assertTrue(truth.size >= 3, "«$PROBE» should find several ayahs, found ${truth.size}")
    }

    @Test
    fun `a missing ayah is caught`() = assertCaught("misses", truth.drop(1))

    @Test
    fun `an extra ayah is caught`() {
        val extra = sources.ayahs.first { a -> truth.none { it.first == a.key } }.key
        assertCaught("adds", (truth + (extra to setOf(1..1))).sortedWith(compareBy(Comparison.MUSHAF) { it.first }))
    }

    @Test
    fun `a highlight off by one word is caught`() {
        val (key, ranges) = truth.first()
        val shifted = ranges.map { if (it.first > 1) it.first - 1..it.last - 1 else it.first + 1..it.last + 1 }.toSet()
        assertCaught("highlights", listOf(key to shifted) + truth.drop(1))
    }

    @Test
    fun `a missing highlight in a found ayah is caught`() {
        val (key, ranges) = truth.first { it.second.size > 1 }
        assertCaught("highlights", truth.map { if (it.first == key) key to ranges.drop(1).toSet() else it })
    }

    @Test
    fun `wrong order and a repeated ayah are caught`() {
        assertCaught("Mushaf order", truth.reversed())
        assertCaught("listed twice", truth + truth.first())
    }

    @Test
    fun `a highlight outside the ayah is caught`() {
        val (key, _) = truth.first()
        assertCaught("outside", listOf(key to setOf(1..WORDS_IN_NO_AYAH)) + truth.drop(1))
        assertCaught("does not exist", truth + (AyahKey(1, 8) to setOf(1..1)))
    }

    @Test
    fun `an oracle that forgets to unify hamza disagrees on the vocabulary`() {
        val broken = SearchOracle(sources) { word ->
            OracleText.normalise(word.replace('أ', '@').replace('إ', '#')).replace('@', 'أ').replace('#', 'إ')
        }
        // Typed the way readers type: a plain alif where the text has a hamza.
        val typed = sources.ayahs.flatMap { it.tokens }.distinct().filter { 'أ' in it || 'إ' in it }.take(SAMPLE)
            .map { it.replace('أ', 'ا').replace('إ', 'ا') }
        val disagreeing = typed.count { Comparison.problems(it, broken.letters(it), oracle.letters(it)).isNotEmpty() }
        assertTrue(disagreeing > 0, "a missing hamza rule went unnoticed on $SAMPLE words")
    }

    private fun assertCaught(expected: String, mutated: Found) {
        val problems = Comparison.problems(PROBE, mutated, truth, sources)
        assertTrue(problems.any { expected in it }, "fault «$expected» was not reported; got $problems")
    }

    private companion object {
        const val PROBE = "الله" // found often, and more than once in many ayahs
        const val SAMPLE = 200
        const val WORDS_IN_NO_AYAH = 500
    }
}
