package app.albayt.feature.shelf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.causeOf
import app.albayt.core.domain.FindingVisit
import app.albayt.core.domain.FindingWords
import app.albayt.core.domain.Findings
import app.albayt.core.domain.OpenFinding
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.Job
import kotlin.time.Instant

/**
 * The page of the finding [id] of the study [studyId] (docs/specs/screens/study.md, "Findings").
 *
 * - **Kept as typed**, as a note is ([AsTyped]): a moment after a key, at once when the app leaves the front, and when
 *   the page is closed, whichever way ([Findings.leave]). Nothing is kept unless the person typed in this visit.
 * - **Earlier wordings.** All that is typed in one visit replaces the words the finding had as the visit began, once
 *   ([FindingVisit]). Bringing an earlier wording back begins a new visit, so the words it replaces are kept too.
 * - **Its ayahs** change on the device at once, and the page follows what is kept.
 * - Once the page shows, a failure never takes it, since it holds what the person typed: what could not be done is
 *   said under the field.
 */
@Suppress("TooManyFunctions") // the field, the ayahs, the wordings and the page's own sheets, each its few lines
class FindingViewModel(
    private val studyId: String,
    private val id: String,
    private val findings: Findings,
    look: VerseListLook,
    private val clock: AppClock,
    private val analytics: Analytics,
) : ScreenViewModel<FindingUiState, FindingIntent, FindingEffect>(FindingUiState()) {

    private val fonts = ShownFonts(look, { launch(work = it) }) { page, font ->
        setState { copy(fonts = fonts + (page to font)) }
    }
    private val words = AsTyped({ launch(work = it) }, ::keep)

    /** The visit, from the moment the finding is first read. */
    private var visit: FindingVisit? = null
    private var reading: Job? = null
    private var failures = 0

    /** Its study is gone, or it was deleted here: nothing of it is kept as the page closes. */
    private var gone = false

    init {
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: FindingIntent) {
        when (intent) {
            FindingIntent.Back -> sendEffect(FindingEffect.Back)
            FindingIntent.Retry -> read()
            is FindingIntent.Typed -> typed(intent.text)
            FindingIntent.Left -> words.atOnce()
            FindingIntent.TryAgain -> if (currentState.failed == FindingFailure.Delete) delete() else words.atOnce()
            is FindingIntent.Open -> setState { copy(over = intent.sheet) }
            FindingIntent.OpenWordings -> openWordings()
            FindingIntent.Close -> setState { copy(over = null) }
            is FindingIntent.BringBack -> bringBack(intent.wording.words)
            is FindingIntent.Mean -> mean(intent.key, intent.place)
            is FindingIntent.Lift -> lift(intent.key)
            is FindingIntent.OpenAyah ->
                sendEffect(FindingEffect.Navigate(MushafKey(verseKey = intent.key.toString())))
            FindingIntent.AddAyah -> sendEffect(FindingEffect.Navigate(FindingAyahsKey(studyId, id)))
            FindingIntent.Copy -> {
                setState { copy(over = null) }
                currentState.finding.dataOrNull?.let { sendEffect(FindingEffect.Copy(currentState.text.trim(), it)) }
            }
            FindingIntent.Delete -> delete()
        }
    }

    override fun onCleared() {
        val visit = visit
        if (visit != null && !gone) {
            findings.leave(id, studyId, currentState.text.takeIf { words.typed }, visit)
        }
        super.onCleared()
    }

    private fun read() {
        reading?.cancel()
        setState { copy(finding = ScreenState.Loading, problem = null) }
        reading = launch(twiceIsSafe = true) {
            findings.open(id, studyId).collect { result ->
                when (result) {
                    is AppResult.Success -> show(result.value)
                    is AppResult.Failure -> unread(
                        ScreenState.fromError(result.error),
                        Problem.of(result.error, failures > 0),
                    ) { analytics.problem(result.error, ProblemPart.Shelf) }
                }
            }
        }
    }

    private suspend fun show(finding: OpenFinding?) {
        if (finding == null) {
            if (!gone) sendEffect(FindingEffect.Back)
            gone = true
            return
        }
        fonts.follow(finding.ayahs.map { it.verse })
        val first = visit == null
        if (first) visit = FindingVisit(findings.newId(), finding.words)
        failures = 0
        setState {
            copy(
                finding = ScreenState.Content(finding),
                written = finding.writtenAt?.let(::day),
                changed = finding.changedAt?.let(::day),
                // What the person typed is theirs: it is never replaced by what was read.
                text = if (words.typed || !first) text else finding.words,
                problem = null,
            )
        }
    }

    private fun day(at: Instant) = KeptDay.of(at, clock.now(), clock.timeZone)

    private fun unread(state: ScreenState<OpenFinding>, problem: Problem, report: () -> Unit) {
        // Once the page shows, it holds what the person typed: it stays.
        if (currentState.finding is ScreenState.Content) return
        setState { copy(finding = state, problem = problem) }
        failures++
        report()
    }

    override fun failed(cause: Cause) {
        if (currentState.problem != null) return
        unread(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, failures > 0)) {
            analytics.problem(cause, ProblemPart.Shelf)
        }
    }

    private fun typed(text: String) {
        if (currentState.finding !is ScreenState.Content) return
        val now = FindingWords.LIMIT.typed(text)
        if (now == currentState.text) return
        setState { copy(text = now) }
        words.typed()
    }

    /** Keeps what the field holds now, and says on the page whether it could. */
    private suspend fun keep() {
        val visit = visit ?: return
        if (gone) return
        answered(FindingFailure.Keep, findings.keep(id, studyId, currentState.text, visit))
    }

    /** Whether [result] is a yes; a failure stands under the field until something is done. */
    private fun answered(failure: FindingFailure, result: AppResult<*>): Boolean {
        setState {
            when (result) {
                is AppResult.Success -> copy(failed = null, failedBy = null)
                is AppResult.Failure -> copy(failed = failure, failedBy = causeOf(result.error))
            }
        }
        return result is AppResult.Success
    }

    private fun openWordings() {
        val earlier = currentState.finding.dataOrNull?.earlier.orEmpty()
        setState { copy(over = FindingSheet.Wordings(earlier.associate { it.id to day(it.replacedAt) })) }
    }

    /**
     * What is in the field is kept first, in the visit it was typed in; then [earlier] takes its place in a new one.
     */
    private fun bringBack(earlier: String) {
        setState { copy(over = null) }
        words.drop()
        write {
            val now = visit ?: return@write
            val held = currentState.text
            if (words.typed && !answered(FindingFailure.Keep, findings.keep(id, studyId, held, now))) return@write
            // A field that was emptied left the finding with the words of its visit.
            visit = FindingVisit(findings.newId(), FindingWords.LIMIT.kept(held) ?: now.words)
            setState { copy(text = earlier) }
            words.typed()
            words.atOnce()
        }
    }

    private fun mean(key: AyahKey, place: Int) {
        setState { copy(over = null) }
        write { answered(FindingFailure.Ayahs, findings.mean(id, key, place)) }
    }

    private fun lift(key: AyahKey) {
        setState { copy(over = null) }
        write { answered(FindingFailure.Ayahs, findings.lift(id, key)) }
    }

    /** «احذف»: the finding goes with the wordings it had, and its page closes. */
    private fun delete() {
        setState { copy(over = null) }
        words.drop()
        write {
            if (answered(FindingFailure.Delete, findings.delete(id)) && !gone) {
                gone = true
                sendEffect(FindingEffect.Back)
            }
        }
    }
}
