package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.Erasing
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.RootNote
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * What a person wrote on a root (design v10 C4), kept on the device: one note for a root, by its letters, with a
 * note's rules ([NotesRepository]). It belongs to no study, so it stays when a study is deleted.
 */
interface RootNotesRepository {
    /** The note on [root], and again each time it changes; null while it has none. */
    fun note(root: String): Flow<RootNote?>

    /** Keeps [words] as the note on [root], and says whether it had one. The words it has already change nothing. */
    suspend fun put(root: String, words: String): Boolean

    /** Deletes the note on [root], and says whether there was one. Its words leave the database's files ([Erasing]). */
    suspend fun delete(root: String): Boolean
}

internal class LocalRootNotesRepository(
    private val database: UserDatabase,
    private val erasing: Erasing,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : RootNotesRepository {

    private val queries get() = database.rootNotesQueries

    override fun note(root: String): Flow<RootNote?> =
        queries.noteOn(root).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            row?.let {
                RootNote(
                    root = root,
                    words = it.words,
                    writtenAt = Instant.fromEpochMilliseconds(it.written_at),
                    changedAt = Instant.fromEpochMilliseconds(it.changed_at),
                )
            }
        }

    override suspend fun put(root: String, words: String): Boolean = withContext(dispatchers.io) {
        database.transactionWithResult {
            val kept = queries.noteOn(root).executeAsOneOrNull()
            val at = clock.now().toEpochMilliseconds()
            when {
                kept == null -> queries.insertNoteOn(root, words, at, at)
                kept.words != words -> {
                    erasing.overwriteWhatIsRemoved()
                    queries.changeNoteOn(words, at, root)
                }
            }
            kept != null
        }
    }

    override suspend fun delete(root: String): Boolean = withContext(dispatchers.io) {
        val deleted = database.transactionWithResult {
            val there = queries.noteOn(root).executeAsOneOrNull() != null
            if (there) {
                erasing.overwriteWhatIsRemoved()
                queries.deleteNoteOn(root)
            }
            there
        }
        if (deleted) erasing.emptyTheLog()
        deleted
    }
}
