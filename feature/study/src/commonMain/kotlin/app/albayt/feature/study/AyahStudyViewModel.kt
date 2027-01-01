package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * One ayah studied (design v10 Q8; docs/specs/screens/study.md): its words with their roots, the ayahs around it, and
 * the three things done with it: a note, a bookmark, a place in a study. The arrows go to the ayah before and after
 * on this same page, past a surah's end, so that one press on Back returns to where the study was opened from.
 *
 * Nothing is counted but a page that cannot be read: the tracking plan has no name for this page yet, and which ayah
 * is studied is never counted.
 */
class AyahStudyViewModel(
    opened: AyahKey,
    private val studying: Studying,
    private val actions: AyahActions,
    look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<AyahStudyUiState, AyahStudyIntent, AyahStudyEffect>(AyahStudyUiState()) {

    private var key = opened
    private var reading: Job? = null
    private var aroundJob: Job? = null
    private var savedJob: Job? = null
    private var failures = 0

    private val work = PageWork({ launch(work = it) }, { failed, kept -> write(failed, kept) })
    private val keeper = StudyKeeper(studying, actions, work)
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }

    init {
        launch { keeper.pick.collect { setState { copy(pick = it) } } }
        read()
    }

    override fun handle(intent: AyahStudyIntent) {
        when (intent) {
            AyahStudyIntent.Back -> sendEffect(AyahStudyEffect.Back)
            AyahStudyIntent.Retry -> {
                fonts.forget()
                setState { copy(ayah = ScreenState.Loading, problem = null) }
                read()
            }
            is AyahStudyIntent.Turn -> {
                key = intent.to
                read()
            }
            AyahStudyIntent.Around -> {
                setState { copy(around = nextAround(around)) }
                readAround()
            }
            is AyahStudyIntent.OpenWord -> sendEffect(AyahStudyEffect.Navigate(StudyWordKey(intent.word.code)))
            AyahStudyIntent.OpenNote -> sendEffect(AyahStudyEffect.Navigate(NoteKey(key.surah, key.ayah, key.ayah)))
            AyahStudyIntent.Bookmark -> write { actions.toggleSaved(key) }
            AyahStudyIntent.ToStudy -> keeper.open(ToKeep.Verse(key))
            is AyahStudyIntent.Picked -> keeper.picked(intent.picked)
        }
    }

    /** Reads the ayah in hand. The one before it stays on the page until this one is ready whole. */
    private fun read() {
        val asked = key
        reading?.cancel()
        aroundJob?.cancel()
        savedJob?.cancel()
        reading = launch(twiceIsSafe = true) {
            when (val read = studying.ayah(asked)) {
                is AppResult.Success -> {
                    val context = if (currentState.around > 0) contextOf(asked) else null
                    fonts.follow(listOf(read.value.verse))
                    failures = 0
                    setState { copy(ayah = ScreenState.Content(read.value), context = context, problem = null) }
                }
                is AppResult.Failure -> {
                    fail(ScreenState.fromError(read.error), Problem.of(read.error, again = failures > 0))
                    analytics.problem(read.error, ProblemPart.QuranData)
                }
            }
        }
        savedJob = launch { actions.saved(asked).collect { setState { copy(saved = it) } } }
    }

    /** The ayahs around are read once for an ayah, when «السياق» is first pressed on it. */
    private fun readAround() {
        if (currentState.around == 0 || currentState.context != null) return
        aroundJob?.cancel()
        aroundJob = launch(twiceIsSafe = true) {
            val context = contextOf(key)
            setState { copy(context = context) }
        }
    }

    private suspend fun contextOf(key: AyahKey) =
        (studying.around(key, MOST_AROUND) as? AppResult.Success)?.value?.also { fonts.follow(it.before + it.after) }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(ayah = state, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
