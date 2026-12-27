package app.albayt.feature.live

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.LiveVerses
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlin.math.abs

/**
 * The ayahs a wheel has on hand, by their places in the Mushaf's order, and the place of the Quran's [last] ayah. The
 * page of each of them has its font in the page's state from the same moment.
 */
data class VersesOnHand(val last: Int, val verses: Map<Int, LiveVerse>)

/**
 * Reads the ayahs of a live's wheel ahead of it, on both sides of where it is, with the font of each page they are
 * printed on: a wheel that rolls never waits for the phone's storage. What stands around the reciter's ayah is read
 * first and kept, wherever the person has rolled the wheel, so that the way back to him is always there.
 *
 * It is the page's own and works in its scope ([launch]); [changed] is told each time there is more on hand.
 */
internal class VersesAhead(
    private val verses: LiveVerses,
    private val launch: (suspend () -> Unit) -> Job,
    private val changed: () -> Unit,
) {
    private val onHand = HashMap<Int, LiveVerse>()
    private val followed = HashMap<Int, Followed>()
    private var reading: Job? = null
    private var last = -1
    private var reciter: Int? = null
    private var wheel: Int? = null

    /** A page whose font is followed, and whether the first word of it came. */
    private class Followed(val known: CompletableDeferred<Unit>) {
        var following: Job? = null
    }

    /** The ayahs on hand and the fonts of their pages, as they are now. */
    val now: VersesOnHand get() = VersesOnHand(last, onHand.toMap())
    var fonts: Map<Int, PageFont> = emptyMap()
        private set

    /** Why the ayahs around the reciter could not be read, or null. */
    var failure: AppError? = null
        private set

    operator fun get(place: Int): LiveVerse? = onHand[place]

    /** Whether the wheel can stand on [place]: its ayah is on hand, with all that is drawn around it. */
    fun stands(place: Int): Boolean = last >= 0 && around(place).all(onHand::containsKey)

    /** The reciter is at the ayah at [reciter] and the wheel at that at [wheel]: what is not on hand is read. */
    fun keep(reciter: Int, wheel: Int) {
        this.reciter = reciter
        this.wheel = wheel
        failure = null
        if (reading?.isActive != true) reading = launch(::read)
    }

    /** There is no place to read around any more. */
    fun drop() {
        reciter = null
        wheel = null
        failure = null
        reading?.cancel()
    }

    private suspend fun read() {
        while (true) {
            val next = next() ?: return
            when (val got = got(next)) {
                is AppResult.Success -> {
                    got.value.forEach { onHand[it.place] = it }
                    forget()
                    changed()
                }
                is AppResult.Failure -> {
                    // What is only ahead is asked for again when the wheel next moves; the reciter's ayah is said.
                    failure = got.error.takeIf { reciter?.let(::stands) != true }
                    if (failure != null) changed()
                    return
                }
            }
        }
    }

    /** The ayahs at [places], each page of theirs with its font known. */
    private suspend fun got(places: IntRange): AppResult<List<LiveVerse>> {
        if (last < 0) {
            when (val end = verses.last()) {
                is AppResult.Success -> last = end.value
                is AppResult.Failure -> return end
            }
        }
        val got = verses.at(places)
        if (got is AppResult.Success) got.value.map { it.ayah.page }.distinct().forEach { follow(it) }
        return got
    }

    /**
     * The run to read next, or null when all there should be is on hand: around the reciter, around the wheel, then
     * on from the wheel on whichever side it is nearer to the end of what there is.
     */
    private fun next(): IntRange? {
        val reciter = reciter ?: return null
        val wheel = wheel ?: reciter
        return if (last < 0) {
            AROUND.first + reciter..AROUND.last + reciter
        } else {
            listOf(reciter, wheel).firstNotNullOfOrNull { place ->
                around(place).filter { it !in onHand }.takeIf { it.isNotEmpty() }?.let { it.min()..it.max() }
            } ?: onFrom(wheel)
        }
    }

    /** What to read next on one side of the ayah at [wheel], which is on hand with those around it. */
    private fun onFrom(wheel: Int): IntRange? {
        val on = generateSequence(wheel) { it + 1 }.first { it !in onHand }
        val back = generateSequence(wheel) { it - 1 }.first { it !in onHand }
        val onwards = (on..minOf(on + RUN - 1, last)).takeIf { on <= last && isNear(on - 1, wheel) }
        val backwards = (maxOf(back - RUN + 1, 0)..back).takeIf { back >= 0 && isNear(back + 1, wheel) }
        return when {
            onwards == null || backwards == null -> onwards ?: backwards
            on - wheel <= wheel - back -> onwards
            else -> backwards
        }
    }

    /** Whether what is on hand ends at [place] too near to the ayah at [wheel]. */
    private fun isNear(place: Int, wheel: Int): Boolean {
        val pages = abs(onHand.getValue(place).ayah.page - onHand.getValue(wheel).ayah.page)
        return pages < PAGES && place in wheel - AYAHS..wheel + AYAHS
    }

    private fun around(place: Int): IntRange = maxOf(place + AROUND.first, 0)..minOf(place + AROUND.last, last)

    /** The font of [page]: known before this answers, and followed until the page's own is here. */
    private suspend fun follow(page: Int) {
        val follows = followed.getOrPut(page) {
            Followed(CompletableDeferred()).also { new ->
                new.following = launch {
                    try {
                        verses.font(page).collect { font ->
                            fonts = fonts + (page to font)
                            if (!new.known.complete(Unit)) changed()
                        }
                    } finally {
                        // A font that could not be told of is the fallback: the verse is not kept from the wheel.
                        new.known.complete(Unit)
                    }
                }
            }
        }
        follows.known.await()
    }

    /** What the wheel has left far behind is let go, with the fonts of the pages nothing on hand is printed on. */
    private fun forget() {
        val wheel = wheel ?: return
        // Until the wheel can stand at a new place, it stands where it was.
        val near = reciter?.takeIf(::stands)?.let(::around) ?: return
        val kept = wheel - KEPT..wheel + KEPT
        if (!onHand.keys.removeAll { it !in kept && it !in near }) return
        val pages = onHand.values.mapTo(HashSet()) { it.ayah.page }
        followed.keys.filter { it !in pages }.forEach { followed.remove(it)?.following?.cancel() }
        fonts = fonts.filterKeys { it in pages }
    }

    private companion object {
        /** What a wheel draws around the ayah in its band, and the one more it needs to roll on. */
        val AROUND = -2..3

        /** How many ayahs are read at once. */
        const val RUN = 16

        /**
         * How far ahead of the wheel ayahs are on hand: ten pages, or in the short surahs a hundred and twenty ayahs.
         * That is more than the hardest throw passes. The phone keeps thirty pages' fonts ready to be read (ADR 0016).
         */
        const val PAGES = 10
        const val AYAHS = 120

        /** And how far behind it they are let go. */
        const val KEPT = 200
    }
}
