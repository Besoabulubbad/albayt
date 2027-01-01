package app.albayt.core.quran

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.Door
import app.albayt.core.model.DoorInSurah
import app.albayt.core.model.DoorLayout
import app.albayt.core.model.DoorMention
import app.albayt.core.model.Neighbours
import app.albayt.core.model.RootCount
import app.albayt.core.model.RootForms
import app.albayt.core.model.RootUsage
import app.albayt.core.model.SharedPhrase
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudyWord
import app.albayt.core.model.SurahOverview
import app.albayt.core.model.WordMorphology
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.model.WrittenShape
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The study engine (ADR 0012): the text explaining itself. Grows with word study and roots in Phase 3b. */
@Suppress("TooManyFunctions") // one question of the text each
interface QuranStudy {
    /**
     * The phrases this ayah shares with others, longest first, then the rarest: each with every other place it
     * appears. Empty when the ayah shares none.
     */
    suspend fun sharedPhrases(key: AyahKey): AppResult<List<SharedPhrase>>

    /** Each word's root, lemma and stem, in the Mushaf's word order. */
    suspend fun morphology(key: AyahKey): AppResult<List<WordMorphology>>

    /**
     * How often [root] occurs and in how many ayahs. [root] may be typed with spaces or hamza forms («ص ب ر»,
     * «أمن»); NotFound when no root has these letters.
     */
    suspend fun rootUsage(root: String): AppResult<RootUsage>

    /** The words of an ayah in its order, each with what its study opens and how many places that has. */
    suspend fun wordsOf(key: AyahKey): AppResult<List<AyahWord>>

    /** Every place of [word]. NotFound when the text has none. */
    suspend fun placesOf(word: StudyWord): AppResult<WordPlaces>

    /** The forms of the root [letters] («صلو»). NotFound when no root has these letters. */
    suspend fun formsOf(letters: String): AppResult<RootForms>

    /** «الرسم»: the ways the Mushaf writes [form], the most frequent first. NotFound when the text has no such form. */
    suspend fun shapesOf(form: StudyWord.Form): AppResult<List<WrittenShape>>

    /** «الجوار»: what stands beside [form] in the Quran. NotFound when the text has no such form. */
    suspend fun neighboursOf(form: StudyWord.Form): AppResult<Neighbours>

    /** «المتشابهة»: the ayahs that share a run of four words or more with [key]; none when there is none. */
    suspend fun ayahsLike(key: AyahKey): AppResult<SimilarAyahs>

    /** Every run of four words or more that two ayahs or more share, the longest first. */
    suspend fun sharedRuns(): AppResult<List<SharedRun>>

    /** What the words lit at [ranges] are studied as, the one with the most of them first, then by their letters. */
    suspend fun studyWordsAt(ranges: List<WordRange>): AppResult<List<StudyWord>>

    /** Makes the words' places ready, so that the first ayah studied does not wait for them. */
    suspend fun prepare()

    /** Surah overview: facts, span, its [rootCount] most frequent roots, sajdas and the doors that quote it. */
    suspend fun surahOverview(surah: Int, rootCount: Int = TOP_ROOTS): AppResult<SurahOverview>

    /** The doors that include this ayah (entries, cards, quotes), in door order; hidden doors flagged. */
    suspend fun doorsQuoting(key: AyahKey): AppResult<List<DoorMention>>

    companion object {
        const val TOP_ROOTS = 10
    }
}

internal class SqlQuranStudy(
    private val provider: QuranDatabaseProvider,
    private val dispatchers: DispatcherProvider,
    private val index: QuranTextIndex = QuranTextIndex(provider, dispatchers),
    private val reader: QuranReader = SqlQuranReader(provider, dispatchers),
    private val content: ContentReader = BundledContentReader(reader, dispatchers),
) : QuranStudy {

    override suspend fun sharedPhrases(key: AyahKey): AppResult<List<SharedPhrase>> = withContext(dispatchers.io) {
        runCatchingApp {
            val queries = provider.get().quranQueries
            queries.phrasesInAyah(key.surah.toLong(), key.ayah.toLong()).executeAsList()
                .distinctBy { it.phrase } // a phrase twice in one ayah: shown once, at its first place
                .map { row ->
                    val here = WordRange(key, row.first_word.toInt(), row.last_word.toInt())
                    val elsewhere = queries.placesOfPhrase(row.phrase).executeAsList()
                        .map { place ->
                            val ayah = AyahKey(place.surah.toInt(), place.ayah.toInt())
                            WordRange(ayah, place.first_word.toInt(), place.last_word.toInt())
                        }
                        .filterNot { it == here }
                    SharedPhrase(here, elsewhere)
                }
        }
    }

    override suspend fun morphology(key: AyahKey): AppResult<List<WordMorphology>> = withContext(dispatchers.io) {
        runCatchingApp {
            provider.get().quranQueries
                .wordMorphology(key.surah.toLong(), key.ayah.toLong()) { position, root, lemma, stem ->
                    WordMorphology(position.toInt(), root, lemma, stem)
                }
                .executeAsList()
        }
    }

    private val lock = Mutex()
    private var made: WordStudies? = null

    /** Made on first use from the text in memory, and kept for the app's life. */
    private suspend fun words(): WordStudies {
        val ayahs = index.ayahs()
        val shapes = index.shapes()
        return lock.withLock { made ?: WordStudies(ayahs, shapes).also { made = it } }
    }

    override suspend fun prepare() {
        withContext(dispatchers.default) { runCatchingApp { words() } }
    }

    override suspend fun wordsOf(key: AyahKey) = found("$key") { wordsOf(key) }

    private val runsLock = Mutex()
    private var runsMade: SharedRuns? = null

    /** Read on first use, and kept for the app's life. */
    private suspend fun runs(): SharedRuns = runsLock.withLock {
        runsMade ?: withContext(dispatchers.io) {
            val rows = provider.get().quranQueries.allPhrasePlaces { phrase, surah, ayah, first, last ->
                phrase to WordRange(AyahKey(surah.toInt(), ayah.toInt()), first.toInt(), last.toInt())
            }.executeAsList()
            SharedRuns(rows.groupBy({ it.first }, { it.second }).values.toList())
        }.also { runsMade = it }
    }

    override suspend fun ayahsLike(key: AyahKey): AppResult<SimilarAyahs> =
        withContext(dispatchers.default) { runCatchingApp { runs().like(key) } }

    override suspend fun sharedRuns(): AppResult<List<SharedRun>> =
        withContext(dispatchers.default) { runCatchingApp { runs().all } }

    override suspend fun placesOf(word: StudyWord): AppResult<WordPlaces> = if (word is StudyWord.Run) {
        withContext(dispatchers.default) {
            runCatchingApp { runs().placesOf(word) ?: throw AppFailure(AppError.NotFound(word.code)) }
        }
    } else {
        found(word.code) { placesOf(word) }
    }

    override suspend fun neighboursOf(form: StudyWord.Form) = found(form.code) { neighboursOf(form) }

    override suspend fun shapesOf(form: StudyWord.Form) = found(form.code) { shapesOf(form) }

    override suspend fun studyWordsAt(ranges: List<WordRange>) = found("$ranges") { behind(ranges) }

    override suspend fun formsOf(letters: String) = found(letters) { formsOf(letters) }

    private suspend fun <T : Any> found(what: String, read: WordStudies.() -> T?): AppResult<T> =
        withContext(dispatchers.default) {
            runCatchingApp { words().read() ?: throw AppFailure(AppError.NotFound(what)) }
        }

    override suspend fun surahOverview(surah: Int, rootCount: Int): AppResult<SurahOverview> = try {
        val info = reader.surahs().valueOrStop().firstOrNull { it.number == surah }
            ?: throw Stop(AppError.NotFound("surah $surah"))
        val firstJuz = reader.position(AyahKey(surah, 1)).valueOrStop().juz
        val lastJuz = reader.position(AyahKey(surah, info.ayahCount)).valueOrStop().juz
        val doors = content.doors().valueOrStop()
        withContext(dispatchers.io) {
            runCatchingApp {
                val queries = provider.get().quranQueries
                val span = queries.surahSpan(surah.toLong()).executeAsOne()
                SurahOverview(
                    surah = info,
                    pages = span.first_page!!.toInt()..span.last_page!!.toInt(),
                    juz = firstJuz..lastJuz,
                    wordCount = span.words!!.toInt(),
                    topRoots = queries.surahRoots(surah.toLong(), rootCount.toLong()).executeAsList()
                        .map { RootCount(it.letters, it.occurrences.toInt()) },
                    sajdas = queries.sajdasIn(surah.toLong()).executeAsList().map { AyahKey(surah, it.toInt()) },
                    doors = doors.mapNotNull { door -> door.inSurah(surah) },
                )
            }
        }
    } catch (stop: Stop) {
        AppResult.Failure(stop.error)
    }

    /** Carries a failed step's error out unchanged. */
    private class Stop(val error: AppError) : Exception()

    private fun <T> AppResult<T>.valueOrStop(): T = when (this) {
        is AppResult.Success -> value
        is AppResult.Failure -> throw Stop(error)
    }

    override suspend fun doorsQuoting(key: AyahKey): AppResult<List<DoorMention>> = try {
        val doors = content.doors().valueOrStop()
        AppResult.Success(doors.filter { key in it.ayahKeys() }.map { DoorMention(it.id, it.title, it.visible) })
    } catch (stop: Stop) {
        AppResult.Failure(stop.error)
    }

    /** The door's ayahs from [surah], in order. */
    private fun Door.inSurah(surah: Int): DoorInSurah? {
        val keys = ayahKeys().filter { it.surah == surah }.sortedBy { it.ayah }
        return if (keys.isEmpty()) null else DoorInSurah(id, title, visible, keys)
    }

    /** Every ayah a door includes: its entries' verses, its cards and every quote in its layout. */
    private fun Door.ayahKeys(): Set<AyahKey> {
        return buildSet {
            entries.forEach { entry -> addAll(entry.verses) }
            cards.forEach { add(it.quote.key) }
            when (val design = layout) {
                is DoorLayout.Evidence -> design.sections.forEach { section ->
                    section.items.forEach { add(it.quote.key) }
                }
                is DoorLayout.Passages -> design.passages.forEach { p ->
                    add(p.opens.key)
                    p.closes?.let { add(it.key) }
                    p.verdict?.let { add(it.key) }
                    p.steps.forEach { add(it.quote.key) }
                }
                null -> Unit
            }
        }
    }

    override suspend fun rootUsage(root: String): AppResult<RootUsage> = withContext(dispatchers.io) {
        val queries = provider.get().quranQueries
        val wanted = rootForm(root)
        val letters = runCatchingApp { queries.rootLetters().executeAsList().firstOrNull { rootForm(it) == wanted } }
        when {
            letters is AppResult.Failure -> letters
            (letters as AppResult.Success).value == null -> AppResult.Failure(AppError.NotFound(root))
            else -> runCatchingApp {
                val found = letters.value!!
                val usage = queries.rootUsage(found).executeAsOne()
                RootUsage(found, usage.occurrences.toInt(), usage.ayahs.toInt())
            }
        }
    }
}

/** Root letters for comparison: no spaces, letter forms unified (QuranText.searchForm). */
internal fun rootForm(root: String): String = QuranText.searchForm(root.filterNot(Char::isWhitespace))
