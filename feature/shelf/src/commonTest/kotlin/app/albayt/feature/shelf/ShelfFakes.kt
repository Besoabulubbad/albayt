package app.albayt.feature.shelf

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.NotesRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.VerseFonts
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.CollectedVerse
import app.albayt.core.model.CollectionPlace
import app.albayt.core.model.KeptVerse
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * What the shelf's ViewModels stand on in their tests: the real use cases over these (see the Konsist rule's note in
 * the module's build file).
 *
 * The person's collections in memory, by the rules of the real ones (`CollectionsRepositoryTest`): «العلامات» is
 * "saved" and comes first, the named ones are "c1", "c2"… in the order made; a verse put in goes last, at the
 * moment [now] says; a deleted collection goes with its verses and leaves every other collection as it was.
 */
internal class ShelfCollections(var now: Instant = Instant.fromEpochMilliseconds(0)) : CollectionsRepository {
    private data class Named(val id: String, val name: String?, val isDefault: Boolean)
    private data class Held(val collection: String, val key: AyahKey, val at: Instant)

    private val named = MutableStateFlow(emptyList<Named>())
    private val held = MutableStateFlow(emptyList<Held>())
    private var made = 0

    /** While set, the collections cannot be read. */
    var broken = false

    /** While set, moving an ayah throws it: a failure nothing in a page's code catches. */
    var breaks: Exception? = null

    /** While set, the phone has no room: nothing about a collection can be written. */
    var full = false

    private fun room() {
        if (full) throw AppFailure(AppError.NoRoom)
    }

    /** The named ones' names, by their ids. */
    fun named(): Map<String, String> = named.value.filterNot { it.isDefault }.associate { it.id to it.name.orEmpty() }

    override fun collections(): Flow<List<VerseCollection>> = combine(named, held) { named, held ->
        check(!broken) { "the collections cannot be read" }
        named.sortedByDescending { it.isDefault }.map { collection ->
            val verses = held.count { it.collection == collection.id }
            VerseCollection(collection.id, collection.name, collection.isDefault, verses, now)
        }
    }

    override fun verses(collectionId: String): Flow<List<CollectedVerse>> = held.map { all ->
        all.filter { it.collection == collectionId }.map { CollectedVerse(it.key, null, null) }
    }

    override fun kept(collectionId: String): Flow<List<KeptVerse>> = held.map { all ->
        all.filter { it.collection == collectionId }.sortedByDescending { it.at }.map { KeptVerse(it.key, it.at) }
    }

    override fun placesOf(key: AyahKey): Flow<List<CollectionPlace>> = combine(named, held) { named, held ->
        named.sortedByDescending { it.isDefault }
            .filter { collection -> held.any { it.key == key && it.collection == collection.id } }
            .map { CollectionPlace(it.id, it.name, it.isDefault, null) }
    }

    override suspend fun ensureDefault(): String {
        if (named.value.none { it.isDefault }) named.value += Named(SAVED, null, isDefault = true)
        return SAVED
    }

    override suspend fun create(name: String): String {
        room()
        val id = "c${++made}"
        named.value += Named(id, name.trim(), isDefault = false)
        return id
    }

    override suspend fun rename(collectionId: String, name: String) {
        room()
        named.value = named.value.map { one ->
            if (one.id == collectionId && !one.isDefault) one.copy(name = name.trim()) else one
        }
    }

    override suspend fun delete(collectionId: String) {
        room()
        if (named.value.none { it.id == collectionId && !it.isDefault }) return
        held.value = held.value.filterNot { it.collection == collectionId }
        named.value = named.value.filterNot { it.id == collectionId }
    }

    override suspend fun setMembership(key: AyahKey, collectionIds: Set<String>, quote: WordRange?) {
        val current = held.value.filter { it.key == key }.mapTo(HashSet()) { it.collection }
        held.value = held.value.filterNot { it.key == key && it.collection !in collectionIds } +
            (collectionIds - current).map { Held(it, key, now) }
    }

    override suspend fun addAll(collectionId: String, keys: List<AyahKey>): List<AyahKey> {
        val there = held.value.filter { it.collection == collectionId }.mapTo(HashSet()) { it.key }
        val added = keys.filterNot { it in there }
        held.value += added.map { Held(collectionId, it, now) }
        return added
    }

    override suspend fun removeAll(collectionId: String, keys: List<AyahKey>) {
        held.value = held.value.filterNot { it.collection == collectionId && it.key in keys }
    }

    override suspend fun move(collectionId: String, key: AyahKey, index: Int) {
        room()
        breaks?.let { throw it }
        val own = held.value.filter { it.collection == collectionId }
        val moving = own.firstOrNull { it.key == key } ?: return
        val moved = (own - moving).toMutableList().apply { add(index.coerceIn(0, size), moving) }
        held.value = held.value.filterNot { it.collection == collectionId } + moved
    }

    override suspend fun setNote(collectionId: String, key: AyahKey, note: String?) = Unit

    companion object {
        const val SAVED = "saved"
    }
}

/**
 * The person's notes in memory, by the rules of the real ones (`NotesRepositoryTest`): one note for a place, the
 * last changed first, written and changed at the moment [now] says; words that are the ones kept change nothing.
 */
internal class ShelfNotes(var now: Instant = Instant.fromEpochMilliseconds(0)) : NotesRepository {
    private val kept = MutableStateFlow(emptyList<Note>())

    /** While set, the notes cannot be read. */
    var broken = false

    /** While set, nothing can be written or deleted. */
    var failing = false

    /** Every writing asked for, in order: the words, or null for a delete. */
    val asked = mutableListOf<String?>()

    /** The words kept at [place] now. */
    fun at(place: NotePlace): String? = kept.value.firstOrNull { it.place == place }?.words

    override fun notes(): Flow<List<Note>> = kept.map { all ->
        check(!broken) { "the notes cannot be read" }
        all.sortedWith(
            compareByDescending<Note> { it.changedAt }.thenBy { it.place.surah }.thenBy { it.place.fromAyah }
                .thenBy { it.place.toAyah },
        )
    }

    override fun note(place: NotePlace): Flow<Note?> = kept.map { all ->
        check(!broken) { "the notes cannot be read" }
        all.firstOrNull { it.place == place }
    }

    override suspend fun put(place: NotePlace, words: String): Boolean {
        asked += words
        check(!failing) { "the note cannot be written" }
        val had = kept.value.firstOrNull { it.place == place }
        when {
            had == null -> kept.value += Note(place, words, now, now)
            had.words != words ->
                kept.value = kept.value.map { if (it.place == place) it.copy(words = words, changedAt = now) else it }
        }
        return had != null
    }

    override suspend fun delete(place: NotePlace): Boolean {
        asked += null
        check(!failing) { "the note cannot be deleted" }
        val had = kept.value.any { it.place == place }
        kept.value = kept.value.filterNot { it.place == place }
        return had
    }
}

/**
 * A small Quran for the shelf: four surahs, an ayah on the page of its number, and each ayah's text three plain
 * words that are not the Quran's (the app's own verse data is never typed into a test).
 */
internal class ShelfQuran : QuranReader {
    /** While set, nothing can be read. */
    var broken = false

    /** How often an ayah's place was asked for. */
    var positionsAsked = 0

    /** How often an ayah was read. */
    var ayahsRead = 0

    override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")

    override suspend fun ayah(key: AyahKey): AppResult<Ayah> {
        if (broken) return AppResult.Failure(AppError.Unexpected())
        ayahsRead++
        val text = listOf("كلمة", "من", "الآية")
        val words = (text + "${key.ayah}").mapIndexed { i, word ->
            QuranWord(i, key, i + 1, "", word, isAyahEnd = i == text.size)
        }
        return AppResult.Success(Ayah(key, key.ayah, words, text.joinToString(" ")))
    }

    override suspend fun surahs(): AppResult<List<Surah>> =
        if (broken) AppResult.Failure(AppError.Unexpected()) else AppResult.Success(SURAHS)

    override suspend fun position(key: AyahKey): AppResult<AyahPosition> {
        if (broken) return AppResult.Failure(AppError.Unexpected())
        positionsAsked++
        return AppResult.Success(AyahPosition(key, key.ayah, 1, 1, 1, false))
    }

    companion object {
        val SURAHS = listOf(
            Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
            Surah(67, "الملك", 30, RevelationPlace.Meccan, 77, 562),
            Surah(113, "الفلق", 5, RevelationPlace.Meccan, 20, 604),
            Surah(114, "الناس", 6, RevelationPlace.Meccan, 21, 604),
        )
    }
}

/** A clock that says what it is told, in a zone with no summer time. */
internal class ShelfClock(var at: Instant) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = at
}

/** Preferences in memory. */
internal class ShelfPrefs : PreferencesRepository {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())
    override fun observe(key: String): Flow<String?> = values.map { it[key] }
    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
    override suspend fun remove(key: String) {
        values.value = values.value - key
    }
}

/** Page fonts: every page is on the fallback until [arrive] gives it its own. [asked] is each page asked for. */
internal class ShelfFonts : VerseFonts {
    val asked = mutableListOf<Int>()
    private val here = MutableStateFlow<Map<Int, PageFont>>(emptyMap())

    /** While set, following a page's font throws it: a failure nothing in a page's code catches. */
    var breaks: Exception? = null

    override fun font(page: Int): Flow<PageFont> {
        asked += page
        return here.map { fonts ->
            breaks?.let { throw it }
            fonts[page] ?: PageFont.Fallback
        }.distinctUntilChanged()
    }

    fun arrive(page: Int): PageFont = PageFont.Exact(page, bytes = byteArrayOf()).also { here.value += page to it }
}
