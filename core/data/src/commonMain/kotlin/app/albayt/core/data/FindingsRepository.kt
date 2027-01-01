package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.Erasing
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.Finding
import app.albayt.core.model.KeptFinding
import app.albayt.core.model.RestingAyah
import app.albayt.core.model.WordRange
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * What a person concluded in their studies (design v10 Q9c, Q9d; ADR 0073), kept on the device: a finding's words, the
 * ayahs it rests on, and every wording it had before. What a finding may hold is the caller's rule.
 *
 * **A wording is kept by the visit that replaced it.** A visit to a finding's page has an id of its own. The first
 * time the words change in a visit, the words as they were are put among the earlier wordings, in the same
 * transaction; from then on the visit's words replace one another. So a phone that stops in the middle of a word loses
 * neither the earlier wording nor what was typed, and one visit leaves one earlier wording, not one for each key. A
 * finding made in a visit has the visit's id, and its words have nothing before them until the next visit.
 */
interface FindingsRepository {
    /** Every finding of every study, the last changed first. */
    fun findings(): Flow<List<Finding>>

    /** The findings that rest on [key], by their ids. */
    fun restingOn(key: AyahKey): Flow<Set<String>>

    /** The finding [id], and again each time it changes; null while there is none. */
    fun finding(id: String): Flow<KeptFinding?>

    /**
     * Keeps [words] as the finding [id] of the study, made with this if it is not there, in the visit [visit]. Words
     * that are back to what they were before the visit leave no earlier wording of it. It says whether anything
     * changed.
     */
    suspend fun put(id: String, studyId: String, words: String, visit: String): Boolean

    /** The finding rests on every one of [keys] too, last and in this order; it is made if it is not there. */
    suspend fun restOn(id: String, studyId: String, keys: List<AyahKey>)

    /** The word of [key] that is meant, or, with null, none. */
    suspend fun mean(id: String, key: AyahKey, word: WordRange?)

    /** The finding does not rest on [key] any more. */
    suspend fun lift(id: String, key: AyahKey)

    /** Deletes the finding with its earlier wordings. Their words leave the database's files ([Erasing]). */
    suspend fun delete(id: String)
}

internal class LocalFindingsRepository(
    private val database: UserDatabase,
    private val erasing: Erasing,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : FindingsRepository {

    private val queries get() = database.findingsQueries

    override fun findings(): Flow<List<Finding>> = queries.findings().asFlow().mapToList(dispatchers.io).map { rows ->
        rows.map { row ->
            Finding(
                id = row.id,
                studyId = row.study_id,
                study = row.study.orEmpty(),
                words = row.words,
                changedAt = row.changed_at.moment(),
                ayahs = row.ayahs.toInt(),
                wordings = row.wordings.toInt(),
            )
        }
    }

    override fun restingOn(key: AyahKey): Flow<Set<String>> =
        queries.restingOn(key.surah.toLong(), key.ayah.toLong()).asFlow().mapToList(dispatchers.io).map { it.toSet() }

    override fun finding(id: String): Flow<KeptFinding?> = combine(
        queries.finding(id).asFlow().mapToOneOrNull(dispatchers.io),
        queries.ayahsOf(id).asFlow().mapToList(dispatchers.io),
        queries.wordingsOf(id).asFlow().mapToList(dispatchers.io),
    ) { row, ayahs, wordings ->
        row?.let {
            KeptFinding(
                id = id,
                studyId = it.study_id,
                words = it.words,
                writtenAt = it.written_at.moment(),
                changedAt = it.changed_at.moment(),
                ayahs = ayahs.map { ayah ->
                    val key = AyahKey(ayah.surah.toInt(), ayah.ayah.toInt())
                    val (first, last) = ayah.first_word to ayah.last_word
                    val word = if (first == null || last == null) null else WordRange(key, first.toInt(), last.toInt())
                    RestingAyah(key, word)
                },
                earlier = wordings.map { one ->
                    EarlierWording(one.id, one.words, one.worded_at.moment(), one.replaced_at.moment())
                },
            )
        }
    }

    override suspend fun put(id: String, studyId: String, words: String, visit: String): Boolean = write { at ->
        val kept = queries.finding(id).executeAsOneOrNull()
        when {
            kept == null -> queries.insertFinding(id, studyId, words, at, at)
            kept.words == words -> return@write false
            else -> {
                erasing.overwriteWhatIsRemoved()
                val before = queries.wordingsOf(id).executeAsList().firstOrNull { it.id == visit }
                when {
                    before?.words == words -> {
                        queries.dropWording(visit)
                        queries.changeFinding(words, before.worded_at, id)
                    }
                    else -> {
                        // Nothing stood before a finding's first words, nor before words that were none.
                        if (before == null && visit != id && kept.words.isNotEmpty()) {
                            queries.keepWording(visit, id, kept.words, kept.changed_at, at)
                        }
                        queries.changeFinding(words, at, id)
                    }
                }
            }
        }
        worked(at, studyId)
        true
    }

    override suspend fun restOn(id: String, studyId: String, keys: List<AyahKey>) = write { at ->
        if (queries.finding(id).executeAsOneOrNull() == null) queries.insertFinding(id, studyId, "", at, at)
        keys.forEach { (surah, ayah) ->
            queries.restOn(id, surah.toLong(), ayah.toLong(), queries.nextAyahPosition(id).executeAsOne())
        }
        worked(at, studyId)
    }

    override suspend fun mean(id: String, key: AyahKey, word: WordRange?) = write { at ->
        require(word == null || word.key == key) { "The word must be of $key" }
        queries.meanWord(word?.first?.toLong(), word?.last?.toLong(), id, key.surah.toLong(), key.ayah.toLong())
        workedOn(at, id)
    }

    override suspend fun lift(id: String, key: AyahKey) = write { at ->
        queries.liftAyah(id, key.surah.toLong(), key.ayah.toLong())
        workedOn(at, id)
    }

    override suspend fun delete(id: String) {
        write { at ->
            erasing.overwriteWhatIsRemoved()
            workedOn(at, id)
            queries.deleteWordingsOf(id)
            queries.deleteAyahsOf(id)
            queries.deleteFinding(id)
        }
        // Outside the transaction: the log of recent writes still holds the pages as they were.
        erasing.emptyTheLog()
    }

    private fun workedOn(at: Long, id: String) {
        queries.finding(id).executeAsOneOrNull()?.let { worked(at, it.study_id) }
    }

    private fun worked(at: Long, studyId: String) {
        database.collectionsQueries.touchCollection(at, studyId)
    }

    private fun Long.moment() = Instant.fromEpochMilliseconds(this)

    /** Every write is one transaction, off the main thread, at one moment. */
    private suspend fun <T> write(block: (Long) -> T): T = withContext(dispatchers.io) {
        database.transactionWithResult { block(clock.now().toEpochMilliseconds()) }
    }
}
