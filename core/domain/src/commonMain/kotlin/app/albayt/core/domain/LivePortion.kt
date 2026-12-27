package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader

/** An ayah's place as the reciter's page says it: its address, its surah's name, and the Mushaf page it is on. */
data class PlaceInMushaf(val key: AyahKey, val surahName: String, val page: Int)

/** What a live recites, in the Mushaf: the [portion] as it was announced, and the ayahs it goes [from] and [to]. */
data class PortionInMushaf(val portion: Portion, val from: PlaceInMushaf, val to: PlaceInMushaf)

/**
 * Where a live's portion is in the Mushaf, for its reciter's page (the brief, 7.8: "this opens the Mushaf at the
 * right page"), and where any ayah of it is. The rules of a live hold none of the Quran's data
 * (docs/specs/live-rules.md), so an address is checked here: one that names no ayah is answered with nothing.
 */
class LivePortions(private val quran: QuranReader, private val content: ContentReader) {

    /** [portion] from its first ayah to its last, or null where one of its ends is no ayah of the Quran. */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun of(portion: Portion): AppResult<PortionInMushaf?> {
        val (from, to) = when (portion) {
            is Portion.Hizb -> hizbs(portion.number, portion.number).orReturn { return it }
            is Portion.Juz -> hizbs(portion.lastHizbOf() - 1, portion.lastHizbOf()).orReturn { return it }
            is Portion.Surah -> {
                val surah = quran.surahs().orReturn { return it }.firstOrNull { it.number == portion.number }
                surah?.let { AyahKey(it.number, 1) to AyahKey(it.number, it.ayahCount) }
            }
            is Portion.Range -> portion.from.key?.let { from -> portion.to.key?.let { to -> from to to } }
        } ?: return AppResult.Success(null)
        val first = place(from).orReturn { return it }
        val last = place(to).orReturn { return it }
        return AppResult.Success(if (first == null || last == null) null else PortionInMushaf(portion, first, last))
    }

    /** Where [ayah] is, or null for an address the Quran does not have. */
    suspend fun placeOf(ayah: Ayah): AppResult<PlaceInMushaf?> =
        ayah.key?.let { place(it) } ?: AppResult.Success(null)

    private suspend fun place(key: AyahKey): AppResult<PlaceInMushaf?> {
        val surah = quran.surahs().orReturn { return it }.firstOrNull { it.number == key.surah }
        if (surah == null || key.ayah !in 1..surah.ayahCount) return AppResult.Success(null)
        val page = quran.position(key).orReturn { return it }.page
        return AppResult.Success(PlaceInMushaf(key, surah.name, page))
    }

    /** From the start of hizb [first] to the end of hizb [last]. */
    private suspend fun hizbs(first: Int, last: Int): AppResult<Pair<AyahKey, AyahKey>?> {
        val all = content.hizbs().orReturn { return it }
        val from = all.firstOrNull { it.number == first }?.start
        val to = all.firstOrNull { it.number == last }?.end
        return AppResult.Success(if (from == null || to == null) null else from to to)
    }

    private fun Portion.Juz.lastHizbOf(): Int = number * Portion.HIZBS_IN_A_JUZ

    /** The address, or null for one that can be no ayah's: a live's rules do not check it. */
    private val Ayah.key: AyahKey? get() = if (surah in SURAHS && ayah > 0) AyahKey(surah, ayah) else null

    private companion object {
        val SURAHS = 1..Portion.SURAHS
    }
}
