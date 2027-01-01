package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.Problems
import app.albayt.core.common.causeOf
import app.albayt.core.common.failureOf
import app.albayt.core.common.map
import app.albayt.core.common.net
import app.albayt.core.common.runCatchingApp
import app.albayt.core.data.FindingsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.Finding
import app.albayt.core.model.KeptFinding
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The rules of a finding's words: those of a note, at most as long. */
object FindingWords {
    val LIMIT = WordsLimit(most = 2_000)
}

/** An ayah a finding rests on, ready to draw, with the word of it that is meant lit ([word]; null while none is). */
data class RestingVerse(val verse: FoundAyah, val word: WordRange?)

/**
 * A finding as its page shows it (design v10 Q9d): the study it is of ([study] is its name), its [words], when they
 * were written and last changed (null while nothing of it is kept yet), the ayahs it rests on, and the wordings it
 * had, the last replaced first.
 */
data class OpenFinding(
    val studyId: String,
    val study: String,
    val words: String = "",
    val writtenAt: Instant? = null,
    val changedAt: Instant? = null,
    val ayahs: List<RestingVerse> = emptyList(),
    val earlier: List<EarlierWording> = emptyList(),
)

/**
 * One visit to a finding's page, or the part of one since an earlier wording was brought back: [words] are the ones
 * the finding had as it began. What is typed in it replaces them once, however many keys it takes.
 */
data class FindingVisit(val id: String, val words: String)

/**
 * What a person concludes in a study (design v10 Q9c, Q9d; ADR 0073): written in their own words, kept as it is typed,
 * resting on ayahs of the Quran, and with every wording it had before.
 *
 * - **A finding is changed only by its words and its ayahs.** A field that is emptied keeps nothing in the place of
 *   the words: the finding goes back to the ones it had as the visit began. Deleting it is a thing of its own.
 * - **A finding with neither words nor ayahs is none:** what is left of it goes when its page is left.
 */
@OptIn(ExperimentalUuidApi::class)
class Findings(
    private val verses: SearchQuranText,
    private val findings: FindingsRepository,
    private val actions: AyahActions,
    dispatchers: DispatcherProvider,
) {
    /** What is kept after its page has gone: this outlives the page, and is never cancelled with it. */
    private val afterLeaving = CoroutineScope(SupervisorJob() + dispatchers.io + net())

    /** One change at a time, in the order asked. */
    private val one = Mutex()

    fun newId(): String = Uuid.random().toString()

    /** The findings of the study, the last changed first. */
    fun ofStudy(studyId: String): Flow<List<Finding>> =
        findings.findings().map { all -> all.filter { it.studyId == studyId } }

    /** The findings that rest on [key], in every study, the last changed first. */
    fun restingOn(key: AyahKey): Flow<List<Finding>> =
        combine(findings.findings(), findings.restingOn(key)) { all, resting -> all.filter { it.id in resting } }

    /**
     * The finding [id] of the study [studyId], and again each time it changes. While nothing of it is kept it is there
     * with no words, to be written. Null once the person has no such study.
     */
    fun open(id: String, studyId: String): Flow<AppResult<OpenFinding?>> =
        combine(actions.collections(), findings.finding(id)) { studies, kept ->
            opened(studies.firstOrNull { it.id == studyId }, kept)
        }.catch { emit(AppResult.Failure(failureOf(it))) }

    private suspend fun opened(study: VerseCollection?, kept: KeptFinding?): AppResult<OpenFinding?> {
        if (study == null) return AppResult.Success(null)
        val named = OpenFinding(study.id, study.name.orEmpty())
        return if (kept == null) AppResult.Success(named) else drawn(named, kept)
    }

    /**
     * The findings of the study with every ayah they rest on, as they leave the phone when a study is given as text.
     */
    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun whole(studyId: String): AppResult<List<OpenFinding>> {
        val all = runCatchingApp { ofStudy(studyId).first().mapNotNull { findings.finding(it.id).first() } }
        return AppResult.Success(
            all.orReturn { return it }.map { drawn(OpenFinding(studyId, study = ""), it).orReturn { no -> return no } },
        )
    }

    private suspend fun drawn(named: OpenFinding, kept: KeptFinding): AppResult<OpenFinding> {
        // The word that is meant is lit as the search lights one.
        return verses.show(kept.ayahs.map { AyahHit(it.key, listOfNotNull(it.word)) }).map { drawn ->
            named.copy(
                words = kept.words,
                writtenAt = kept.writtenAt,
                changedAt = kept.changedAt,
                ayahs = drawn.zip(kept.ayahs) { verse, ayah -> RestingVerse(verse, ayah.word) },
                earlier = kept.earlier,
            )
        }
    }

    /** Keeps [text] as the words of the finding, and says whether that changed it. */
    suspend fun keep(id: String, studyId: String, text: String, visit: FindingVisit): AppResult<Boolean> =
        change { put(id, studyId, text, visit) }

    private suspend fun put(id: String, studyId: String, text: String, visit: FindingVisit): Boolean {
        val words = FindingWords.LIMIT.kept(text)
        // Nothing of it is kept yet, and there is nothing to keep.
        if (words == null && findings.finding(id).first() == null) return false
        return findings.put(id, studyId, words ?: visit.words, visit.id)
    }

    /**
     * The page is gone with [text] in its field (null when nothing was typed): it is kept all the same, and a finding
     * left with neither words nor ayahs goes. What cannot be kept is said by the app's shell.
     */
    fun leave(id: String, studyId: String, text: String?, visit: FindingVisit) {
        afterLeaving.launch {
            val left = change {
                if (text != null) put(id, studyId, text, visit)
                val kept = findings.finding(id).first()
                if (kept != null && kept.words.isEmpty() && kept.ayahs.isEmpty()) findings.delete(id)
            }
            if (left is AppResult.Failure) Problems.unanswered(causeOf(left.error))
        }
    }

    /** The finding rests on every one of [keys] too; it is made, without words, if nothing of it is kept yet. */
    suspend fun restOn(id: String, studyId: String, keys: List<AyahKey>): AppResult<Unit> =
        change { findings.restOn(id, studyId, keys) }

    /**
     * The word drawn at [place] of the ayah [key] (0-based) is the one meant in it; the one that was meant already is
     * meant no more. The ayah's mark is no word, and changes nothing.
     */
    suspend fun mean(id: String, key: AyahKey, place: Int): AppResult<Unit> {
        val word = when (val read = verses.wordDrawnAt(key, place)) {
            is AppResult.Success -> read.value ?: return AppResult.Success(Unit)
            is AppResult.Failure -> return read
        }
        return change {
            val now = findings.finding(id).first()?.ayahs?.firstOrNull { it.key == key }?.word
            findings.mean(id, key, word.takeIf { it != now })
        }
    }

    suspend fun lift(id: String, key: AyahKey): AppResult<Unit> = change { findings.lift(id, key) }

    /** Deletes the finding with its earlier wordings. Their words do not stay in the file. */
    suspend fun delete(id: String): AppResult<Unit> = change { findings.delete(id) }

    /** Each change is done to its end once it has begun, also if the page that asked is closed meanwhile. */
    private suspend fun <T> change(block: suspend () -> T): AppResult<T> = withContext(NonCancellable) {
        one.withLock { runCatchingApp { block() } }
    }
}
