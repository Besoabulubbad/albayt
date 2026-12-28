package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.map
import app.albayt.core.common.net
import app.albayt.core.live.LiveId
import app.albayt.core.live.PresenceAsk
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import app.albayt.core.realtime.Lives
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * An ayah as a live's page shows it: the verse whole, from the verse data ([ayah]), the name of its surah, its juz,
 * its own words with their marks for a screen reader ([spoken]), whatever is drawn, and its [place] in the Mushaf's
 * order, from 0: what the wheel counts by, across the surahs.
 */
data class LiveVerse(val ayah: Ayah, val surahName: String, val juz: Int, val spoken: String, val place: Int) {
    val key: AyahKey get() = ayah.key
}

/**
 * The verses a live's page draws (design v10 L3a, L3d, L4a): the ayah at an address the service sent, and those
 * around it as far as the person rolls the wheel, each whole and from the verse data. The rules of a live hold none
 * of the Quran's data (docs/specs/live-rules.md), so an address is checked here: one that names no ayah has no
 * place, and the page then shows no verse, never one that was guessed.
 *
 * Everything is read and put together off the main thread: a wheel reads ahead while it rolls.
 *
 * A verse outside its page is drawn in its page's own font ([font]), as every such verse is (ADR 0036).
 */
class LiveVerses(
    private val quran: QuranReader,
    private val fonts: VerseFonts,
    private val dispatchers: DispatcherProvider,
) {
    /** The place of the ayah at [surah] and [ayah] in the Mushaf's order, from 0; null where the Quran has none. */
    suspend fun placeOf(surah: Int, ayah: Int): AppResult<Int?> {
        val surahs = quran.surahs().orReturn { return it }
        val index = surahs.indexOfFirst { it.number == surah }
        val known = index >= 0 && ayah in 1..surahs[index].ayahCount
        return AppResult.Success(if (known) surahs.take(index).sumOf { it.ayahCount } + ayah - 1 else null)
    }

    /** The place of the last ayah of the Quran. */
    suspend fun last(): AppResult<Int> {
        val surahs = quran.surahs().orReturn { return it }
        return AppResult.Success(surahs.sumOf { it.ayahCount } - 1)
    }

    /** The ayah at the address [key], whole; null where the Quran has none there. */
    suspend fun verse(key: AyahKey): AppResult<LiveVerse?> {
        val place = placeOf(key.surah, key.ayah).orReturn { return it } ?: return AppResult.Success(null)
        return at(place..place).map { it.firstOrNull() }
    }

    /** The ayahs at [places], in the Mushaf's order; a place the Quran does not have gives none. */
    suspend fun at(places: IntRange): AppResult<List<LiveVerse>> = withContext(dispatchers.default) { read(places) }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun read(places: IntRange): AppResult<List<LiveVerse>> {
        val surahs = quran.surahs().orReturn { return it }
        val asked = surahs.keysAt(places)
        // Read anew each time: what the wheel has gone past is let go, and is not kept here either.
        val found = ListVerses(quran).of(asked.map { it.second }).orReturn { return it }
        val verses = found.zip(asked) { one, (place, _) ->
            val juz = quran.juz(one.ayah.key).orReturn { return it }
            LiveVerse(one.ayah, one.surahName, juz, one.marked.words.joinToString(" "), place)
        }
        return AppResult.Success(verses)
    }

    /** The font of [page], for a verse drawn outside it: the fallback first, then the page's own once it is here. */
    fun font(page: Int): Flow<PageFont> = fonts.font(page)

    /** The addresses at [places], each with its place, across the surahs as the Mushaf orders them. */
    private fun List<Surah>.keysAt(places: IntRange): List<Pair<Int, AyahKey>> = buildList {
        var first = 0
        for (surah in this@keysAt) {
            val here = first until first + surah.ayahCount
            for (place in maxOf(here.first, places.first)..minOf(here.last, places.last)) {
                add(place to AyahKey(surah.number, place - first + 1))
            }
            first += surah.ayahCount
        }
    }
}

/**
 * Leaving a live when its page is gone (docs/specs/screens/live.md, "The listener's page"): the page was closed by
 * the phone's own way back, or the app's history dropped it, and nothing of the page is left to ask. The service is
 * told all the same, so that a person who went away is not counted as listening. It outlives the page and is never
 * cancelled with it; a leaving that does not reach the service is, to the service, a phone that dropped.
 */
class LiveLeaving(private val lives: Lives, dispatchers: DispatcherProvider) {
    private val afterLeaving = CoroutineScope(SupervisorJob() + dispatchers.io + net())

    fun leave(live: LiveId) {
        afterLeaving.launch { lives.ask(live, PresenceAsk.Leave) }
    }
}
