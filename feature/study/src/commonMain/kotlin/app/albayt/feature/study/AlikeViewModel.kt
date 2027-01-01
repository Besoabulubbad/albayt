package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * «الآيات المتشابهة» (design v10 Q1c; docs/specs/screens/study.md): every run of four words or more that two ayahs or
 * more share, the longest first. The ayahs are read as the list comes to them. Nothing is counted but a page that
 * cannot be read.
 */
class AlikeViewModel(
    private val studying: Studying,
    look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<AlikeUiState, AlikeIntent, AlikeEffect>(AlikeUiState()) {

    private var reading: Job? = null
    private var failures = 0
    private val work = PageWork(
        { launch(work = it) },
        { failed, kept -> write(failed, kept) },
        { launch(twiceIsSafe = true, work = it) },
    )
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }
    private val verses = ListedVerses(
        studying,
        look,
        fonts,
        work,
        ListTold({ setState { copy(form = it) } }, { setState { copy(shown = shown + it) } }, ::fail),
    )

    init {
        read()
    }

    override fun handle(intent: AlikeIntent) = when (intent) {
        AlikeIntent.Back -> sendEffect(AlikeEffect.Back)
        AlikeIntent.Retry -> {
            fonts.forget()
            read()
        }
        is AlikeIntent.Near -> verses.near(intent.index)
        is AlikeIntent.Open -> sendEffect(AlikeEffect.Navigate(StudyWordKey(intent.run.code)))
    }

    private fun read() {
        reading?.cancel()
        setState { copy(runs = ScreenState.Loading, shown = emptyMap(), problem = null) }
        verses.followTheForm()
        reading = launch(twiceIsSafe = true) {
            when (val read = studying.sharedRuns()) {
                is AppResult.Success -> {
                    val first = verses.begin(read.value.map { AyahHit(it.word.at.key, listOf(it.word.at)) })
                        ?: return@launch
                    failures = 0
                    setState { copy(runs = ScreenState.Content(read.value), shown = first) }
                }
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun fail(error: AppError) {
        fail(ScreenState.fromError(error), Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(runs = state, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
