package app.albayt.core.domain

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.map
import app.albayt.core.common.net
import app.albayt.core.common.runCatchingApp
import app.albayt.core.data.NotesRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.albayt.core.quran.PlainVerse
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * The rules of a note's words (docs/specs/screens.md, "Notes"): plain text of at most [MAX_LENGTH] characters,
 * counted as a collection's name is counted ([CollectionNames]); kept without the empty lines at its ends; and a
 * note in which nothing shows is no note.
 */
object NoteWords {
    /** The most characters a note has. The design gives no number (docs/design-requests.md, "Decided, not asked"). */
    const val MAX_LENGTH = 2_000

    /** How a note is kept as it is typed, and its length. */
    val LIMIT = WordsLimit(MAX_LENGTH)

    /** From this many characters on, the note's page says how many of [MAX_LENGTH] are used. */
    val NEAR_LIMIT: Int get() = LIMIT.near

    /** The most characters of a note's first line that a row shows before the row itself cuts it to its width. */
    const val LINE_LENGTH = 120

    /** [text] as the field holds it while it is typed ([WordsLimit.typed]). */
    fun typed(text: String): String = LIMIT.typed(text)

    /** The note as it is kept ([WordsLimit.kept]); null when nothing in it shows: there is then no note. */
    fun kept(text: String): String? = LIMIT.kept(text)

    /**
     * The first line of a note's [words] in which something shows, for a row that names the note: without the
     * spaces around it, and cut after [LINE_LENGTH] characters at the end of a word, with «…».
     */
    fun firstLine(words: String): String {
        val line = words.split('\n').firstOrNull { it.any(::shows) }?.trim().orEmpty()
        if (line.length <= LINE_LENGTH) return line
        val cut = line.firstCharacters(LINE_LENGTH)
        val atWord = cut.lastIndexOf(' ').takeIf { it > LINE_LENGTH / 2 }?.let { cut.substring(0, it) } ?: cut
        return atWord.trimEnd() + ELLIPSIS
    }

    private const val ELLIPSIS = "…"
}

/**
 * The first [max] characters of a text, and never half of a character that is written as two: how a field keeps what
 * is typed to its length (a collection's name, a note).
 */
internal fun String.firstCharacters(max: Int): String {
    if (length <= max) return this
    val cut = if (this[max - 1].isHighSurrogate()) max - 1 else max
    return substring(0, cut)
}

/** Whether a character draws something: not a space, and not a mark that only steers the writing. */
internal fun shows(char: Char): Boolean =
    !char.isWhitespace() && char.category != CharCategory.FORMAT && char.category != CharCategory.CONTROL

/**
 * A row of «ملاحظاتي» (docs/specs/screens.md, "Notes"): the note's [place] with its surah's name, the note's first
 * line, and the moment it last changed.
 */
data class NoteRow(val place: NotePlace, val surahName: String, val firstLine: String, val changedAt: Instant)

/**
 * What the note's page shows: its [place] with the surah's name, the ayahs of the place, each whole and ready to
 * draw in any form of a list's verses ([FoundAyah], ADR 0050) with nothing lit, and the [words] kept there, null
 * while the place has no note.
 */
data class OpenNote(val place: NotePlace, val surahName: String, val verses: List<FoundAyah>, val words: String?)

/**
 * A person's notes (docs/specs/screens.md, "Notes"): one for a place, an ayah or a run of ayahs of one surah, on the
 * device.
 *
 * - **Kept as typed.** There is no save button. The page hands over what is typed a moment after a key and when it
 *   is left ([keep], [keepAfterLeaving]); every keeping is done to its end and in the order it was asked for, also
 *   when the page that asked is gone.
 * - **A note in which nothing shows is no note:** keeping such words deletes the note the place had.
 * - **A deleted note is deleted,** not hidden: its words leave the database's files (`Erasing`).
 */
class Notes(
    private val quran: QuranReader,
    private val notes: NotesRepository,
    dispatchers: DispatcherProvider,
) {
    private val keeper = WordsKeeper(
        object : WordsAt<NotePlace> {
            override suspend fun words(place: NotePlace) = notes.note(place).first()?.words
            override suspend fun put(place: NotePlace, words: String) = notes.put(place, words)
            override suspend fun delete(place: NotePlace) = notes.delete(place)
        },
        NoteWords.LIMIT,
        // What is kept after its page has gone: this outlives the page, and is never cancelled with it.
        CoroutineScope(SupervisorJob() + dispatchers.io + net()),
    )
    private val verses = ListVerses(quran)

    /**
     * The page of the note at [place]: its ayahs and the words kept there now. A place the Quran does not have (an
     * ayah past its surah's end) is a failure.
     */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun open(place: NotePlace): AppResult<OpenNote> {
        val surah = quran.surahs().orReturn { return it }.firstOrNull { it.number == place.surah }
        if (surah == null || place.toAyah > surah.ayahCount) {
            return AppResult.Failure(AppError.NotFound(place.toString()))
        }
        val drawn = verses.of(place.ayahs).orReturn { return it }
        val kept = runCatchingApp { notes.note(place).first() }.orReturn { return it }
        return AppResult.Success(OpenNote(place, surah.name, drawn, kept?.words))
    }

    /** The first line of the note at [place], live; null while the place has none: the line under «ملاحظة». */
    fun firstLine(place: NotePlace): Flow<String?> = notes.note(place).map { it?.words?.let(NoteWords::firstLine) }

    /**
     * Keeps [text] as the note of [place], and says what that did. It is done to its end once it has begun, also if
     * the page that asked is closed meanwhile. What cannot be written is said as a failure, and nothing is lost of
     * what was kept before.
     */
    suspend fun keep(place: NotePlace, text: String): AppResult<NoteKept> = keeper.keep(place, text)

    /**
     * The note's page is gone with [text] in its field: it is kept all the same, after whatever was being kept
     * when the page went. When it cannot be, the app's shell says so: there is no page left to say it on.
     */
    fun keepAfterLeaving(place: NotePlace, text: String) = keeper.keepAfterLeaving(place, text)

    /** Deletes the note of [place]. Its words do not stay in the file. */
    suspend fun delete(place: NotePlace): AppResult<Unit> = keeper.delete(place)
}

/**
 * Ayahs as rows of a list of verses with nothing lit ([FoundAyah], ADR 0050): each whole, from the verse data, in
 * the same shape as a result of the search, so one row draws them all. An ayah is read once and kept.
 */
internal class ListVerses(private val quran: QuranReader) {
    private val drawn = HashMap<AyahKey, FoundAyah>()

    /** The first ayah's words: what the text's file writes before a surah's first ayah, and is not of that ayah. */
    private var basmala: List<String>? = null

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun of(keys: List<AyahKey>): AppResult<List<FoundAyah>> {
        val unread = keys.filterNot { it in drawn }
        if (unread.isNotEmpty()) {
            val names = quran.surahs().orReturn { return it }.associate { it.number to it.name }
            val opening = basmala ?: quran.ayah(AyahKey(1, 1)).orReturn { return it }.tanzilText.split(' ')
                .also { basmala = it }
            unread.forEach { key ->
                val ayah = quran.ayah(key).orReturn { return it }
                val marked = PlainVerse.of(key, ayah.tanzilText, opening, ranges = emptyList())
                drawn[key] = FoundAyah(
                    ayah = ayah,
                    surahName = names.getValue(key.surah),
                    highlighted = emptySet(),
                    marked = marked.toLitWords(),
                    bare = marked.withoutMarks().toLitWords(),
                )
            }
        }
        return AppResult.Success(keys.map(drawn::getValue))
    }
}

/** The notes of a shelf as its rows, each with its surah's name; and how many ayahs they are written on. */
internal fun List<Note>.asRows(names: Map<Int, String>): List<NoteRow> = map { note ->
    NoteRow(note.place, names.getValue(note.place.surah), NoteWords.firstLine(note.words), note.changedAt)
}

/** How many different ayahs these notes are written on: an ayah under two notes is counted once. */
internal fun List<Note>.ayahsNoted(): Int = flatMapTo(HashSet()) { it.place.ayahs }.size
