package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.StudiedWord
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job

/**
 * One word studied (design v10 C1, C1b, C2; docs/specs/screens/study.md): every place of a form, each ayah whole with
 * the word lit, the ways the Mushaf writes it, and its root form by form. The counts are the whole word's from the
 * first moment; the ayahs are read in steps of [STEP] as the list comes to them.
 *
 * [code] is the word as a page's key and a study keep it. Nothing is counted but a page that cannot be read, and
 * never which word.
 */
class WordStudyViewModel(
    private val code: String,
    private val studying: Studying,
    actions: AyahActions,
    private val look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<WordStudyUiState, WordStudyIntent, WordStudyEffect>(WordStudyUiState()) {

    private var reading: Job? = null
    private var following: Job? = null
    private var failures = 0

    /** The steps of the list that are read, or being read. */
    private val steps = mutableMapOf<Int, Job>()

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    private val work = PageWork({ launch(work = it) }, { failed, kept -> write(failed, kept) })
    private val keeper = StudyKeeper(studying, actions, work)
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }

    init {
        launch { keeper.pick.collect { setState { copy(pick = it) } } }
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: WordStudyIntent) {
        when (intent) {
            WordStudyIntent.Back -> sendEffect(WordStudyEffect.Back)
            WordStudyIntent.Retry -> {
                fonts.forget()
                read()
            }
            is WordStudyIntent.Show -> setState { copy(part = intent.part) }
            is WordStudyIntent.Part -> setState { copy(wholeRoot = intent.wholeRoot) }
            is WordStudyIntent.Near -> near(intent.index)
            is WordStudyIntent.OpenAyah ->
                sendEffect(WordStudyEffect.Navigate(MushafKey(verseKey = intent.key.toString())))
            is WordStudyIntent.Surahs -> setState { copy(surahs = intent.open) }
            is WordStudyIntent.ToSurah -> toSurah(intent.number)
            is WordStudyIntent.OpenWord -> sendEffect(WordStudyEffect.Navigate(StudyWordKey(intent.word.code)))
            WordStudyIntent.Walk -> inHand()?.let { sendEffect(WordStudyEffect.Navigate(StudyWalkKey(it.code))) }
            WordStudyIntent.ToStudy -> inHand()?.let { keeper.open(ToKeep.Word(it)) }
            is WordStudyIntent.Picked -> keeper.picked(intent.picked)
        }
    }

    /** What the foot's two buttons are about: the form, or the whole root while that is what the page shows. */
    private fun inHand(): StudyWord? {
        val studied = currentState.word.dataOrNull ?: return null
        val root = studied.root?.root?.takeIf { currentState.wholeRoot }
        return if (root != null) StudyWord.Root(root) else studied.word
    }

    private fun read() {
        reading?.cancel()
        steps.values.forEach(Job::cancel)
        steps.clear()
        setState { copy(word = ScreenState.Loading, shown = emptyMap(), problem = null) }
        followTheForm()
        reading = launch(twiceIsSafe = true) {
            val word = StudyWord.of(code)
            val read = if (word == null) AppResult.Failure(AppError.NotFound(code)) else studying.word(word)
            when (read) {
                is AppResult.Success -> show(read.value)
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun followTheForm() {
        if (following?.isActive == true) return
        following = launch(twiceIsSafe = true) {
            look.form.collect { form ->
                // The fonts first, so the ayahs change their form once.
                if (form == TextForm.Printed) fonts.follow(currentState.shown.values.toList())
                setState { copy(form = form) }
                formRead.complete(Unit)
            }
        }
    }

    /** The page with its counts and the ayahs that fill the screen, together; a root alone has only its forms. */
    private suspend fun show(studied: StudiedWord) {
        if (studied.places.places.isEmpty()) {
            setState { copy(word = ScreenState.Empty) }
            return
        }
        formRead.await()
        val rootAlone = studied.word is StudyWord.Root
        val first = if (rootAlone) emptyMap() else ayahs(studied, 0 until SCREENFUL) ?: return
        failures = 0
        setState {
            copy(
                word = ScreenState.Content(studied),
                wholeRoot = wholeRoot || rootAlone,
                shown = first,
                problem = null,
            )
        }
    }

    /** The ayahs at [range] of the list, ready to draw; null where they could not be read, which the page then says. */
    private suspend fun ayahs(studied: StudiedWord, range: IntRange): Map<Int, FoundAyah>? {
        val all = studied.places.ayahs
        val wanted = range.filter { it in all.indices }
        return when (val read = studying.drawn(wanted.map { AyahHit(all[it].first, all[it].second) })) {
            is AppResult.Success -> {
                if (currentState.form == TextForm.Printed) fonts.follow(read.value)
                wanted.zip(read.value).toMap()
            }
            is AppResult.Failure -> {
                fail(read.error)
                null
            }
        }
    }

    /** Reads the step the ayah at [index] is in, and the ones on both sides of it, each once. */
    private fun near(index: Int) {
        val at = index / STEP
        for (step in listOf(at, at + 1, at - 1)) if (step >= 0) step(step)
    }

    private fun step(step: Int): Job? {
        val studied = currentState.word.dataOrNull ?: return null
        val start = step * STEP
        if (start > studied.places.ayahs.lastIndex) return null
        return steps.getOrPut(step) {
            launch(twiceIsSafe = true) {
                ayahs(studied, start until start + STEP)?.let { setState { copy(shown = shown + it) } }
            }
        }
    }

    /** The list goes to the first ayah of a surah once it is read, so that it lands on the ayah and not on its room. */
    private fun toSurah(number: Int) {
        setState { copy(surahs = false) }
        val index = currentState.word.dataOrNull?.places?.ayahs?.indexOfFirst { it.first.surah == number } ?: return
        if (index < 0) return
        launch {
            near(index)
            step(index / STEP)?.join()
            sendEffect(WordStudyEffect.GoTo(index))
        }
    }

    private fun fail(error: AppError) {
        fail(ScreenState.fromError(error), Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(word = state, surahs = false, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }

    companion object {
        /** How many ayahs are read at a time, and how many of the first fill a screen. */
        const val STEP = 20
        const val SCREENFUL = 6
    }
}
