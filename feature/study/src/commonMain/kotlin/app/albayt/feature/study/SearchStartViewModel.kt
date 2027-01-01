package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.domain.StudySearching
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * Where «بحث متقدم» starts (design v10 Q7a; docs/specs/screens/study.md). The four starts need nothing read; the kept
 * searches are followed as they change, and counted anew each time the page opens: a row says what its search finds
 * today. What cannot be read leaves the starts as they are.
 */
class SearchStartViewModel(
    private val searching: StudySearching,
    private val analytics: Analytics,
) : ScreenViewModel<SearchStartUiState, SearchStartIntent, SearchStartEffect>(SearchStartUiState()) {

    private var reading: Job? = null

    init {
        read()
    }

    override fun handle(intent: SearchStartIntent) {
        when (intent) {
            SearchStartIntent.Back -> sendEffect(SearchStartEffect.Back)
            SearchStartIntent.Retry -> read()
            is SearchStartIntent.Start ->
                sendEffect(SearchStartEffect.Navigate(StudySearchKey(intent.start.search.code)))
            SearchStartIntent.Compare -> sendEffect(SearchStartEffect.Navigate(StudyCompareKey()))
            is SearchStartIntent.Run -> {
                write(onFailed = { Problems.unanswered(it) }) { searching.used(intent.row) }
                sendEffect(SearchStartEffect.Navigate(StudyFoundKey(intent.row.search.code)))
            }
        }
    }

    private fun read() {
        reading?.cancel()
        setState { copy(kept = ScreenState.Loading) }
        reading = launch(twiceIsSafe = true) {
            val names = (searching.surahs() as? AppResult.Success)?.value.orEmpty().associate { it.number to it.name }
            setState { copy(surahNames = names) }
            searching.keptSearches().collect { read ->
                when (read) {
                    is AppResult.Success ->
                        setState { copy(kept = ScreenState.fromData(read.value) { read.value.isEmpty() }) }
                    is AppResult.Failure -> {
                        setState { copy(kept = ScreenState.fromError(read.error)) }
                        analytics.problem(read.error, ProblemPart.QuranData)
                    }
                }
            }
        }
    }

    override fun failed(cause: Cause) {
        setState { copy(kept = ScreenState.Error(AppError.Unexpected())) }
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
