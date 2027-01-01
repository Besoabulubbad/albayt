package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ComparedSide
import app.albayt.core.domain.ComparedWord
import app.albayt.core.domain.StudySearching
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AddedWord
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

/**
 * «قارن كلمتين» (design v10 Q7e; docs/specs/screens/study.md): two words by their numbers, and the lists they part
 * the ayahs into, which follow what is typed. It begins with the words of [opened] (`StudySearch.code`), or with none.
 * Each list is a search of its own, shown as a search's result is ([FoundPart]).
 *
 * Nothing is counted but a page that cannot be read, and never what is compared.
 */
class CompareViewModel(
    opened: String?,
    private val searching: StudySearching,
    studying: Studying,
    actions: AyahActions,
    look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<CompareUiState, CompareIntent, CompareEffect>(
    opened?.let(StudySearch::of)?.let { CompareUiState(search = it) } ?: CompareUiState(),
) {
    private var comparing: Job? = null
    private var weighing: Job? = null
    private var failures = 0

    private val list = FoundPart(
        FoundSources(searching, studying, actions, look, analytics),
        PageWork(
            { launch(work = it) },
            { failed, kept -> write(failed, kept) },
            { launch(twiceIsSafe = true, work = it) },
        ),
        FoundPlace({ currentState.found }, { change -> setState { copy(found = found.change()) } }, ::send),
    )

    init {
        compare()
    }

    override fun handle(intent: CompareIntent) {
        when (intent) {
            CompareIntent.Back -> sendEffect(CompareEffect.Back)
            CompareIntent.Retry -> {
                setState { copy(problem = null) }
                compare()
            }
            is CompareIntent.TypeFirst -> words(intent.text, currentState.second.text, typed = true)
            is CompareIntent.TypeSecond -> words(currentState.first.text, intent.text, typed = true)
            is CompareIntent.Choose -> choose(intent.open)
            is CompareIntent.Take -> {
                val (first, second) = currentState.first.text to currentState.second.text
                setState { copy(search = pair(SoughtWord(first, intent.way), SoughtWord(second, intent.way))) }
                compare()
            }
            CompareIntent.OpenFirst -> currentState.compared?.first?.let(::open)
            CompareIntent.OpenSecond -> currentState.compared?.second?.let(::open)
            is CompareIntent.Show -> if (intent.side != currentState.side) show(intent.side)
            is CompareIntent.InList -> list.handle(intent.intent)
        }
    }

    /** What the open list sends is the page's own to do. */
    private fun send(effect: FoundEffect) = sendEffect(
        when (effect) {
            FoundEffect.Back -> CompareEffect.Back
            is FoundEffect.Navigate -> CompareEffect.Navigate(effect.key)
            is FoundEffect.Replace -> CompareEffect.Navigate(effect.key)
            FoundEffect.ToTop -> CompareEffect.ToList
        },
    )

    private fun pair(first: SoughtWord, second: SoughtWord) = StudySearch(first, added = listOf(AddedWord(second)))

    private fun words(first: String, second: String, typed: Boolean) {
        val way = currentState.first.way
        setState { copy(search = pair(SoughtWord(first, way), SoughtWord(second, way))) }
        compare(typed)
    }

    /** Counts the two words as they stand. The last numbers stay in sight for the moment the next ones take. */
    private fun compare(typed: Boolean = false) {
        comparing?.cancel()
        if (currentState.isMissing) {
            list.forget()
            setState { copy(compared = null, found = FoundUiState()) }
            return
        }
        comparing = launch(twiceIsSafe = true) {
            if (typed) delay(TYPING_PAUSE)
            when (val read = searching.compare(currentState.first, currentState.second)) {
                is AppResult.Success -> {
                    failures = 0
                    setState { copy(compared = read.value) }
                    show(currentState.side)
                }
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun show(side: ComparedSide) {
        setState { copy(side = side) }
        list.begin(side.of(currentState.first, currentState.second).tidy, alone = true)
        sendEffect(CompareEffect.ToList)
    }

    /** All the places of a word: its own page, or what the search of it finds where it gathers several. */
    private fun open(word: ComparedWord) {
        val key = word.gathers?.let { StudyWordKey(it.code) } ?: StudyFoundKey(StudySearch(word.sought).tidy.code)
        sendEffect(CompareEffect.Navigate(key))
    }

    private fun choose(open: Boolean) {
        weighing?.cancel()
        setState { copy(choosing = open, ways = null) }
        if (!open) return
        weighing = launch(twiceIsSafe = true) {
            val ways = listOf(currentState.first, currentState.second).map { word ->
                when (val read = searching.ways(word.text)) {
                    is AppResult.Success -> read.value
                    is AppResult.Failure -> return@launch fail(read.error)
                }
            }
            setState { copy(ways = ways) }
        }
    }

    private fun fail(error: AppError) {
        fail(Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(problem: Problem) {
        setState { copy(problem = problem, choosing = false) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }

    private companion object {
        /** How long a pause in typing is, in milliseconds, before what is typed is compared. */
        const val TYPING_PAUSE = 150L
    }
}
