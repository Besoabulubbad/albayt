package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.Span
import java.io.File

/** The Quran's counts from a file of lines (surah, ayah, words), made from the verse data by `counts.py`. */
class Counts(file: File) : QuranShape {
    private val words = file.readLines().map { it.split('\t').map(String::toInt) }
        .associate { Ayah(it[0], it[1]) to it[2] }
    private val lengths = words.keys.groupingBy { it.surah }.eachCount()

    override fun ayahsIn(surah: Int): Int = lengths[surah] ?: 0
    override fun wordsIn(ayah: Ayah): Int = words[ayah] ?: 0

    /** No replay is held to a hizb: each is held to the ayahs that are recited in it. */
    override fun hizb(number: Int): Span? = null
}
