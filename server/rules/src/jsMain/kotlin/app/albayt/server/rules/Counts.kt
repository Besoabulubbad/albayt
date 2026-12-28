package app.albayt.server.rules

import app.albayt.core.live.Ayah
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.Span

/** The Quran's counts as the program read them from the verse data: [ayahs] of each surah, [words] of each ayah. */
internal class Counts(private val ayahs: Array<Int>, private val words: Array<Int>) : QuranShape {
    /** How many ayahs come before each surah. */
    private val before = ayahs.runningFold(0, Int::plus)

    init {
        require(before.last() == words.size) { "The counts of the surahs and of the ayahs do not agree" }
    }

    override fun ayahsIn(surah: Int): Int = ayahs.getOrElse(surah - 1) { 0 }

    override fun wordsIn(ayah: Ayah): Int =
        if (ayah.ayah in 1..ayahsIn(ayah.surah)) words[before[ayah.surah - 1] + ayah.ayah - 1] else 0

    /** The program is given no hizb: it is held to no range. */
    override fun hizb(number: Int): Span? = null
}
