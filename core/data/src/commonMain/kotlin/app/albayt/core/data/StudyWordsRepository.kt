package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.AyahKey
import app.albayt.core.model.KeptSearch
import app.albayt.core.model.KeptWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordRange
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * The words of a person's studies (design v10 Q9; ADR 0069), kept on the device, each with the place its walk stopped
 * at. A study is a collection the person named ([CollectionsRepository]), and a word is in it once. Every change is
 * work on the study, and marks it as last worked on now.
 */
interface StudyWordsRepository {
    /** The words of the study [studyId] in the order they were added. */
    fun words(studyId: String): Flow<List<KeptWord>>

    /** The studies that gather from [word], by their ids. */
    fun studiesWith(word: StudyWord): Flow<Set<String>>

    /**
     * Puts [word] in the study, last, or takes it out with where its walk stopped. A word that is there already stays
     * as it is. It says whether anything changed.
     */
    suspend fun setKept(studyId: String, word: StudyWord, kept: Boolean): Boolean

    /** Moves [word] to [index] (0-based) in the study's order. */
    suspend fun move(studyId: String, word: StudyWord, index: Int)

    /** The walk of [word] in the study stands at [place]. A word the study does not hold is not put in it. */
    suspend fun stopAt(studyId: String, word: StudyWord, place: WordRange)

    /** The searches the person's studies keep, the last used first. One that is in two studies is here twice. */
    fun searches(): Flow<List<KeptSearch>>

    /** [search] was run again from the study [studyId]: it is the last used. The study itself was not worked on. */
    suspend fun used(studyId: String, search: StudySearch)
}

internal class LocalStudyWordsRepository(
    private val database: UserDatabase,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : StudyWordsRepository {

    private val queries get() = database.studyWordsQueries

    override fun words(studyId: String): Flow<List<KeptWord>> =
        queries.wordsOf(studyId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.mapNotNull { row ->
                // A kind of word a later version may keep is passed over, and stays in the file.
                StudyWord.of(row.word)?.let { word ->
                    val place = placeOf(row.stopped_surah, row.stopped_ayah, row.stopped_word)
                    KeptWord(word, place, row.walked_at?.let(Instant::fromEpochMilliseconds))
                }
            }
        }

    private fun placeOf(surah: Long?, ayah: Long?, word: Long?): WordRange? =
        if (surah == null || ayah == null || word == null) {
            null
        } else {
            WordRange(AyahKey(surah.toInt(), ayah.toInt()), word.toInt(), word.toInt())
        }

    override fun studiesWith(word: StudyWord): Flow<Set<String>> =
        queries.studiesOf(word.code).asFlow().mapToList(dispatchers.io).map { it.toSet() }

    override suspend fun setKept(studyId: String, word: StudyWord, kept: Boolean): Boolean = write { at ->
        val there = queries.studiesOf(word.code).executeAsList().contains(studyId)
        if (there != kept) {
            if (kept) {
                queries.addWord(studyId, word.code, queries.nextWordPosition(studyId).executeAsOne(), at)
            } else {
                queries.removeWord(studyId, word.code)
            }
            database.collectionsQueries.touchCollection(at, studyId)
        }
        there != kept
    }

    override suspend fun move(studyId: String, word: StudyWord, index: Int) = write { at ->
        val order = queries.wordsOf(studyId).executeAsList().map { it.word }
        if (word.code in order) {
            val moved = (order - word.code).toMutableList().apply { add(index.coerceIn(0, size), word.code) }
            moved.forEachIndexed { i, code -> queries.setWordPosition((i + 1).toLong(), studyId, code) }
            database.collectionsQueries.touchCollection(at, studyId)
        }
    }

    override suspend fun stopAt(studyId: String, word: StudyWord, place: WordRange) = write { at ->
        if (queries.studiesOf(word.code).executeAsList().contains(studyId)) {
            val (surah, ayah) = place.key
            queries.stopAt(surah.toLong(), ayah.toLong(), place.first.toLong(), at, studyId, word.code)
            database.collectionsQueries.touchCollection(at, studyId)
        }
        Unit
    }

    override fun searches(): Flow<List<KeptSearch>> =
        queries.searches().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.mapNotNull { row ->
                (StudyWord.of(row.word) as? StudyWord.Search)?.let {
                    val usedAt = maxOf(row.added_at, row.walked_at ?: 0L)
                    KeptSearch(row.collection_id, it.search, Instant.fromEpochMilliseconds(usedAt))
                }
            }.sortedByDescending { it.usedAt }
        }

    override suspend fun used(studyId: String, search: StudySearch) = write { at ->
        queries.usedWord(at, studyId, StudyWord.Search(search).code)
        Unit
    }

    /** Every write is one transaction, off the main thread, at one moment. */
    private suspend fun <T> write(block: (Long) -> T): T = withContext(dispatchers.io) {
        database.transactionWithResult { block(clock.now().toEpochMilliseconds()) }
    }
}
