package app.albayt.core.domain

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.map
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.KeptVerse
import app.albayt.core.model.VerseCollection
import app.albayt.core.quran.PlainVerse
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
 * What the shelf holds (design v10 Q1c): the [collections] the person named, the last made first, and their
 * [bookmarks], the last kept first. «العلامات» is not one of the collections: its ayahs are the bookmarks.
 */
data class ShelfContent(val collections: List<VerseCollection>, val bookmarks: List<BookmarkRow>) {
    /** Nothing is kept yet: no bookmark and no collection (design v10 E1). */
    val isEmpty: Boolean get() = collections.isEmpty() && bookmarks.isEmpty()
}

/**
 * One of the person's collections, opened (design v10 Q9): its name, and its ayahs in the person's own order, each
 * ready to draw in any form of a list's verses ([FoundAyah], ADR 0050) with nothing lit. [otherNames] are the names
 * of the person's other collections: the ones this one cannot be renamed to.
 */
data class OpenCollection(
    val id: String,
    val name: String,
    val verses: List<FoundAyah>,
    val otherNames: List<String> = emptyList(),
)

/**
 * The shelf, «المرجعيات» (design v10 Q1c, Q9, E1): what a person kept, read live from the device, and what they do
 * with a collection. Notes are not here yet.
 *
 * - A bookmark and a collection are apart ([AyahActions]): deleting a collection, or taking an ayah out of one,
 *   never takes a bookmark off.
 * - An ayah of a collection is given whole, from the verse data, in the same shape as a result of the search
 *   ([FoundAyah], [PlainVerse]), so one row draws both. A quote kept with it by an earlier design is not lit.
 */
class Shelf(
    private val quran: QuranReader,
    private val collections: CollectionsRepository,
    private val actions: AyahActions,
) {
    /** The page each bookmark's first ayah is printed on, once read: it never changes. */
    private val pages = HashMap<AyahKey, Int>()

    /** The ayahs of a collection as they are drawn, once read: a move reads none again. */
    private val drawn = HashMap<AyahKey, FoundAyah>()

    /** The first ayah's words: what the text's file writes before a surah's first ayah, and is not of that ayah. */
    private var basmala: List<String>? = null

    /** The whole shelf, and again each time something in it changes. What cannot be read is said as a failure. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun content(): Flow<AppResult<ShelfContent>> = collections.collections()
        .flatMapLatest { all ->
            val named = all.filterNot { it.isDefault }.asReversed()
            val saved = all.firstOrNull { it.isDefault }
            val kept = if (saved == null) flowOf(emptyList<KeptVerse>()) else collections.kept(saved.id)
            kept.map { verses -> rows(BookmarkRuns.of(verses)).map { ShelfContent(named, it) } }
        }
        .catch { emit(AppResult.Failure(AppError.Unexpected(it))) }

    /**
     * The collection [id] with its ayahs, and again each time it changes. Null once the person has no such
     * collection: it was deleted. «العلامات» is not a collection, and is never given.
     */
    fun collection(id: String): Flow<AppResult<OpenCollection?>> =
        combine(actions.collections(), collections.verses(id)) { all, verses -> opened(id, all, verses.map { it.key }) }
            .catch { emit(AppResult.Failure(AppError.Unexpected(it))) }

    private suspend fun opened(
        id: String,
        all: List<VerseCollection>,
        keys: List<AyahKey>,
    ): AppResult<OpenCollection?> {
        val collection = all.firstOrNull { it.id == id } ?: return AppResult.Success(null)
        val others = all.filterNot { it.id == id }.map { it.name.orEmpty() }
        return drawn(keys).map { OpenCollection(id, collection.name.orEmpty(), it, others) }
    }

    /**
     * «جديدة»: makes an empty collection named [name]. It says how many collections the person now has, or null when
     * the name cannot be used ([CollectionNames]) and nothing was made.
     */
    suspend fun create(name: String): Int? = actions.newCollection(name, emptyList())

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

    /** Moves [key] one place towards the end of the collection ([down]) or towards its start, if there is one. */
    suspend fun move(id: String, key: AyahKey, down: Boolean) {
        val order = collections.verses(id).first().map { it.key }
        val from = order.indexOf(key)
        val to = if (down) from + 1 else from - 1
        if (from >= 0 && to in order.indices) collections.move(id, key, to)
    }

    /** Takes [key] out of the collection [id], and out of nothing else: its bookmark stays. */
    suspend fun remove(id: String, key: AyahKey) {
        actions.setCollected(listOf(key), id, collected = false)
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun rows(runs: List<BookmarkRun>): AppResult<List<BookmarkRow>> {
        if (runs.isEmpty()) return AppResult.Success(emptyList())
        val names = quran.surahs().orReturn { return it }.associate { it.number to it.name }
        return AppResult.Success(
            runs.map { run ->
                val page = pages[run.first]
                    ?: quran.position(run.first).orReturn { return it }.page.also { pages[run.first] = it }
                BookmarkRow(run, names.getValue(run.first.surah), page)
            },
        )
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    private suspend fun drawn(keys: List<AyahKey>): AppResult<List<FoundAyah>> {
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
