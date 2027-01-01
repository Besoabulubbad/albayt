package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.Erasing
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.AyahKey
import app.albayt.core.model.CollectedVerse
import app.albayt.core.model.CollectionPlace
import app.albayt.core.model.KeptVerse
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The reader's collections (ADR 0012, S1), kept on the device. Since 1 January 2027 the app calls the ones a person
 * names studies, and they also keep words ([StudyWordsRepository]; ADR 0069). The default «محفوظاتي» always exists
 * and cannot be renamed or deleted; a verse can be in several collections, once in each.
 */
@Suppress("TooManyFunctions") // one person's kept ayahs: read four ways, and one function for each thing done to them
interface CollectionsRepository {
    /** Every collection, «محفوظاتي» first, then in the order they were made. */
    fun collections(): Flow<List<VerseCollection>>

    /** A collection's verses in the reader's order. */
    fun verses(collectionId: String): Flow<List<CollectedVerse>>

    /** A collection's verses with the moment each was put in it, the last put first. */
    fun kept(collectionId: String): Flow<List<KeptVerse>>

    /**
     * The collections holding [key] with the note in each, «محفوظاتي» first: the ayah study panel, and the add-to
     * sheet's ticked boxes (their ids).
     */
    fun placesOf(key: AyahKey): Flow<List<CollectionPlace>>

    /** Makes the default «محفوظاتي» if it does not exist yet, and returns its id. */
    suspend fun ensureDefault(): String

    suspend fun create(name: String): String
    suspend fun rename(collectionId: String, name: String)
    suspend fun delete(collectionId: String)

    /**
     * The add-to sheet: [key] ends up in exactly [collectionIds]. Newly added, it goes last, with [quote] when a quote
     * was saved; collections it stays in keep its place and note.
     */
    suspend fun setMembership(key: AyahKey, collectionIds: Set<String>, quote: WordRange? = null)

    /**
     * Puts every one of [keys] in the collection, last and in this order, at once, and says which were not there
     * before. Those that were keep their place and their note.
     */
    suspend fun addAll(collectionId: String, keys: List<AyahKey>): List<AyahKey>

    /** Takes every one of [keys] out of the collection, at once. */
    suspend fun removeAll(collectionId: String, keys: List<AyahKey>)

    /** Moves [key] to [index] (0-based) in the collection's order. */
    suspend fun move(collectionId: String, key: AyahKey, index: Int)

    /** The private note; null or blank removes it. */
    suspend fun setNote(collectionId: String, key: AyahKey, note: String?)
}

@OptIn(ExperimentalUuidApi::class)
internal class LocalCollectionsRepository(
    private val database: UserDatabase,
    private val erasing: Erasing,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : CollectionsRepository {

    private val queries get() = database.collectionsQueries

    override fun collections(): Flow<List<VerseCollection>> =
        queries.collections().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { row ->
                VerseCollection(
                    id = row.id,
                    name = row.name,
                    isDefault = row.is_default == 1L,
                    verseCount = row.verses.toInt(),
                    changedAt = Instant.fromEpochMilliseconds(maxOf(row.updated_at, row.verses_updated_at ?: 0L)),
                    wordCount = row.words.toInt(),
                    searchCount = row.searches.toInt(),
                    findingCount = row.findings.toInt(),
                )
            }
        }

    override fun verses(collectionId: String): Flow<List<CollectedVerse>> =
        queries.verses(collectionId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { row ->
                val key = AyahKey(row.surah.toInt(), row.ayah.toInt())
                val first = row.first_word
                val last = row.last_word
                val quote = if (first != null && last != null) WordRange(key, first.toInt(), last.toInt()) else null
                CollectedVerse(key, quote, row.note)
            }
        }

    override fun kept(collectionId: String): Flow<List<KeptVerse>> =
        queries.keptTimes(collectionId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { row ->
                KeptVerse(AyahKey(row.surah.toInt(), row.ayah.toInt()), Instant.fromEpochMilliseconds(row.added_at))
            }
        }

    override fun placesOf(key: AyahKey): Flow<List<CollectionPlace>> =
        queries.placesOf(key.surah.toLong(), key.ayah.toLong()).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { CollectionPlace(it.id, it.name, it.is_default == 1L, it.note) }
        }

    override suspend fun ensureDefault(): String = write {
        queries.defaultCollection().executeAsOneOrNull() ?: newCollection(name = null, isDefault = true)
    }

    override suspend fun create(name: String): String = write { newCollection(name.trim(), isDefault = false) }

    override suspend fun rename(collectionId: String, name: String) {
        write { queries.renameCollection(name.trim(), now(), collectionId) }
    }

    override suspend fun delete(collectionId: String) {
        val deleted = write {
            (queries.defaultCollection().executeAsOneOrNull() != collectionId).also { named ->
                if (named) deleteWhole(collectionId)
            }
        }
        // Outside the transaction: the log of recent writes still holds the pages as they were.
        if (deleted) erasing.emptyTheLog()
    }

    /** The study with all that is its own: what the person wrote in it is overwritten, and not only taken out. */
    private fun deleteWhole(studyId: String) {
        erasing.overwriteWhatIsRemoved()
        val at = now()
        queries.deleteCollection(at, studyId)
        queries.deleteVersesOf(at, studyId)
        database.studyWordsQueries.deleteWordsOf(studyId)
        with(database.studyPartsQueries) {
            deleteQuestion(studyId)
            deleteTiesOf(studyId)
            deleteAyahsOfSectionsOf(studyId)
            deleteSectionsOf(studyId)
        }
        with(database.findingsQueries) {
            deleteAyahsOfStudy(studyId)
            deleteWordingsOfStudy(studyId)
            deleteFindingsOfStudy(studyId)
        }
    }

    /** An ayah that leaves a study leaves every section of it; the findings that rest on it still do. */
    private fun takeOut(studyId: String, surah: Long, ayah: Long, at: Long) {
        queries.removeVerse(at, studyId, surah, ayah)
        database.studyPartsQueries.takeOutOfStudy(surah, ayah, studyId)
    }

    override suspend fun setMembership(key: AyahKey, collectionIds: Set<String>, quote: WordRange?) = write {
        require(quote == null || quote.key == key) { "The quote must be from $key" }
        val at = now()
        val surah = key.surah.toLong()
        val ayah = key.ayah.toLong()
        val current = queries.membership(surah, ayah).executeAsList().toSet()
        (current - collectionIds).forEach { id ->
            takeOut(id, surah, ayah, at)
            queries.touchCollection(at, id)
        }
        (collectionIds - current).forEach { id ->
            val position = queries.nextVersePosition(id).executeAsOne()
            queries.putVerse(id, surah, ayah, quote?.first?.toLong(), quote?.last?.toLong(), position, at, at)
            queries.touchCollection(at, id)
        }
    }

    override suspend fun addAll(collectionId: String, keys: List<AyahKey>): List<AyahKey> = write {
        val at = now()
        val there = queries.verses(collectionId).executeAsList()
            .mapTo(HashSet()) { AyahKey(it.surah.toInt(), it.ayah.toInt()) }
        val added = keys.distinct().filterNot { it in there }
        val next = queries.nextVersePosition(collectionId).executeAsOne()
        added.forEachIndexed { i, (surah, ayah) ->
            queries.putVerse(collectionId, surah.toLong(), ayah.toLong(), null, null, next + i, at, at)
        }
        if (added.isNotEmpty()) queries.touchCollection(at, collectionId)
        added
    }

    override suspend fun removeAll(collectionId: String, keys: List<AyahKey>) = write {
        val at = now()
        keys.forEach { (surah, ayah) -> takeOut(collectionId, surah.toLong(), ayah.toLong(), at) }
        if (keys.isNotEmpty()) queries.touchCollection(at, collectionId)
        Unit
    }

    override suspend fun move(collectionId: String, key: AyahKey, index: Int) = write {
        val order = queries.verses(collectionId).executeAsList().map { AyahKey(it.surah.toInt(), it.ayah.toInt()) }
        if (key in order) {
            val moved = (order - key).toMutableList().apply { add(index.coerceIn(0, size), key) }
            val at = now()
            moved.forEachIndexed { i, k ->
                queries.setPosition((i + 1).toLong(), at, collectionId, k.surah.toLong(), k.ayah.toLong())
            }
            queries.touchCollection(at, collectionId)
        }
    }

    override suspend fun setNote(collectionId: String, key: AyahKey, note: String?) = write {
        val at = now()
        queries.setNote(note?.trim()?.ifEmpty { null }, at, collectionId, key.surah.toLong(), key.ayah.toLong())
        queries.touchCollection(at, collectionId)
        Unit
    }

    private fun newCollection(name: String?, isDefault: Boolean): String {
        val id = Uuid.random().toString()
        val at = now()
        val position = queries.nextCollectionPosition().executeAsOne()
        queries.insertCollection(id, name, if (isDefault) 1L else 0L, position, at, at)
        return id
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    /** Every write is one transaction, off the main thread. */
    private suspend fun <T> write(block: () -> T): T = withContext(dispatchers.io) {
        database.transactionWithResult { block() }
    }
}
