package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranStudy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the ayah sheet shows (design v8 C3): the ayah, its surah's name, and the visible doors it is in. */
data class AyahAbout(val ayah: Ayah, val surahName: String, val doors: List<String>)

/** Ayahs in Mushaf order, from [from] to [to] inclusive, with their surahs' names, for copying or sharing a range. */
data class Passage(val from: AyahKey, val to: AyahKey, val ayahs: List<Ayah>, val names: Map<Int, String>)

/** Mushaf order: by surah, then ayah. */
val MushafOrder: Comparator<AyahKey> = compareBy<AyahKey> { it.surah }.thenBy { it.ayah }

/**
 * The ayah sheet's actions (design v8 C3): what it says about the ayah, and «احفظ», which keeps the ayah in the
 * reader's default collection («المحفوظات», on the device) or takes it out again.
 */
class AyahActions(
    private val quran: QuranReader,
    private val study: QuranStudy,
    private val collections: CollectionsRepository,
) {
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun about(key: AyahKey): AppResult<AyahAbout> {
        val ayah = quran.ayah(key).orReturn { return it }
        val name = quran.surahs().orReturn { return it }.first { it.number == key.surah }.name
        val doors = study.doorsQuoting(key).orReturn { return it }.filter { it.visible }.map { it.title }
        return AppResult.Success(AyahAbout(ayah, name, doors))
    }

    /** Every ayah between [first] and [second] (either order) in Mushaf order, across surahs if need be. */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun passage(first: AyahKey, second: AyahKey): AppResult<Passage> {
        val (from, to) = if (MushafOrder.compare(first, second) <= 0) first to second else second to first
        val surahs = quran.surahs().orReturn { return it }
        val keys = surahs.filter { it.number in from.surah..to.surah }.flatMap { surah ->
            val start = if (surah.number == from.surah) from.ayah else 1
            val end = if (surah.number == to.surah) to.ayah else surah.ayahCount
            (start..end).map { AyahKey(surah.number, it) }
        }
        val ayahs = keys.map { key -> quran.ayah(key).orReturn { return it } }
        val names = surahs.filter { it.number in from.surah..to.surah }.associate { it.number to it.name }
        return AppResult.Success(Passage(from, to, ayahs, names))
    }

    /** Whether the ayah is in any collection, live. */
    fun saved(key: AyahKey): Flow<Boolean> = collections.placesOf(key).map { it.isNotEmpty() }

    /** Saves the ayah to the default collection, or, when it is already saved, takes it out of every collection. */
    suspend fun toggleSaved(key: AyahKey): Boolean {
        val places = collections.placesOf(key).first()
        return if (places.isEmpty()) {
            collections.setMembership(key, setOf(collections.ensureDefault()))
            true
        } else {
            collections.setMembership(key, emptySet())
            false
        }
    }
}
