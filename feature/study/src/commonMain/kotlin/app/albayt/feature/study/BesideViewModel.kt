package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Studying
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordSide
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel

/**
 * «الكل» of one list of «الجوار» (design v10 C3; docs/specs/screens/study.md): every word that stands so to the form of
 * [key], the most frequent first, each opening its places. Nothing is counted but a page that cannot be read.
 */
class BesideViewModel(
    private val key: StudyBesideKey,
    private val studying: Studying,
    private val analytics: Analytics,
) : ScreenViewModel<BesideUiState, BesideIntent, BesideEffect>(
    BesideUiState(StudyWord.of(key.word) as? StudyWord.Form, WordSide.of(key.side) ?: WordSide.Before),
) {
    private var failures = 0

    init {
        read()
    }

    override fun handle(intent: BesideIntent) = when (intent) {
        BesideIntent.Back -> sendEffect(BesideEffect.Back)
        BesideIntent.Retry -> read()
        is BesideIntent.Open -> sendEffect(BesideEffect.Navigate(StudyWordKey(intent.word.code)))
    }

    private fun read() {
        setState { copy(rows = ScreenState.Loading, problem = null) }
        launch(twiceIsSafe = true) {
            val form = currentState.form
            val read = if (form == null) AppResult.Failure(AppError.NotFound(key.word)) else studying.neighbours(form)
            when (read) {
                is AppResult.Success -> {
                    failures = 0
                    setState { copy(rows = ScreenState.Content(read.value.of(side))) }
                }
                is AppResult.Failure -> {
                    fail(ScreenState.fromError(read.error), Problem.of(read.error, again = failures > 0))
                    analytics.problem(read.error, ProblemPart.QuranData)
                }
            }
        }
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(rows = state, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
