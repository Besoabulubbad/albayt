package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.AyahContext
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.Notes
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine

/**
 * «موضعًا موضعًا» (design v10 C5; docs/specs/screens/study.md): a word's places one at a time, each in its context.
 *
 * Opened from a study, the walk begins where that study stopped; one that reached its end begins again at the first
 * place. Each step is kept at once as the place the study stopped at ([Studying.stopAt]), so closing the page or the
 * app loses nothing. Opening the page keeps nothing: looking at a finished walk does not undo it. Opened from a
 * word's own page, it begins at the first place and remembers none.
 */
@Suppress("LongParameterList") // one use case for each thing the page does
class WalkViewModel(
    private val key: StudyWalkKey,
    private val studying: Studying,
    private val actions: AyahActions,
    private val notes: Notes,
    parts: StudyParts,
    look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<WalkUiState, WalkIntent, WalkEffect>(WalkUiState(word = StudyWord.of(key.word))) {

    private var places: WordPlaces? = null

    /** The place asked for, from 1: the one in hand, or the one being read. */
    private var at = 0
    private var reading: Job? = null
    private var kept: List<Job> = emptyList()
    private var failures = 0

    private val work = PageWork({ launch(work = it) }, { failed, kept -> write(failed, kept) })
    private val keeper = StudyKeeper(studying, actions, work, parts)
    private val sections = key.studyId?.let { WalkSections(it, studying, parts, work) }
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }

    init {
        launch { keeper.pick.collect { setState { copy(pick = it) } } }
        if (sections != null) {
            launch { sections.study.collect { setState { copy(study = it) } } }
            sections.follow()
        }
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    override fun handle(intent: WalkIntent) {
        when (intent) {
            WalkIntent.Back -> sendEffect(WalkEffect.Back)
            WalkIntent.Retry -> {
                fonts.forget()
                setState { copy(place = ScreenState.Loading, problem = null) }
                read()
            }
            WalkIntent.Earlier -> step(by = -1)
            WalkIntent.Later -> step(by = 1)
            WalkIntent.Around -> setState { copy(around = nextAround(around)) }
            WalkIntent.OpenNote ->
                ayah()?.let { sendEffect(WalkEffect.Navigate(NoteKey(it.surah, it.ayah, it.ayah))) }
            WalkIntent.ToStudy -> ayah()?.let { keeper.open(ToKeep.Verse(it)) }
            is WalkIntent.Picked -> keeper.picked(intent.picked)
            is WalkIntent.Section -> ayah()?.let { sections?.pressed(intent.pressed, it) }
            is WalkIntent.Naming -> sections?.naming(intent.did)
            is WalkIntent.Menu -> setState { copy(menu = intent.open) }
            WalkIntent.AllPlaces -> {
                // A search's places are all on the page of what it found.
                val search = (currentState.word as? StudyWord.Search)?.search
                leave(if (search != null) StudyFoundKey(search.code) else StudyWordKey(key.word))
            }
            WalkIntent.OpenMushaf -> ayah()?.let { leave(MushafKey(verseKey = it.toString())) }
        }
    }

    private fun leave(to: AppNavKey) {
        setState { copy(menu = false) }
        sendEffect(WalkEffect.Navigate(to))
    }

    private fun ayah(): AyahKey? = currentState.place.dataOrNull?.verse?.ayah?.key

    /** Reads the word's places once, then the place in hand. */
    private fun read() {
        reading?.cancel()
        reading = launch(twiceIsSafe = true) {
            val word = currentState.word ?: return@launch fail(AppError.NotFound(key.word))
            val all = places ?: when (val read = studying.word(word)) {
                is AppResult.Success -> read.value.places.also { places = it }
                is AppResult.Failure -> return@launch fail(read.error)
            }
            if (all.places.isEmpty()) return@launch setState { copy(place = ScreenState.Empty) }
            if (at == 0) at = key.studyId?.let { studying.goesOnAt(it, all) } ?: 1
            show(all)
        }
    }

    private fun step(by: Int) {
        val all = places ?: return
        val to = at + by
        if (to !in 1..all.places.size || currentState.place !is ScreenState.Content) return
        at = to
        reading?.cancel()
        reading = launch(twiceIsSafe = true) { show(all) }
        val studyId = key.studyId ?: return
        // A step that could not be kept is said over the page, and the walk goes on.
        write(onFailed = { Problems.unanswered(it) }) { studying.stopAt(studyId, all.word, all.places[to - 1]) }
    }

    /** Shows the place [at], whole with its context and its fonts: the one before it stays until it is ready. */
    private suspend fun show(all: WordPlaces) {
        val number = at
        val place = all.places[number - 1]
        val verse = when (val read = studying.drawn(listOf(AyahHit(place.key, all.lit(place))))) {
            is AppResult.Success -> read.value.single()
            is AppResult.Failure -> return fail(read.error)
        }
        // An ayah with no context to read is still the place.
        val context = (studying.around(place.key, MOST_AROUND) as? AppResult.Success)?.value
            ?: AyahContext(emptyList(), emptyList())
        fonts.follow(context.before + verse + context.after)
        failures = 0
        setState {
            val same = this.place.dataOrNull?.verse?.ayah?.key == place.key
            copy(
                place = ScreenState.Content(WalkPlace(number, verse, context)),
                places = all.places.size,
                // What is kept about another ayah is not said of this one while its own is read.
                note = note.takeIf { same },
                studies = if (same) studies else emptyList(),
                problem = null,
            )
        }
        followKept(place.key)
    }

    /** The ayah's note and the studies that hold it, live. */
    private fun followKept(ayah: AyahKey) {
        kept.forEach(Job::cancel)
        kept = listOf(
            launch {
                notes.firstLine(NotePlace(ayah.surah, ayah.ayah, ayah.ayah)).collect { setState { copy(note = it) } }
            },
            launch {
                combine(studying.studies(), actions.holding(listOf(ayah))) { all, holding ->
                    all.filter { it.id in holding }.mapNotNull { it.name }
                }.collect { setState { copy(studies = it) } }
            },
        )
    }

    private fun fail(error: AppError) {
        fail(ScreenState.fromError(error), Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(place = state, menu = false, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
