package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.Span
import app.albayt.core.tracking.wordsReadAlike
import java.io.File

/** The Quran's counts from a file of lines (surah, ayah, its words), made from the verse data by `counts.py`. */
class Counts(file: File) : QuranShape {
    private val written = file.readLines().map { it.split('\t') }
        .associate { (surah, ayah, words) -> Ayah(surah.toInt(), ayah.toInt()) to words.split(' ') }
    private val words = written.mapValues { it.value.size }
    private val lengths = words.keys.groupingBy { it.surah }.eachCount()
    private val before = words.keys.zip(words.values.runningFold(0, Int::plus)).toMap()
    private val alike = wordsReadAlike(written.values.flatten())

    override fun ayahsIn(surah: Int): Int = lengths[surah] ?: 0
    override fun wordsIn(ayah: Ayah): Int = words[ayah] ?: 0
    override fun alike(ayah: Ayah, word: Int): Int = alike[before.getValue(ayah) + word - 1]

    /** No replay is held to a hizb: each is held to the ayahs that are recited in it. */
    override fun hizb(number: Int): Span? = null
}
