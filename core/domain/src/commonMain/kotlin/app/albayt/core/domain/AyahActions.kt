package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.VerseCollection
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** What the ayah sheet shows (design v8 C3): the ayah and its surah's name. */
data class AyahAbout(val ayah: Ayah, val surahName: String)

/** Ayahs in Mushaf order, from [from] to [to] inclusive, with their surahs' names, for copying or sharing a range. */
data class Passage(val from: AyahKey, val to: AyahKey, val ayahs: List<Ayah>, val names: Map<Int, String>)

/** Mushaf order: by surah, then ayah. */
val MushafOrder: Comparator<AyahKey> = compareBy<AyahKey> { it.surah }.thenBy { it.ayah }

/**
 * What a person does with the ayahs they chose in the reader (design v10 Q3, Q3c, Q3d): what is said about an ayah,
 * the words of a range, «علامة», and the person's own collections. All of it is on the device.
 *
 * - **«علامة»** keeps an ayah in «العلامات», the collection that is always there, or takes it out again.
 * - **A collection** is one the person named. An ayah can be in several, and its bookmark is apart from them:
 *   taking the bookmark off leaves the ayah in its collections, and the other way round.
 */
class AyahActions(
    private val quran: QuranReader,
    private val collections: CollectionsRepository,
) {
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun about(key: AyahKey): AppResult<AyahAbout> {
        val ayah = quran.ayah(key).orReturn { return it }
        val name = quran.surahs().orReturn { return it }.first { it.number == key.surah }.name
        return AppResult.Success(AyahAbout(ayah, name))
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

    /** Whether the ayah has its bookmark (it is in «العلامات»), live. */
    fun saved(key: AyahKey): Flow<Boolean> = collections.placesOf(key).map { places -> places.any { it.isDefault } }

    /**
     * Sets the ayah's bookmark, or takes it off when it is set; says which it now is. The collections the ayah is in
     * keep it either way.
     */
    suspend fun toggleSaved(key: AyahKey): Boolean {
        val places = collections.placesOf(key).first()
        val others = places.filterNot { it.isDefault }.mapTo(HashSet()) { it.collectionId }
        val saving = places.none { it.isDefault }
        collections.setMembership(key, if (saving) others + collections.ensureDefault() else others)
        return saving
    }

    /** The collections the person named, in the order they were made. «العلامات» is not one of them. */
    fun collections(): Flow<List<VerseCollection>> =
        collections.collections().map { all -> all.filterNot { it.isDefault } }

    /**
     * The person's studies (since 1 January 2027 the app's name for the collections they named; ADR 0069), the last
     * worked on first: an ayah or a word put in or taken out, a name changed, a walk gone on with. Of two changed at
     * one moment the last made is first.
     */
    fun studies(): Flow<List<VerseCollection>> =
        collections().map { all -> all.asReversed().sortedByDescending { it.changedAt } }

    /** The collections that hold every one of [keys], by their ids, live: the checks of «أضف إلى دراسة». */
    fun holding(keys: List<AyahKey>): Flow<Set<String>> {
        if (keys.isEmpty()) return flowOf(emptySet())
        return combine(keys.map(collections::placesOf)) { each ->
            each.map { places -> places.filterNot { it.isDefault }.mapTo(HashSet()) { it.collectionId } }
                .reduce { all, one -> all.apply { retainAll(one) } }
        }
    }

    /**
     * Puts every one of [keys] in the collection, or takes them all out of it, and says whether that changed
     * anything. Nothing else of theirs changes: not the bookmark, not another collection, and an ayah already there
     * keeps its place and its note.
     */
    suspend fun setCollected(keys: List<AyahKey>, collectionId: String, collected: Boolean): Boolean {
        var changed = false
        keys.forEach { key ->
            val now = collections.placesOf(key).first().mapTo(HashSet()) { it.collectionId }
            if ((collectionId in now) != collected) {
                collections.setMembership(key, if (collected) now + collectionId else now - collectionId)
                changed = true
            }
        }
        return changed
    }

    /**
     * «دراسة جديدة»: makes a collection named [name] and puts [keys] in it. It says how many collections the person
     * now has, or null when the name cannot be used ([CollectionNames]) and nothing was made.
     */
    suspend fun newCollection(name: String, keys: List<AyahKey>): Int? {
        val kept = CollectionNames.kept(name) ?: return null
        val existing = collections().first()
        if (existing.any { CollectionNames.same(it.name.orEmpty(), kept) }) return null
        val id = collections.create(kept)
        collections.addAll(id, keys)
        return existing.size + 1
    }

    /** The studies that hold every one of [keys], which may be thousands, by their ids, live. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun holdingAll(keys: List<AyahKey>): Flow<Set<String>> = collections().flatMapLatest { studies ->
        if (studies.isEmpty() || keys.isEmpty()) return@flatMapLatest flowOf(emptySet())
        combine(
            studies.map { study ->
                collections.verses(study.id).map { verses ->
                    study.id.takeIf { verses.mapTo(HashSet()) { it.key }.containsAll(keys) }
                }
            },
        ) { ids -> ids.filterNotNull().toSet() }
    }

    /** Puts [keys] in the study at once, in their order, and says which of them were not there before. */
    suspend fun addAll(studyId: String, keys: List<AyahKey>): List<AyahKey> = collections.addAll(studyId, keys)

    /** Takes [keys] out of the study at once. */
    suspend fun removeAll(studyId: String, keys: List<AyahKey>) = collections.removeAll(studyId, keys)
}
