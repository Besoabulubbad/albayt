package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.Problems
import app.albayt.core.common.causeOf
import app.albayt.core.common.map
import app.albayt.core.common.runCatchingApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * How words of several lines are kept (docs/specs/screens.md, "Notes"): plain text of at most [most] characters,
 * without the empty lines at its ends; words in which nothing shows are no words. A note, a note on a root, a finding
 * and a study's question each have one.
 */
class WordsLimit(val most: Int) {
    /** From this many characters on, the page says how many of [most] are used. */
    val near: Int = most - most / TENTH

    /**
     * [text] as the field holds it while it is typed: its first [most] characters, and never half of a character that
     * is written as two.
     */
    fun typed(text: String): String = text.firstCharacters(most)

    /**
     * The words as they are kept: as they were typed, without the lines at their two ends in which nothing shows, and
     * without the spaces after the last word. Null when nothing in them shows.
     */
    fun kept(text: String): String? {
        val lines = typed(text).replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val first = lines.indexOfFirst { line -> line.any(::shows) }
        if (first < 0) return null
        val last = lines.indexOfLast { line -> line.any(::shows) }
        return lines.subList(first, last + 1).joinToString("\n").trimEnd()
    }

    private companion object {
        const val TENTH = 10
    }
}

/** What keeping a note's words did. */
enum class NoteKept {
    /** The place had no note and has one now. */
    Written,

    /** The note it had has other words now. */
    Changed,

    /** The words are the ones kept already: nothing was written. */
    Same,

    /** Nothing in the words shows, so the note the place had is deleted. */
    Removed,

    /** Nothing in the words shows and the place had no note: there is still none. */
    Nothing,
}

/** One note for each place of [P] on the device: an ayah or a run of ayahs, or a root. */
internal interface WordsAt<P> {
    suspend fun words(place: P): String?

    /** Keeps the words there, and says whether the place had some already. */
    suspend fun put(place: P, words: String): Boolean
    suspend fun delete(place: P): Boolean
}

/**
 * Keeps what is typed for a place: each keeping is done to its end once it has begun, in the order asked, also when
 * the page that asked is gone ([beyond] outlives it).
 */
internal class WordsKeeper<P>(
    private val at: WordsAt<P>,
    private val limit: WordsLimit,
    private val beyond: CoroutineScope,
) {
    /** One keeping at a time, in the order asked: the last words asked for are the ones that stay. */
    private val one = Mutex()

    suspend fun keep(place: P, text: String): AppResult<NoteKept> = withContext(NonCancellable) {
        one.withLock {
            runCatchingApp {
                val words = limit.kept(text)
                when {
                    words == null -> if (at.delete(place)) NoteKept.Removed else NoteKept.Nothing
                    at.words(place) == words -> NoteKept.Same
                    at.put(place, words) -> NoteKept.Changed
                    else -> NoteKept.Written
                }
            }
        }
    }

    fun keepAfterLeaving(place: P, text: String) {
        beyond.launch {
            val kept = keep(place, text)
            if (kept is AppResult.Failure) Problems.unanswered(causeOf(kept.error))
        }
    }

    suspend fun delete(place: P): AppResult<Unit> = withContext(NonCancellable) {
        one.withLock { runCatchingApp { at.delete(place) }.map { } }
    }
}
