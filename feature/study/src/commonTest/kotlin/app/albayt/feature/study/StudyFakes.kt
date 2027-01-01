package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.data.StudyWordsRepository
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.DoorMention
import app.albayt.core.model.KeptSearch
import app.albayt.core.model.KeptWord
import app.albayt.core.model.Neighbours
import app.albayt.core.model.RootForm
import app.albayt.core.model.RootForms
import app.albayt.core.model.RootUsage
import app.albayt.core.model.SharedPhrase
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahOverview
import app.albayt.core.model.WordMorphology
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.model.WrittenShape
import app.albayt.core.model.rootLetters
import app.albayt.core.quran.GroupedResults
import app.albayt.core.quran.Jump
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.ManualResult
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.QuranStudy
import app.albayt.core.quran.Reference
import app.albayt.core.quran.ReferenceWords
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchResult
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.SmartResult
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * The words of a person's studies in memory, by the rules of the real ones (`StudyWordsRepositoryTest`): a word is in
 * a study once, in the order added; a walk is kept only for a word the study holds, at the moment [now] says.
 */
internal class StudyWordsInMemory(var now: Instant = Instant.fromEpochMilliseconds(0)) : StudyWordsRepository {
    private val kept = MutableStateFlow(emptyMap<String, List<KeptWord>>())
    private val added = mutableMapOf<Pair<String, StudyWord>, Instant>()

    /** While set, the phone is full: no step of a walk can be written. */
    var full = false

    override fun words(studyId: String): Flow<List<KeptWord>> = kept.map { it[studyId].orEmpty() }

    override fun studiesWith(word: StudyWord): Flow<Set<String>> =
        kept.map { all -> all.filterValues { words -> words.any { it.word == word } }.keys }

    override suspend fun setKept(studyId: String, word: StudyWord, kept: Boolean): Boolean {
        val own = this.kept.value[studyId].orEmpty()
        if (own.any { it.word == word } == kept) return false
        if (kept) added[studyId to word] = now
        val next = if (kept) own + KeptWord(word, null, null) else own.filterNot { it.word == word }
        this.kept.value += studyId to next
        return true
    }

    override suspend fun move(studyId: String, word: StudyWord, index: Int) {
        val own = kept.value[studyId].orEmpty()
        val moving = own.firstOrNull { it.word == word } ?: return
        kept.value += studyId to (own - moving).toMutableList().apply { add(index.coerceIn(0, size), moving) }
    }

    override suspend fun stopAt(studyId: String, word: StudyWord, place: WordRange) {
        if (full) throw AppFailure(AppError.NoRoom)
        val own = kept.value[studyId].orEmpty()
        kept.value += studyId to own.map { if (it.word == word) KeptWord(word, place, now) else it }
    }

    override fun searches(): Flow<List<KeptSearch>> = kept.map { all ->
        all.flatMap { (study, words) ->
            words.mapNotNull { word ->
                (word.word as? StudyWord.Search)?.let {
                    KeptSearch(study, it.search, word.walkedAt ?: added.getValue(study to word.word))
                }
            }
        }.sortedByDescending { it.usedAt }
    }

    override suspend fun used(studyId: String, search: StudySearch) {
        val own = kept.value[studyId].orEmpty()
        kept.value += studyId to own.map { if (it.word == StudyWord.Search(search)) it.copy(walkedAt = now) else it }
    }
}

/** What stands together here: what is beside a form, the ayahs like an ayah, and the runs that ayahs share. */
internal class FewTogether(
    val neighbours: Map<StudyWord.Form, Neighbours> = emptyMap(),
    val alike: Map<AyahKey, SimilarAyahs> = emptyMap(),
    val runs: List<SharedRun> = emptyList(),
)

/**
 * The study of a few words: each of [places] has the places given. An ayah's words are the ones that have a place in
 * it, in order; a root's forms are the ones here of its letters.
 */
internal class FewWords(
    private val places: Map<StudyWord, List<WordRange>> = emptyMap(),
    private val shapes: Map<StudyWord, List<WrittenShape>> = emptyMap(),
    private val together: FewTogether = FewTogether(),
) : QuranStudy {
    /** While set, nothing can be read. */
    var broken = false

    private fun <T> read(value: () -> T?): AppResult<T> = when {
        broken -> AppResult.Failure(AppError.Unexpected())
        else -> value()?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.NotFound("word"))
    }

    override suspend fun wordsOf(key: AyahKey): AppResult<List<AyahWord>> = read {
        places.entries.flatMap { (word, at) -> at.filter { it.key == key }.map { it.first to word } }
            .sortedBy { it.first }
            .mapIndexed { i, (_, word) -> AyahWord(i + 1, word, word.rootLetters, places.getValue(word).size) }
    }

    override suspend fun placesOf(word: StudyWord): AppResult<WordPlaces> = read {
        if (word is StudyWord.Root) {
            val all = places.filterKeys { it.rootLetters == word.letters }.values.flatten()
            WordPlaces(word, all.sortedWith(compareBy({ it.key.surah }, { it.key.ayah }, { it.first })))
                .takeIf { all.isNotEmpty() }
        } else {
            places[word]?.let { WordPlaces(word, it) }
        }
    }

    override suspend fun formsOf(letters: String): AppResult<RootForms> = read {
        val forms = places.filterKeys { it.rootLetters == letters }.map { (word, at) -> RootForm(word, at.size) }
        val all = places.filterKeys { it.rootLetters == letters }.values.flatten()
        RootForms(letters, forms, all.size, all.distinctBy { it.key }.size).takeIf { forms.isNotEmpty() }
    }

    override suspend fun shapesOf(form: StudyWord.Form): AppResult<List<WrittenShape>> = read {
        shapes[form].orEmpty()
    }

    override suspend fun studyWordsAt(ranges: List<WordRange>): AppResult<List<StudyWord>> = read {
        places.filterValues { at -> at.any { it in ranges } }.keys.toList()
    }

    override suspend fun neighboursOf(form: StudyWord.Form): AppResult<Neighbours> = read {
        together.neighbours[form] ?: Neighbours(emptyList(), emptyList(), emptyList())
    }

    override suspend fun ayahsLike(key: AyahKey): AppResult<SimilarAyahs> = read {
        together.alike[key] ?: SimilarAyahs(emptyList(), emptyList())
    }

    override suspend fun sharedRuns(): AppResult<List<SharedRun>> = read { together.runs }

    override suspend fun prepare() = Unit
    override suspend fun sharedPhrases(key: AyahKey): AppResult<List<SharedPhrase>> = error("unused")
    override suspend fun morphology(key: AyahKey): AppResult<List<WordMorphology>> = error("unused")
    override suspend fun rootUsage(root: String): AppResult<RootUsage> = error("unused")
    override suspend fun surahOverview(surah: Int, rootCount: Int): AppResult<SurahOverview> = error("unused")
    override suspend fun doorsQuoting(key: AyahKey): AppResult<List<DoorMention>> = error("unused")
}

/** The ayahs as the app draws them: the real use case over [quran], with a search that is never asked. */
internal fun verses(quran: QuranReader) = SearchQuranText(NoSearch, quran, NoSearches, TestDispatcherProvider())

private object NoSearches : SearchHistoryRepository {
    override fun recent(): Flow<List<SearchQuery>> = flowOf(emptyList())
    override suspend fun record(query: SearchQuery) = Unit
    override suspend fun remove(query: SearchQuery) = Unit
    override suspend fun clear() = Unit
}

private object NoSearch : QuranSearch {
    override suspend fun prepare() = Unit
    override suspend fun words(query: String, limit: Int): AppResult<SearchResult> = error("unused")
    override suspend fun jump(text: String, pageWords: Set<String>, surahWords: Set<String>): AppResult<Jump?> =
        error("unused")
    override suspend fun advanced(query: SearchQuery, limit: Int): AppResult<GroupedResults> = error("unused")
    override suspend fun surahs(query: String): AppResult<List<Surah>> = error("unused")
    override suspend fun smart(
        text: String,
        scope: SearchScope,
        typing: Boolean,
        everyCount: Boolean,
        at: SearchStep?,
    ) = AppResult.Success(SmartResult.NOTHING)
    override suspend fun manual(query: ManualQuery): AppResult<ManualResult> = error("unused")
    override suspend fun reference(text: String, words: ReferenceWords): AppResult<Reference?> = error("unused")
}
