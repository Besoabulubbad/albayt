package app.albayt.core.audio.radio

/**
 * A station's loop as arithmetic (design v10 R1, brief §6.2: "every station recites the Quran from start to end, and
 * everyone hears the same moment"): the surahs follow one another in the table's order, and after the last comes the
 * first again. Given the moment a loop began and any moment, [at] says which surah is on air, how far into it, which
 * comes after it and when the change comes.
 *
 * **What it does not decide.** How long a surah is on air ([lengthsMs]) is given: whether that is the file's length
 * or the last ayah's end, and whether what a file holds before the first ayah counts, is still open (the stage's map,
 * open points 7 and 8). Where the moment a loop began comes from, and whose clock the moment is read on, is open too
 * (points 1 to 5 and 9). This class reads no clock and nothing else: the same three inputs give the same answer on
 * every phone, at any time.
 *
 * **Exact.** Every moment and length is a whole number of milliseconds on one clock, and nothing is added up as time
 * passes: a place is worked out from the two moments alone, so it does not drift however long a loop has run. The
 * loop is taken as running for ever in both directions, so a moment before [at]'s `loopBeganMs` has its place too. A
 * moment exactly on a change belongs to the surah that begins there.
 *
 * @param lengthsMs how long each surah is on air, in order: the first entry is surah 1. It is refused when it is
 * empty, when a length is zero or less, or when the loop's whole length is more than a [Long] holds.
 */
internal class RadioSchedule(lengthsMs: List<Long>) {

    private val lengths: LongArray = lengthsMs.toLongArray()

    /** Where each surah begins in the loop, in milliseconds from the loop's start; one more entry holds the end. */
    private val starts: LongArray

    init {
        require(lengths.isNotEmpty()) { "A station's table of lengths is empty: it needs one length for each surah" }
        starts = LongArray(lengths.size + 1)
        lengths.forEachIndexed { index, length ->
            require(length > 0) {
                "Surah ${index + 1} has a length of $length ms in the station's table: a length is 1 ms or more"
            }
            require(length <= Long.MAX_VALUE - starts[index]) {
                "The station's table is longer than can be counted in milliseconds: it overflows at surah ${index + 1}"
            }
            starts[index + 1] = starts[index] + length
        }
    }

    /** How many surahs the loop holds. */
    val surahs: Int get() = lengths.size

    /** One whole loop, from the first surah's start to its next start. */
    val loopMs: Long get() = starts[lengths.size]

    /**
     * What is on air at [momentMs] in a loop that began (or will begin) at [loopBeganMs], both in milliseconds on
     * the same clock. Defined for every pair of moments a [Long] holds.
     */
    fun at(loopBeganMs: Long, momentMs: Long): RadioPlace {
        // Each moment is brought into one loop before the two are compared, so the difference of two far moments
        // never has to fit in a Long.
        val inLoop = (momentMs.mod(loopMs) - loopBeganMs.mod(loopMs)).mod(loopMs)
        val index = indexAt(inLoop)
        return RadioPlace(
            surah = index + 1,
            intoMs = inLoop - starts[index],
            lengthMs = lengths[index],
            nextSurah = (index + 1) % lengths.size + 1,
            momentMs = momentMs,
        )
    }

    /** The surah whose time holds [inLoop]: the last one that has begun, found by halving. */
    private fun indexAt(inLoop: Long): Int {
        var low = 0
        var high = lengths.size - 1
        while (low < high) {
            val middle = (low + high + 1) ushr 1
            if (starts[middle] <= inLoop) low = middle else high = middle - 1
        }
        return low
    }
}

/**
 * A station's place at [momentMs]: [surah] (from 1) is on air and [intoMs] of its [lengthMs] have passed;
 * [nextSurah] follows it, which is the first surah after the last, and the same surah in a table of one.
 */
internal data class RadioPlace(
    val surah: Int,
    val intoMs: Long,
    val lengthMs: Long,
    val nextSurah: Int,
    val momentMs: Long,
) {
    /** How long until [nextSurah] begins: always 1 ms or more, since a moment on a change is the new surah's. */
    val untilChangeMs: Long get() = lengthMs - intoMs

    /**
     * The moment [nextSurah] begins, on the clock of [momentMs]; always later than it. The one answer that is not
     * defined everywhere: within one surah of the last moment a [Long] holds (some 292 million years on) the change
     * cannot be written down, and asking for it there is refused.
     */
    val changeAtMs: Long
        get() {
            check(momentMs <= Long.MAX_VALUE - untilChangeMs) {
                "The next change after $momentMs ms is past the last moment that can be counted in milliseconds"
            }
            return momentMs + untilChangeMs
        }
}
