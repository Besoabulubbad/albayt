package app.albayt.core.tracking

import app.albayt.core.live.Ayah

// A run of words: the engine names one word after another, and they read on in the Quran's own order. How sure it is of
// each says how well the sound fitted, which a fast or a speaking voice does badly, also where the place is right. That
// so many words in a row read on is evidence of its own, and here it is weighed (docs/specs/tracking-rules.md, "A run
// of words").

/**
 * The words the engine has named one after another that read on: the furthest of them is word [word] of [ayah].
 *
 * [words] is how many of them bear it out, each a word further on than all before it and heard no worse than
 * [RunNumbers.confidence]; [own], how many of those are of [ayah] itself; [unbroken], how many of them come right
 * after one another, with no word left out, up to the furthest; and [borne], whether the furthest is one of them. When
 * it is not, [unbroken] ends with the word before it.
 */
data class Run(
    val ayah: Ayah,
    val word: Int,
    val words: Int,
    val own: Int,
    val unbroken: Int,
    val borne: Boolean,
)

/**
 * The run once [lock], a word of the Quran, is heard after [run].
 *
 * - **A word further on,** within the words that follow on, is one more word of it, and a word or an ayah left out on
 *   the way counts for nothing. One heard badly is passed over: the run goes on through it and is no longer for it.
 * - **The same word again** is the same evidence, however often. **A word or two back,** which the engine says between
 *   two words and a reciter says again, adds nothing and breaks nothing.
 * - **Anywhere else** another run begins.
 *
 * What the engine says between two words, that it is lost or cannot tell, is no word, and does not come here.
 */
internal fun QuranShape.readOn(run: Run?, lock: Candidate, numbers: TrackingNumbers, least: Double): Run {
    val one = if (lock.confidence >= least) 1 else 0
    val anew = Run(lock.ayah, lock.word, words = one, own = one, unbroken = one, borne = one == 1)
    val furthest = run?.let { Place(it.ayah, it.word) } ?: return anew
    val on = ahead(furthest, lock.ayah, lock.word, numbers.followsAhead)
    val back = behind(furthest, lock.ayah, lock.word, numbers.followsBack)
    return when {
        on == 0 && one == 1 && !run.borne ->
            run.copy(words = run.words + 1, own = run.own + 1, unbroken = run.unbroken + 1, borne = true)
        on == 0 -> run
        on != null -> anew.copy(
            words = run.words + one,
            own = (if (lock.ayah == run.ayah) run.own else 0) + one,
            unbroken = (if (on == 1 && run.borne) run.unbroken else 0) + one,
        )
        back != null -> run
        else -> anew
    }
}

/**
 * Whether [run] is proof of [lock]: it is the run's furthest word and itself heard well enough, and its ayah has enough
 * words of the run that are its own, or all of its words when it has fewer; one word is never enough, since the first
 * sound after an ayah's end is so often taken for the next ayah's first word.
 *
 * **Where words are read the same at another place,** the run must have come to them from words that are not: right
 * after one another, with none left out, more of them than are read the same. A refrain said a second time is named by
 * the engine as the next one, and what it leaves out before it is all there is to tell.
 *
 * Where the lock does not follow on from the shown place ([elsewhere]), that he is there needs more: the run must be
 * longer than the words that are read the same at another place, by [RunNumbers.elsewhere] words. Until then the engine
 * may be following him in the wrong one of the two.
 */
internal fun QuranShape.bearsOut(run: Run, lock: Candidate, elsewhere: Boolean, numbers: RunNumbers): Boolean {
    val isItsLast = lock.ayah == run.ayah && lock.word == run.word && lock.confidence >= numbers.confidence
    val enough = run.own >= minOf(numbers.words, wordsIn(run.ayah)).coerceAtLeast(2)
    if (!isItsLast || !enough) return false
    val alike = alike(run.ayah, run.word)
    return run.unbroken > alike && (!elsewhere || run.words >= alike + numbers.elsewhere)
}

/**
 * For each of the Quran's [words], in the Mushaf's order: how many words in a row, up to and with it, are read the same
 * at another place, and 0 for a word that is nowhere else. It is what [QuranShape.alike] answers, worked out once.
 *
 * Two words are read the same here when their letters are the same without the marks, the hamzas and the alefs. Two
 * that differ by no more than those are not told apart by it: a run is then asked for more words, and never for fewer.
 */
fun wordsReadAlike(words: List<String>): IntArray {
    val names = HashMap<String, Int>()
    val read = IntArray(words.size) { at -> names.getOrPut(words[at].bare()) { names.size } }

    // In the order of what comes before them, read backwards, the place most like a place stands beside it.
    val byWhatIsBefore = read.indices.sortedWith { one, other -> read.comparedBackwards(one, other) }
    val alike = IntArray(read.size)
    for ((one, other) in byWhatIsBefore.zipWithNext()) {
        val same = read.sameBackwards(one, other)
        alike[one] = maxOf(alike[one], same)
        alike[other] = maxOf(alike[other], same)
    }
    return alike
}

/** How many words in a row, up to and with [one] and [other], are the same. */
private fun IntArray.sameBackwards(one: Int, other: Int): Int {
    var same = 0
    while (one - same >= 0 && other - same >= 0 && this[one - same] == this[other - same]) same++
    return same
}

private fun IntArray.comparedBackwards(one: Int, other: Int): Int {
    if (one == other) return 0
    val same = sameBackwards(one, other)
    return getOrElse(one - same) { BEFORE_THE_FIRST }.compareTo(getOrElse(other - same) { BEFORE_THE_FIRST })
}

/** The letters of a word that tell it from another by ear alone, as this rule needs them. */
private fun String.bare(): String = buildString {
    for (letter in this@bare) {
        when (letter) {
            in ALEFS_AND_HAMZA -> Unit
            WAW_WITH_HAMZA -> append(WAW)
            YA_WITH_HAMZA, ALEF_AS_YA -> append(YA)
            TA_AS_HA -> append(HA)
            in FIRST_LETTER..LAST_LETTER -> if (letter != TATWEEL) append(letter)
        }
    }
}

private const val BEFORE_THE_FIRST = -1

/** Hamza by itself, the alef with what it may carry, and the alef of the Mushaf's own spelling. */
private const val ALEFS_AND_HAMZA = "\u0621\u0622\u0623\u0625\u0627\u0671"
private const val WAW_WITH_HAMZA = '\u0624'
private const val YA_WITH_HAMZA = '\u0626'
private const val ALEF_AS_YA = '\u0649'
private const val TA_AS_HA = '\u0629'
private const val WAW = '\u0648'
private const val YA = '\u064A'
private const val HA = '\u0647'
private const val TATWEEL = '\u0640'
private const val FIRST_LETTER = '\u0628'
private const val LAST_LETTER = '\u064A'
