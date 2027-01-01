package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.failureOf
import app.albayt.core.common.map
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.NotesRepository
import app.albayt.core.data.StudyWordsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Finding
import app.albayt.core.model.KeptVerse
import app.albayt.core.model.KeptWord
import app.albayt.core.model.Note
import app.albayt.core.model.StudySection
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TiedStudy
import app.albayt.core.model.VerseCollection
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranStudy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Bookmarked ayahs that stand side by side in one surah and were kept together: [first] to [last], which are one
 * ayah when it stands alone. [keptAt] is when the last of them was kept.
 */
data class BookmarkRun(val first: AyahKey, val last: AyahKey, val keptAt: Instant)

/**
 * How the shelf gathers bookmarks into rows (design v10 Q1c draws «الملك ١ إلى ٥» as one row; docs/specs/screens.md,
 * "«المرجعيات»"). A bookmark is kept ayah by ayah, and nothing remembers that several were kept with one press, so
 * it is read from what is kept: ayahs are one row when they follow each other in one surah, with none missing, and
 * were all kept within [TOGETHER] of each other, which is what selecting several and pressing «علامة» does.
 *
 * - Ayahs kept one by one, each some time after the other, are a row each, also when they follow each other.
 * - A run never goes past its surah's end: the ayahs of the next surah are a row of their own.
 * - A bookmark taken off in the middle of a run leaves two rows.
 */
object BookmarkRuns {
    /** Ayahs kept no further apart than this were kept with one press. */
    val TOGETHER: Duration = 2.seconds

    /** [kept] as rows, the last kept first; rows of one moment follow the Mushaf's order. */
    fun of(kept: List<KeptVerse>): List<BookmarkRun> {
        val runs = mutableListOf<MutableList<KeptVerse>>()
        kept.sortedWith(compareBy(MushafOrder) { it.key }).forEach { verse ->
            val run = runs.lastOrNull()
            if (run != null && run.goesOnWith(verse)) run += verse else runs += mutableListOf(verse)
        }
        return runs.map { run -> BookmarkRun(run.first().key, run.last().key, run.maxOf { it.keptAt }) }
            .sortedWith(compareByDescending<BookmarkRun> { it.keptAt }.thenBy(MushafOrder) { it.first })
    }

    /** Whether [next] is the ayah after this run's last, in its surah, and was kept with all of the run. */
    private fun List<KeptVerse>.goesOnWith(next: KeptVerse): Boolean {
        val last = last().key
        if (next.key.surah != last.surah || next.key.ayah != last.ayah + 1) return false
        val earliest = minOf(minOf { it.keptAt }, next.keptAt)
        val latest = maxOf(maxOf { it.keptAt }, next.keptAt)
        return latest - earliest <= TOGETHER
    }
}

/**
 * A row of «علاماتي» (design v10 Q1c): the ayahs of [run], their surah's name, and the page the first of them is
 * printed on. A tap opens the Mushaf at the first.
 */
data class BookmarkRow(val run: BookmarkRun, val surahName: String, val page: Int)

/**
 * What the shelf holds (design v10 Q1c): the [collections] the person named, their studies, the last worked on first;
 * their [bookmarks], the last kept first; and their [notes], the last changed first, written on [notedAyahs] different
 * ayahs in all. «العلامات» is not one of the collections: its ayahs are the bookmarks.
 */
data class ShelfContent(
    val collections: List<VerseCollection>,
    val bookmarks: List<BookmarkRow>,
    val notes: List<NoteRow> = emptyList(),
    val notedAyahs: Int = 0,
) {
    /** Nothing is kept yet: no bookmark, no collection and no note (design v10 E1). */
    val isEmpty: Boolean get() = collections.isEmpty() && bookmarks.isEmpty() && notes.isEmpty()
}

/**
 * One of the person's collections, opened (design v10 Q9): its name, and its ayahs in the person's own order, each
 * ready to draw in any form of a list's verses ([FoundAyah], ADR 0050) with nothing lit. [otherNames] are the names
 * of the person's other collections: the ones this one cannot be renamed to. [notes] is the first line of the note
 * on each of its ayahs that has one of its own: a note belongs to the ayah, so it shows wherever the ayah is.
 *
 * It is a study (ADR 0069): [words] are the words it gathers from, in the order they were added, and [goOn] is the
 * one whose walk was last gone on with and is not at its end («تابع من حيث توقفت»). It may ask a [question]; its ayahs
 * may stand in [sections]; it may be [tied] to other studies; and [findings] are what the person concluded in it, the
 * last changed first.
 */
data class OpenCollection(
    val id: String,
    val name: String,
    val verses: List<FoundAyah>,
    val otherNames: List<String> = emptyList(),
    val notes: Map<AyahKey, String> = emptyMap(),
    val words: List<StudyWordRow> = emptyList(),
    val goOn: StudyWordRow? = null,
    val question: String? = null,
    val sections: List<StudySection> = emptyList(),
    val tied: List<TiedStudy> = emptyList(),
    val findings: List<Finding> = emptyList(),
) {
    /**
     * The ayahs as the page lists them (design v10 Q9b): under each section in turn, each of its ayahs in the study's
     * own order; then, last, those that stand in none. With no section there is one group, of no name.
     */
    val groups: List<AyahGroup> get() {
        val filed = sections.map { one -> AyahGroup(one, verses.filter { it.ayah.key in one.ayahs }) }
        val without = verses.filter { verse -> sections.none { verse.ayah.key in it.ayahs } }
        return if (without.isEmpty() && sections.isNotEmpty()) filed else filed + AyahGroup(null, without)
    }
}

/** The ayahs of a study that stand together on its page: those of a [section], or, with null, those in none. */
data class AyahGroup(val section: StudySection?, val verses: List<FoundAyah>)

/** A study just made: its [id], and how [many] the person now has. */
data class NewStudy(val id: String, val many: Int)

/** What a study gathered, as it is read: its name among the others', its ayahs, its words, and the person's notes. */
private class Gathered(
    val all: List<VerseCollection>,
    val keys: List<AyahKey>,
    val written: List<Note>,
    val kept: List<KeptWord>,
)

/** What the person made of it: its question, its sections, its ties and its findings. */
private class Made(
    val question: String?,
    val sections: List<StudySection>,
    val tied: List<TiedStudy>,
    val findings: List<Finding>,
)

/**
 * The shelf, «المرجعيات» (design v10 Q1c, Q9, E1): what a person kept, read live from the device, and what they do
 * with a collection. A note is written on its own page ([Notes]); the shelf lists them.
 *
 * - A bookmark and a collection are apart ([AyahActions]): deleting a collection, or taking an ayah out of one,
 *   never takes a bookmark off.
 * - An ayah of a collection is given whole, from the verse data, in the same shape as a result of the search
 *   ([FoundAyah], [PlainVerse]), so one row draws both. A quote kept with it by an earlier design is not lit.
 */
@Suppress("LongParameterList") // one for each thing a study is made of, and the Quran
class Shelf(
    private val quran: QuranReader,
    private val collections: CollectionsRepository,
    private val actions: AyahActions,
    private val notes: NotesRepository,
    private val words: StudyWordsRepository,
    private val study: QuranStudy,
    private val parts: StudyParts,
    private val findings: Findings,
) {
    /** The page each bookmark's first ayah is printed on, once read: it never changes. */
    private val pages = HashMap<AyahKey, Int>()

    /** The ayahs of a collection as they are drawn, once read: a move reads none again. */
    private val verses = ListVerses(quran)

    /** The whole shelf, and again each time something in it changes. What cannot be read is said as a failure. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun content(): Flow<AppResult<ShelfContent>> = collections.collections()
        .flatMapLatest { all ->
            val named = all.filterNot { it.isDefault }.asReversed().sortedByDescending { it.changedAt }
            val saved = all.firstOrNull { it.isDefault }
            val kept = if (saved == null) flowOf(emptyList<KeptVerse>()) else collections.kept(saved.id)
            combine(kept, notes.notes()) { verses, written -> gathered(named, BookmarkRuns.of(verses), written) }
        }
        .catch { emit(AppResult.Failure(failureOf(it))) }

    /**
     * The collection [id] with its ayahs, and again each time it changes. Null once the person has no such
     * collection: it was deleted. «العلامات» is not a collection, and is never given.
     */
    fun collection(id: String): Flow<AppResult<OpenCollection?>> {
        val gathered = combine(
            actions.collections(),
            collections.verses(id),
            notes.notes(),
            words.words(id),
        ) { all, verses, written, kept -> Gathered(all, verses.map { it.key }, written, kept) }
        val made = combine(parts.question(id), parts.sections(id), parts.tied(id), findings.ofStudy(id), ::Made)
        return combine(gathered, made) { holds, own ->
            opened(id, holds).map { study ->
                study?.copy(
                    question = own.question,
                    sections = own.sections,
                    tied = own.tied,
                    findings = own.findings,
                )
            }
        }.catch { emit(AppResult.Failure(failureOf(it))) }
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun opened(id: String, holds: Gathered): AppResult<OpenCollection?> {
        val (all, keys) = holds.all to holds.keys
        val collection = all.firstOrNull { it.id == id } ?: return AppResult.Success(null)
        val others = all.filterNot { it.id == id }.map { it.name.orEmpty() }
        // An ayah's own note: the one written on that ayah alone, not one on a run it stands in.
        val own = holds.written.filter { it.place.single && it.place.first in keys }
            .associate { it.place.first to NoteWords.firstLine(it.words) }
        val rows = holds.kept.map { row(it).orReturn { failure -> return failure } }
        val goOn = holds.kept.zip(rows).filter { (_, row) -> row.stoppedAt != null && !row.finished }
            .maxByOrNull { (word, _) -> word.walkedAt ?: Instant.DISTANT_PAST }?.second
        return verses.of(keys).map { OpenCollection(id, collection.name.orEmpty(), it, others, own, rows, goOn) }
    }

    /** A kept word with its places counted, and where among them its walk stopped. */
    private suspend fun row(kept: KeptWord): AppResult<StudyWordRow> = study.placesOf(kept.word).map { places ->
        StudyWordRow(kept.word, places.places.size, kept.stoppedAt?.let(places::numberOf))
    }

    /**
     * «جديدة»: makes an empty collection named [name], with the [question] it asks if it has one. It says which it is
     * and how many collections the person now has, or null when the name cannot be used ([CollectionNames]) and nothing
     * was made.
     */
    suspend fun create(name: String, question: String = ""): NewStudy? {
        val known = actions.collections().first().mapTo(HashSet()) { it.id }
        val count = actions.newCollection(name, emptyList()) ?: return null
        val made = actions.collections().first().first { it.id !in known }.id
        if (StudyQuestion.LIMIT.kept(question) != null) parts.ask(made, question)
        return NewStudy(made, count)
    }

    /**
     * Gives the collection [id] the name [name], and says whether it could: a name must show something, and no other
     * collection of the person's may have it ([CollectionNames]). The name it already has is taken as it is.
     */
    suspend fun rename(id: String, name: String): Boolean {
        val kept = CollectionNames.kept(name) ?: return false
        val others = actions.collections().first().filterNot { it.id == id }
        if (others.any { CollectionNames.same(it.name.orEmpty(), kept) }) return false
        collections.rename(id, kept)
        return true
    }

    /** Deletes the collection [id] with what it holds. The bookmarks of its ayahs stay. */
    suspend fun delete(id: String) = collections.delete(id)

    /**
     * Moves [key] one place down the list it is [shown] in, or up it: past the ayah that stands beside it there. In a
     * section that is the next ayah of the section, which may be further in the study's own order.
     */
    suspend fun move(id: String, key: AyahKey, down: Boolean, shown: List<AyahKey>) {
        val beside = shown.getOrNull(shown.indexOf(key) + if (down) 1 else -1)
        val order = collections.verses(id).first().map { it.key }
        if (key in shown && key in order && beside in order) collections.move(id, key, order.indexOf(beside))
    }

    /** Moves [word] one place down the study's words, or up them, if there is one. */
    suspend fun moveWord(id: String, word: StudyWord, down: Boolean) {
        val order = words.words(id).first().map { it.word }
        val from = order.indexOf(word)
        val to = if (down) from + 1 else from - 1
        if (from >= 0 && to in order.indices) words.move(id, word, to)
    }

    /** Takes [word] out of the study, with the place its walk stopped at. */
    suspend fun removeWord(id: String, word: StudyWord) {
        words.setKept(id, word, kept = false)
    }

    /** Takes [key] out of the collection [id], and out of nothing else: its bookmark stays. */
    suspend fun remove(id: String, key: AyahKey) {
        actions.setCollected(listOf(key), id, collected = false)
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun gathered(
        named: List<VerseCollection>,
        runs: List<BookmarkRun>,
        written: List<Note>,
    ): AppResult<ShelfContent> {
        if (runs.isEmpty() && written.isEmpty()) return AppResult.Success(ShelfContent(named, emptyList()))
        val names = quran.surahs().orReturn { return it }.associate { it.number to it.name }
        val bookmarks = runs.map { run ->
            val page = pages[run.first]
                ?: quran.position(run.first).orReturn { return it }.page.also { pages[run.first] = it }
            BookmarkRow(run, names.getValue(run.first.surah), page)
        }
        return AppResult.Success(ShelfContent(named, bookmarks, written.asRows(names), written.ayahsNoted()))
    }
}
