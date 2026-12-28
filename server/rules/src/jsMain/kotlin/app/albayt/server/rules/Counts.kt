@file:OptIn(ExperimentalJsExport::class)

package app.albayt.server.rules

import app.albayt.core.live.Ayah
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.Span
import app.albayt.core.tracking.wordsReadAlike

/**
 * For each of the Quran's [words], in the Mushaf's order, how many in a row are read the same at another place: what
 * every [Follow] is given. The program works it out once, as it starts.
 */
@JsExport
fun readAlike(words: Array<String>): Array<Int> = wordsReadAlike(words.asList()).toTypedArray()

/**
 * The Quran's counts as the program read them from the verse data: [ayahs] of each surah, [words] of each ayah, and
 * of each word what [readAlike] says.
 */
internal class Counts(
    private val ayahs: Array<Int>,
    private val words: Array<Int>,
    private val alike: Array<Int>,
) : QuranShape {
    /** How many ayahs come before each surah. */
    private val before = ayahs.runningFold(0, Int::plus)

    /** How many words come before each ayah. */
    private val wordsBefore = words.runningFold(0, Int::plus)

    init {
        require(before.last() == words.size) { "The counts of the surahs and of the ayahs do not agree" }
        require(wordsBefore.last() == alike.size) { "The counts of the ayahs and of the words do not agree" }
    }

    override fun ayahsIn(surah: Int): Int = ayahs.getOrElse(surah - 1) { 0 }

    override fun wordsIn(ayah: Ayah): Int =
        if (ayah.ayah in 1..ayahsIn(ayah.surah)) words[numberOf(ayah)] else 0

    override fun alike(ayah: Ayah, word: Int): Int = alike[wordsBefore[numberOf(ayah)] + word - 1]

    /** [ayah]'s number among all, from 0. */
    private fun numberOf(ayah: Ayah): Int = before[ayah.surah - 1] + ayah.ayah - 1

    /** The program is given no hizb: it is held to no range. */
    override fun hizb(number: Int): Span? = null
}
