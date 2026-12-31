package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion

/** A part of the Quran by its first and its last ayah, both in it. */
data class Span(val first: Ayah, val last: Ayah) {
    operator fun contains(ayah: Ayah): Boolean = ayah >= first && ayah <= last
}

/**
 * The Quran's own counts, handed in: the rules hold none of its data and type none of it. Whoever asks the rules
 * gives them these from the verse data (`:core:quran` on a phone), so that an ayah or a word that is not in the
 * Quran is never shown, whatever an engine or a person says.
 */
interface QuranShape {
    /** How many ayahs surah [surah] has, or 0 when there is no such surah. */
    fun ayahsIn(surah: Int): Int

    /**
     * How many words [ayah] has, as the wheel draws them and as the engine's word numbers are read (the proof that
     * the two agree is layer 1 of docs/testing/verse-tracking.md), or 0 when there is no such ayah.
     */
    fun wordsIn(ayah: Ayah): Int

    /**
     * How many words in a row, up to and with word [word] of [ayah], are read the same at another place of the
     * Quran, and 0 when that word is nowhere else ([wordsReadAlike]). By so many words nobody can tell the two
     * places apart. Asked only for a word that is in the Quran.
     */
    fun alike(ayah: Ayah, word: Int): Int

    /** The first and the last ayah of hizb [number], or null when there is no such hizb. */
    fun hizb(number: Int): Span?
}

/** The Mushaf's order. */
internal operator fun Ayah.compareTo(other: Ayah): Int = compareValuesBy(this, other, Ayah::surah, Ayah::ayah)

/** Whether [ayah] is an ayah of the Quran. */
fun QuranShape.has(ayah: Ayah): Boolean = ayah.surah >= 1 && ayah.ayah >= 1 && ayah.ayah <= ayahsIn(ayah.surah)

/** Whether word [word] of [ayah] is a word of the Quran. */
fun QuranShape.has(ayah: Ayah, word: Int): Boolean = has(ayah) && word >= 1 && word <= wordsIn(ayah)

/** The ayah after [ayah], into the next surah at a surah's end, or null after the Quran's last. */
fun QuranShape.after(ayah: Ayah): Ayah? = when {
    !has(ayah) -> null
    ayah.ayah < ayahsIn(ayah.surah) -> Ayah(ayah.surah, ayah.ayah + 1)
    else -> Ayah(ayah.surah + 1, 1).takeIf { has(it) }
}

/** The ayah before [ayah], into the surah before at a surah's start, or null before the Quran's first. */
fun QuranShape.before(ayah: Ayah): Ayah? = when {
    !has(ayah) -> null
    ayah.ayah > 1 -> Ayah(ayah.surah, ayah.ayah - 1)
    else -> Ayah(ayah.surah - 1, ayahsIn(ayah.surah - 1)).takeIf { has(it) }
}

/** The ayahs a portion holds, or null when it names something that is not in the Quran, or runs backwards. */
fun QuranShape.span(portion: Portion): Span? {
    val span = when (portion) {
        is Portion.Hizb -> hizb(portion.number)
        is Portion.Juz -> {
            val second = portion.number * Portion.HIZBS_IN_A_JUZ
            val first = hizb(second - Portion.HIZBS_IN_A_JUZ + 1)
            val last = hizb(second)
            if (first == null || last == null) null else Span(first.first, last.last)
        }
        is Portion.Surah -> Span(Ayah(portion.number, 1), Ayah(portion.number, ayahsIn(portion.number)))
        is Portion.Range -> Span(portion.from, portion.to)
    }
    return span?.takeIf { has(it.first) && has(it.last) && it.first <= it.last }
}

/**
 * How many words [word] of [ayah] is ahead of [from] in the order of recitation, or null when it is behind it or
 * more than [within] words ahead. A place with no word (a person put it) stands for its whole ayah: every word of
 * that ayah is no step from it, and the first word of the next ayah is one step.
 */
internal fun QuranShape.ahead(from: Place, ayah: Ayah, word: Int, within: Int): Int? {
    val steps = when {
        ayah == from.ayah -> if (from.word == null) 0 else word - from.word
        ayah < from.ayah -> null
        else -> {
            val toItsEnd = if (from.word == null) 0 else wordsIn(from.ayah) - from.word
            across(toItsEnd, from.ayah, ayah, within, { after(it) }) { word }
        }
    }
    return steps?.takeIf { it in 0..within }
}

/** How many words [word] of [ayah] is behind [from], or null when it is ahead of it or more than [within] behind. */
internal fun QuranShape.behind(from: Place, ayah: Ayah, word: Int, within: Int): Int? {
    val steps = when {
        ayah == from.ayah -> if (from.word == null) 0 else from.word - word
        ayah > from.ayah -> null
        else -> across((from.word ?: 1) - 1, from.ayah, ayah, within, { before(it) }) { words -> 1 + words - word }
    }
    return steps?.takeIf { it in 0..within }
}

/**
 * The words walked from the edge of [from], [toItsEdge] words away, ayah by ayah along [step] to [to], and [into] it
 * (given its words): or null when [to] is not reached within [within] words.
 */
private fun QuranShape.across(
    toItsEdge: Int,
    from: Ayah,
    to: Ayah,
    within: Int,
    step: (Ayah) -> Ayah?,
    into: (Int) -> Int,
): Int? {
    var steps = toItsEdge
    var at = step(from)
    while (at != null && at != to && steps < within) {
        steps += wordsIn(at).coerceAtLeast(1)
        at = step(at)
    }
    return if (at == to) steps + into(wordsIn(to).coerceAtLeast(1)) else null
}
