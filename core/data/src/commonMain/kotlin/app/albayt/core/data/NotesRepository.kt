package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.Erasing
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * A person's notes (docs/specs/screens.md, "Notes"), kept on the device. A note belongs to its place, one ayah or a
 * run of ayahs of one surah, and each place has at most one. The words are kept as they are given: what a note may
 * hold is the caller's rule (`NoteWords` in `:core:domain`).
 */
interface NotesRepository {
    /** Every note, the last changed first. */
    fun notes(): Flow<List<Note>>

    /** The note of [place], and again each time it changes; null while the place has none. */
    fun note(place: NotePlace): Flow<Note?>

    /**
     * Keeps [words] as the note of [place]: written new, or in the place of the words it had. It says whether the
     * place had a note already. Words that are the ones kept change nothing, not even the note's time.
     */
    suspend fun put(place: NotePlace, words: String): Boolean

    /**
     * Deletes the note of [place], and says whether there was one. Its words leave the database's files, not only
     * its table ([Erasing]).
     */
    suspend fun delete(place: NotePlace): Boolean
}

internal class LocalNotesRepository(
    private val database: UserDatabase,
    private val erasing: Erasing,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : NotesRepository {

    private val queries get() = database.notesQueries

    override fun notes(): Flow<List<Note>> = queries.notes().asFlow().mapToList(dispatchers.io).map { rows ->
        rows.map { row ->
            Note(
                place = NotePlace(row.surah.toInt(), row.from_ayah.toInt(), row.to_ayah.toInt()),
                words = row.words,
                writtenAt = Instant.fromEpochMilliseconds(row.written_at),
                changedAt = Instant.fromEpochMilliseconds(row.changed_at),
            )
        }
    }

    override fun note(place: NotePlace): Flow<Note?> =
        queries.noteAt(place.surah.toLong(), place.fromAyah.toLong(), place.toAyah.toLong())
            .asFlow().mapToOneOrNull(dispatchers.io).map { row ->
                row?.let {
                    Note(
                        place = place,
                        words = it.words,
                        writtenAt = Instant.fromEpochMilliseconds(it.written_at),
                        changedAt = Instant.fromEpochMilliseconds(it.changed_at),
                    )
                }
            }

    override suspend fun put(place: NotePlace, words: String): Boolean = withContext(dispatchers.io) {
        database.transactionWithResult {
            val surah = place.surah.toLong()
            val from = place.fromAyah.toLong()
            val to = place.toAyah.toLong()
            val kept = queries.noteAt(surah, from, to).executeAsOneOrNull()
            val at = clock.now().toEpochMilliseconds()
            when {
                kept == null -> queries.insertNote(surah, from, to, words, at, at)
                kept.words != words -> {
                    // The words it had are overwritten where they stood, not left beside the new ones.
                    erasing.overwriteWhatIsRemoved()
                    queries.changeNote(words, at, surah, from, to)
                }
            }
            kept != null
        }
    }

    override suspend fun delete(place: NotePlace): Boolean = withContext(dispatchers.io) {
        val deleted = database.transactionWithResult {
            val surah = place.surah.toLong()
            val from = place.fromAyah.toLong()
            val to = place.toAyah.toLong()
            val there = queries.noteAt(surah, from, to).executeAsOneOrNull() != null
            if (there) {
                erasing.overwriteWhatIsRemoved()
                queries.deleteNote(surah, from, to)
            }
            there
        }
        // Outside the transaction: the log of recent writes still holds the note's pages as they were.
        if (deleted) erasing.emptyTheLog()
        deleted
    }
}
