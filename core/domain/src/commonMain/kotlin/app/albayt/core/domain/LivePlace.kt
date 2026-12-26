package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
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

/**
 * An ayah as a live's page shows it: the verse whole, from the verse data ([ayah]), the name of its surah, its juz,
 * and its own words with their marks for a screen reader ([spoken]), whatever is drawn.
 */
data class LiveVerse(val ayah: Ayah, val surahName: String, val juz: Int, val spoken: String) {
    val key: AyahKey get() = ayah.key
}

/**
 * The ayah a live's wheel holds in its band ([at]), with the one before it and the two after it in the Mushaf's
 * order (design v10 L3a). There is none before the first ayah of the Quran, and none after its last.
 */
data class VersesAround(val before: LiveVerse?, val at: LiveVerse, val after: List<LiveVerse>)

/**
 * The verses a live's page draws (design v10 L3a, L3d, L4a): the ayah at an address the service sent, with those
 * around it, each whole and from the verse data. The rules of a live hold none of the Quran's data
 * (docs/specs/live-rules.md), so an address is checked here: one that names no ayah is answered with nothing, and
 * the page then shows no verse, never one that was guessed.
 *
 * A verse outside its page is drawn in its page's own font ([font]), as every such verse is (ADR 0036).
 */
class LiveVerses(private val quran: QuranReader, private val fonts: VerseFonts) {
    private val verses = ListVerses(quran)

    /** The ayah at [surah] and [ayah] with those around it, or null where the Quran has no such ayah. */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun around(surah: Int, ayah: Int): AppResult<VersesAround?> {
        val surahs = quran.surahs().orReturn { return it }
        val at = surahs.keyOf(surah, ayah) ?: return AppResult.Success(null)
        val keys = listOfNotNull(surahs.step(at, -1), at, surahs.step(at, 1), surahs.step(at, 2))
        val found = verses.of(keys).orReturn { return it }
        val drawn = found.map { one ->
            val juz = quran.juz(one.ayah.key).orReturn { return it }
            LiveVerse(one.ayah, one.surahName, juz, one.marked.words.joinToString(" "))
        }
        val middle = drawn.indexOfFirst { it.key == at }
        return AppResult.Success(VersesAround(drawn.getOrNull(middle - 1), drawn[middle], drawn.drop(middle + 1)))
    }

    /** The address [by] ayahs from [surah]:[ayah] in the Mushaf's order, or null where there is none. */
    suspend fun step(surah: Int, ayah: Int, by: Int): AppResult<AyahKey?> {
        val surahs = quran.surahs().orReturn { return it }
        return AppResult.Success(surahs.keyOf(surah, ayah)?.let { surahs.step(it, by) })
    }

    /** The font of [page], for a verse drawn outside it: the fallback first, then the page's own once it is here. */
    fun font(page: Int): Flow<PageFont> = fonts.font(page)

    private fun List<Surah>.keyOf(surah: Int, ayah: Int): AyahKey? {
        val count = firstOrNull { it.number == surah }?.ayahCount ?: return null
        return if (ayah in 1..count) AyahKey(surah, ayah) else null
    }

    /** [by] ayahs on from [from], across the surahs as the Mushaf orders them. */
    private fun List<Surah>.step(from: AyahKey, by: Int): AyahKey? {
        var surah = from.surah
        var ayah = from.ayah + by
        while (ayah < 1) {
            surah -= 1
            ayah += firstOrNull { it.number == surah }?.ayahCount ?: return null
        }
        while (true) {
            val count = firstOrNull { it.number == surah }?.ayahCount ?: return null
            if (ayah <= count) return AyahKey(surah, ayah)
            ayah -= count
            surah += 1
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
