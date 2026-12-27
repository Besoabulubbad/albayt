package app.albayt.core.designsystem.component

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.designsystem.loadedPageFontFamily
import app.albayt.core.designsystem.verseLayoutAhead
import app.albayt.core.model.PageFont
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.max

// What a verse wheel rolls through: the ayahs on hand, each laid out ahead of the wheel, and from them where every
// rest is and how far it is from one to the next.

/**
 * The ayahs a verse wheel can show, by their places in the Mushaf's order, from 0 to [last]. [verse] answers what is
 * on hand: null for an ayah that has not been read yet, where the wheel stops until it is. A wheel is given a new
 * run whenever more is on hand; the words of an ayah it had before are the same words.
 */
@Stable
class WheelRun(val last: Int, private val verse: (Int) -> WheelVerse?) {
    private val asked = HashMap<Int, WheelVerse>()

    internal fun at(place: Int): WheelVerse? =
        if (place !in 0..last) null else asked[place] ?: verse(place)?.also { asked[place] = it }
}

/** An ayah laid out whole at both of the wheel's sizes, in the font it was given then. */
internal class ReadyVerse(val of: WheelVerse, val family: FontFamily?, val band: PlacedVerse, val beside: PlacedVerse) {
    private val cuts = HashMap<VerseLines, PlacedVerse>()

    /** Its first [count] lines beside the band, or with [fromEnd] its last. */
    fun cut(count: Int, fromEnd: Boolean): PlacedVerse =
        VerseLines(count, fromEnd).let { lines -> cuts.getOrPut(lines) { beside.shown(lines) } }

    /** Whether this is [verse] as it should be drawn now: the same words, in the font its page has now. */
    fun isStill(verse: WheelVerse): Boolean = of === verse || (of.words === verse.words && of.font == verse.font)
}

/** How a wheel's verses are laid out: at the band's size and beside it, each in its own width. */
internal class WheelSetting(
    private val band: VerseSetting,
    private val bandWidth: Int,
    private val beside: VerseSetting,
    private val besideWidth: Int,
) {
    fun lay(verse: WheelVerse, family: FontFamily?) = ReadyVerse(
        of = verse,
        family = family,
        band = band.place(verse.words, verse.page, family, bandWidth),
        beside = beside.place(verse.words, verse.page, family, besideWidth),
    )
}

/**
 * The ayahs of a [wheel] that are ready to be drawn, laid out by one [setting]. They are laid out ahead of the wheel
 * on both sides of where it is, off the main thread, the nearest first ([keepReady]): a wheel that rolls only moves
 * drawings that exist.
 *
 * - **What is shown keeps its font.** An ayah whose page's own font arrives while the ayah is on the wheel stays as
 *   it is drawn, and takes its own font once it is out of sight: a verse never changes its font while it is read.
 * - **It is never empty for being late.** An ayah that is on hand and was not laid out when the wheel reached it is
 *   laid out there and then ([ready]).
 */
@Stable
internal class WheelShelf(private val setting: WheelSetting, private val wheel: VerseWheelState) {
    private val verses = HashMap<Int, ReadyVerse>()
    private val families = HashMap<PageFont.Exact, FontFamily>()

    /** Counts what was put on the shelf or taken from it: what was worked out from it before is worked out again. */
    var turns = 0
        private set

    /** Changes when an ayah that is drawn now, or may be the next moment, is ready: what draws the wheel reads it. */
    var near by mutableIntStateOf(0)
        private set

    /** Whether anything is laid out ahead here: for a picture nothing is, and nothing is waited for. */
    var laysAhead = false
        private set

    /** The ayah at [place], where it is ready. */
    operator fun get(place: Int): ReadyVerse? = verses[place]

    /** The ayah at [place], laid out now if it was not; null where it is not on hand. */
    fun ready(place: Int, run: WheelRun): ReadyVerse? {
        verses[place]?.let { return it }
        val verse = run.at(place) ?: return null
        return put(place, setting.lay(verse, verse.font.family()))
    }

    /** Lays out what is on hand around the wheel and is not ready, one ayah after another, for as long as it stands. */
    suspend fun keepReady(book: () -> WheelBook) {
        laysAhead = true
        while (true) {
            val now = book()
            val at = wheel.place
            val next = next(now, at)
            if (next == null) {
                snapshotFlow { book() to wheel.place }.first { (latest, place) -> latest !== now || place != at }
                continue
            }
            val (place, verse) = next
            val exact = verse.font as? PageFont.Exact
            val known = exact?.let(families::get)
            val laid = withContext(verseLayoutAhead) {
                setting.lay(verse, known ?: exact?.let(::loadedPageFontFamily))
            }
            if (exact != null && laid.family != null) families[exact] = laid.family
            // The wheel may have reached it meanwhile, and laid it out itself: what is seen is left as it is.
            if (place !in verses || !wheel.sees(place)) put(place, laid)
            if (place - wheel.place in NEAR || place in now.aroundReciter) near++
            forget(book())
        }
    }

    /** The ayah to lay out next: what the wheel at [at] draws, then what is around the reciter, then the nearest. */
    private fun next(book: WheelBook, at: Int): Pair<Int, WheelVerse>? {
        fun missing(place: Int): Pair<Int, WheelVerse>? {
            val verse = book.run.at(place) ?: return null
            val ready = verses[place] ?: return place to verse
            return if (ready.isStill(verse) || wheel.sees(place)) null else place to verse
        }
        fun around(ayahs: IntRange) = ayahs.firstNotNullOfOrNull { missing(at + it) ?: missing(at - it) }
        return around(0..DRAWN) ?: book.aroundReciter.firstNotNullOfOrNull(::missing) ?: around(DRAWN..AHEAD)
    }

    private fun put(place: Int, verse: ReadyVerse): ReadyVerse {
        verses[place] = verse
        turns++
        return verse
    }

    private fun PageFont.family(): FontFamily? = (this as? PageFont.Exact)?.let { exact ->
        families[exact] ?: loadedPageFontFamily(exact)?.also { families[exact] = it }
    }

    /** What the wheel has left far behind is let go, with the fonts that nothing here is drawn in any more. */
    private fun forget(book: WheelBook) {
        if (verses.size <= KEPT) return
        val near = wheel.place - FAR..wheel.place + FAR
        if (!verses.keys.removeAll { it !in near && it !in book.aroundReciter }) return
        val inUse = verses.values.mapTo(HashSet()) { it.of.font }
        families.keys.retainAll { it in inUse }
        turns++
    }

    private companion object {
        /** On each side of the wheel, the ayahs it draws at rest. */
        const val DRAWN = 2

        /** How many ayahs are kept ready on each side of the wheel: about what the fastest fling passes. */
        const val AHEAD = 40

        /** How far the wheel goes from an ayah before it is let go, and how many are held before any is. */
        const val FAR = 60
        const val KEPT = 130

        /** From the band: the places whose ayahs are drawn, or are about to be. */
        val NEAR = -3..4
    }
}

/**
 * A wheel's ayahs as its motion reads them: what each of them needs of the room, where the wheel stands at rest on
 * each ([rest]), and how far a finger travels from one to the next ([travel]). [reciter] is the place of the
 * reciter's ayah, and with [marked] that ayah has its mark beside the band.
 */
internal class WheelBook(
    val run: WheelRun,
    val shelf: WheelShelf,
    val sizes: WheelSizes,
    val reciter: Int,
    val marked: Boolean,
) {
    private val rests = HashMap<Int, WheelRest>()
    private var asOf = shelf.turns

    /** The reciter's ayah with those the wheel passes as it returns: kept ready wherever the person has rolled it. */
    val aroundReciter: IntRange = reciter - 4..reciter + 4

    /** Whether a wheel that returns to the reciter finds its ayahs ready; true where nothing is laid out ahead. */
    val reciterIsReady: Boolean
        get() = shelf.near >= 0 && (!shelf.laysAhead || aroundReciter.all { shelf[it] != null || run.at(it) == null })

    /** Whether the ayah at [place] and those drawn around it are ready, as far as they are on hand. */
    fun stands(place: Int): Boolean =
        shelf[place] != null && (place - 1..place + 2).all { shelf[it] != null || run.at(it) == null }

    private fun ayah(place: Int): WheelAyah? = shelf.ready(place, run)?.let { ready ->
        WheelAyah(ready.band.height, ready.beside.lines, marked && place == reciter)
    }

    /** The wheel at rest on [place], or null where that ayah is not on hand. */
    fun rest(place: Int): WheelRest? {
        val at = ayah(place) ?: return null
        val around = listOf(ayah(place - 1), ayah(place + 1), ayah(place + 2))
        if (asOf != shelf.turns) {
            asOf = shelf.turns
            rests.clear()
        }
        return rests.getOrPut(place) { WheelRest.on(sizes, at, around[0], around[1], around[2]) }
    }

    /**
     * How far a finger travels to bring the ayah after [place] into the band, once the ayah in it has been read to
     * its end: as far as that ayah itself moves on the screen, so that it stays under the finger. Null after the
     * last ayah on hand.
     */
    fun travel(place: Int): Float? {
        val from = rest(place) ?: return null
        val to = rest(place + 1) ?: return null
        val through = from.shows + sizes.gap
        return max(through - (to.bandTop - from.bandTop), through / 2).toFloat()
    }

    /** From the start of the ayah at [place] in the band to the start of the next, in the finger's own distance. */
    fun span(place: Int): Float = (rest(place)?.inside ?: 0) + (travel(place) ?: 0f)
}
