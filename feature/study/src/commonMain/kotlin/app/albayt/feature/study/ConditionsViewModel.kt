package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.StudySearching
import app.albayt.core.model.AddedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

/**
 * «بحث متقدم» (design v10 Q7, Q7b; docs/specs/screens/study.md): the conditions of one search, each changed by its own
 * row, and the count of what they find, which follows every change. It begins with the search of [opened]
 * (`StudySearch.code`), or an empty one.
 *
 * Nothing is counted but a page that cannot be read, and never what is searched for.
 */
class ConditionsViewModel(
    opened: String?,
    private val searching: StudySearching,
    private val ayahs: AyahByName,
    private val analytics: Analytics,
) : ScreenViewModel<ConditionsUiState, ConditionsIntent, ConditionsEffect>(
    ConditionsUiState(search = opened?.let(StudySearch::of) ?: StudySearch(SoughtWord(""))),
) {
    private var counting: Job? = null
    private var weighing: Job? = null
    private var naming: Job? = null
    private var failures = 0

    init {
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: ConditionsIntent) {
        when (intent) {
            ConditionsIntent.Back -> sendEffect(ConditionsEffect.Back)
            ConditionsIntent.Retry -> read()
            is ConditionsIntent.Type -> {
                change(intent.at, typed = true) { copy(text = intent.text) }
                // The open sheet of «دون كلمة» has its field in it, and its counts follow the field.
                if (currentState.sheet == ConditionSheet.Without) weigh(intent.at, typed = true)
            }
            is ConditionsIntent.Take -> change(intent.at) { copy(way = intent.way) }
            is ConditionsIntent.TakeDrawn -> {
                change(intent.at) { SoughtWord(intent.letters, WordWay.AsDrawn) }
                weigh(intent.at)
            }
            ConditionsIntent.AddWord -> search { copy(added = added + AddedWord(SoughtWord(""))) }
            is ConditionsIntent.RemoveWord ->
                search { copy(added = added.filterIndexed { i, _ -> i != intent.index }) }
            is ConditionsIntent.Tie -> {
                search { copy(added = added.changed(intent.index) { copy(tie = intent.tie) }) }
                close()
            }
            is ConditionsIntent.In -> {
                search { copy(area = intent.area) }
                close()
            }
            is ConditionsIntent.TurnSurah -> turnSurah(intent.number)
            is ConditionsIntent.TypeAyahs -> typeAyahs(intent.from, intent.to)
            ConditionsIntent.KeepAyahs -> keepAyahs()
            is ConditionsIntent.Stand -> {
                search { copy(standing = intent.standing) }
                close()
            }
            is ConditionsIntent.Sheet -> open(intent.sheet)
            ConditionsIntent.Show -> show()
            ConditionsIntent.Simple ->
                sendEffect(ConditionsEffect.Simple(currentState.search.tidy.first.text.ifEmpty { null }))
        }
    }

    private fun show() {
        val search = currentState.search.tidy
        if (!search.first.isBlank) sendEffect(ConditionsEffect.Navigate(StudyFoundKey(search.code)))
    }

    private fun read() {
        setState { copy(problem = null) }
        launch(twiceIsSafe = true) {
            when (val read = searching.surahs()) {
                is AppResult.Success -> setState { copy(surahs = read.value) }
                is AppResult.Failure -> return@launch fail(read.error)
            }
        }
        count()
    }

    private fun close() = setState { copy(sheet = null) }

    private fun List<AddedWord>.changed(index: Int, change: AddedWord.() -> AddedWord) =
        mapIndexed { i, word -> if (i == index) word.change() else word }

    private fun change(at: WordAt, typed: Boolean = false, change: SoughtWord.() -> SoughtWord) = search(typed) {
        when (at) {
            WordAt.First -> copy(first = first.change())
            is WordAt.Added -> copy(added = added.changed(at.index) { copy(word = word.change()) })
            WordAt.Without -> copy(without = (without ?: SoughtWord("")).change())
        }
    }

    /** Every change of the search goes through here, and is counted. */
    private fun search(typed: Boolean = false, change: StudySearch.() -> StudySearch) {
        setState { copy(search = search.change()) }
        count(typed)
    }

    /** Counts what the search finds now. The last count stays in sight for the moment the next one takes. */
    private fun count(typed: Boolean = false) {
        counting?.cancel()
        if (currentState.search.first.isBlank) {
            setState { copy(found = null) }
            return
        }
        counting = launch(twiceIsSafe = true) {
            if (typed) delay(TYPING_PAUSE)
            when (val read = searching.find(currentState.search)) {
                is AppResult.Success -> {
                    failures = 0
                    setState { copy(found = read.value.ayahs.size) }
                }
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun open(sheet: ConditionSheet?) {
        setState { copy(sheet = sheet) }
        when (sheet) {
            is ConditionSheet.Ways -> weigh(sheet.at)
            ConditionSheet.Without -> weigh(WordAt.Without)
            ConditionSheet.Ayahs -> setState { copy(ayahs = TypedAyahs()) }
            else -> weighing?.cancel()
        }
    }

    /** Counts what each way of taking the word at [at] finds. */
    private fun weigh(at: WordAt, typed: Boolean = false) {
        weighing?.cancel()
        if (!typed) setState { copy(ways = null) }
        weighing = launch(twiceIsSafe = true) {
            if (typed) delay(TYPING_PAUSE)
            when (val read = searching.ways(currentState.word(at).text)) {
                is AppResult.Success -> setState { copy(ways = read.value) }
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun turnSurah(number: Int) = search {
        val now = (area as? SearchArea.Surahs)?.numbers.orEmpty()
        val next = if (number in now) now - number else now + number
        copy(area = if (next.isEmpty()) SearchArea.WholeQuran else SearchArea.Surahs(next))
    }

    private fun typeAyahs(from: String, to: String) {
        setState { copy(ayahs = ayahs.copy(from = from, to = to)) }
        naming?.cancel()
        naming = launch(twiceIsSafe = true) {
            val first = named(from, inSurah = null)
            // A number by itself in the second field is an ayah of the first one's surah.
            val last = named(to, inSurah = first?.surah)
            setState { copy(ayahs = ayahs.copy(fromKey = first, toKey = last)) }
        }
    }

    private suspend fun named(text: String, inSurah: Int?): AyahKey? =
        if (text.isBlank()) null else (ayahs(text, inSurah) as? AppResult.Success)?.value

    /** «تمّ»: the two are taken in the Mushaf's order, whichever was typed first. */
    private fun keepAyahs() {
        val first = currentState.ayahs.fromKey ?: return
        val last = currentState.ayahs.toKey ?: return
        val (from, to) = listOf(first, last).sortedWith(compareBy({ it.surah }, { it.ayah }))
        handle(ConditionsIntent.In(SearchArea.Ayahs(from, to)))
    }

    private fun fail(error: AppError) {
        fail(Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(problem: Problem) {
        setState { copy(problem = problem, sheet = null, found = null) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }

    private companion object {
        /** How long a pause in typing is, in milliseconds, before what is typed is counted. */
        const val TYPING_PAUSE = 150L
    }
}
