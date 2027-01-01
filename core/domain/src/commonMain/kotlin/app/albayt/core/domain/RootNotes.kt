package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.common.runCatchingApp
import app.albayt.core.data.RootNotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * What a person wrote on a root of the language (design v10 C4; docs/specs/screens/study.md): one note for a root, by
 * its letters, kept as it is typed and by a note's own rules ([Notes]). It is shown on the page of every word of that
 * root, and stays when a study is deleted: it is of no study.
 */
class RootNotes(private val notes: RootNotesRepository, dispatchers: DispatcherProvider) {

    private val keeper = WordsKeeper(
        object : WordsAt<String> {
            override suspend fun words(place: String) = notes.note(place).first()?.words
            override suspend fun put(place: String, words: String) = notes.put(place, words)
            override suspend fun delete(place: String) = notes.delete(place)
        },
        NoteWords.LIMIT,
        CoroutineScope(SupervisorJob() + dispatchers.io + net()),
    )

    /** The words kept on [root] now; null while there are none. */
    suspend fun open(root: String): AppResult<String?> = runCatchingApp { notes.note(root).first()?.words }

    /** The first line of the note on [root], live; null while it has none. */
    fun firstLine(root: String): Flow<String?> = notes.note(root).map { it?.words?.let(NoteWords::firstLine) }

    /** Keeps [text] as the note on [root], as [Notes.keep] does. */
    suspend fun keep(root: String, text: String): AppResult<NoteKept> = keeper.keep(root, text)

    /** The page is gone with [text] in its field, and it is kept all the same ([Notes.keepAfterLeaving]). */
    fun keepAfterLeaving(root: String, text: String) = keeper.keepAfterLeaving(root, text)

    /** Deletes the note on [root]. Its words do not stay in the file. */
    suspend fun delete(root: String): AppResult<Unit> = keeper.delete(root)
}
