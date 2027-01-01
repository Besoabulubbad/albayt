package app.albayt.feature.study

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.KeptOfAyah
import app.albayt.core.domain.StudyParts
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.AyahKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job

/**
 * One ayah studied (design v10 Q8, Q8b; docs/specs/screens/study.md): its words with their roots, the ayahs around
 * it and the three things done with it: a note, a bookmark, a place in a study. The arrows go to the ayah before
 * and after on this same page, past a surah's end, so that one press on Back returns to where the study was opened
 * from. The ayahs like it are its second part, and what the person wrote and kept about it the third; the part that is
 * open stays open as the arrows go on.
 *
 * Nothing is counted but a page that cannot be read: the tracking plan has no name for this page yet, and which ayah
 * is studied is never counted.
 */
@Suppress("LongParameterList") // one use case for each thing the page does
class AyahStudyViewModel(
    opened: StudyAyahKey,
    private val studying: Studying,
    private val actions: AyahActions,
    parts: StudyParts,
    private val kept: KeptOfAyah,
    private val clock: AppClock,
    look: VerseListLook,
    private val analytics: Analytics,
) : ScreenViewModel<AyahStudyUiState, AyahStudyIntent, AyahStudyEffect>(
    AyahStudyUiState(part = if (opened.alike) AyahPart.Alike else AyahPart.Words),
) {
    private var key = AyahKey(opened.surah, opened.ayah)
    private var reading: Job? = null
    private var aroundJob: Job? = null
    private var savedJob: Job? = null
    private var mineJob: Job? = null
    private var alikeJob: Job? = null
    private var failures = 0

    private val work = PageWork(
        { launch(work = it) },
        { failed, kept -> write(failed, kept) },
        { launch(twiceIsSafe = true, work = it) },
    )
    private val keeper = StudyKeeper(studying, actions, work, parts)
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }
    private val verses = ListedVerses(
        studying,
        look,
        fonts,
        work,
        ListTold({ setState { copy(form = it) } }, { setState { copy(shown = shown + it) } }, ::fail),
    )

    init {
        launch { keeper.pick.collect { setState { copy(pick = it) } } }
        read()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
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
            is AyahStudyIntent.Part -> {
                setState { copy(part = intent.part) }
                readAlike()
            }
            is AyahStudyIntent.Near -> verses.near(intent.index)
            is AyahStudyIntent.OpenAlike -> sendEffect(
                AyahStudyEffect.Navigate(StudyAyahKey(intent.key.surah, intent.key.ayah, alike = true)),
            )
            AyahStudyIntent.Around -> {
                setState { copy(around = nextAround(around)) }
                readAround()
            }
            is AyahStudyIntent.OpenWord -> sendEffect(AyahStudyEffect.Navigate(StudyWordKey(intent.word.code)))
            AyahStudyIntent.OpenNote -> sendEffect(AyahStudyEffect.Navigate(NoteKey(key.surah, key.ayah, key.ayah)))
            is AyahStudyIntent.OpenStudy -> sendEffect(AyahStudyEffect.Navigate(CollectionKey(intent.id)))
            is AyahStudyIntent.OpenFinding ->
                sendEffect(AyahStudyEffect.Navigate(FindingKey(intent.studyId, intent.id)))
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
        mineJob?.cancel()
        alikeJob?.cancel()
        reading = launch(twiceIsSafe = true) {
            when (val read = studying.ayah(asked)) {
                is AppResult.Success -> {
                    val context = if (currentState.around > 0) contextOf(asked) else null
                    fonts.follow(listOf(read.value.verse))
                    val listed = if (currentState.part == AyahPart.Alike) alikeOf(asked) ?: return@launch else null
                    failures = 0
                    setState {
                        copy(
                            ayah = ScreenState.Content(read.value),
                            context = context,
                            alike = listed?.first,
                            shown = listed?.second.orEmpty(),
                            problem = null,
                        )
                    }
                    // The part was turned to while the ayah was read.
                    readAlike()
                }
                is AppResult.Failure -> fail(read.error)
            }
        }
        savedJob = launch { actions.saved(asked).collect { setState { copy(saved = it) } } }
        mineJob = launch {
            kept.of(asked).collect { all ->
                val days = all.findings.associate { it.id to KeptDay.of(it.changedAt, clock.now(), clock.timeZone) }
                setState { copy(mine = AyahMine(all, days)) }
            }
        }
    }

    /** The ayahs like this one are read once for an ayah, when their part is open. */
    private fun readAlike() {
        if (currentState.part != AyahPart.Alike || currentState.alike != null) return
        // While an ayah is being read, its part is read with it or right after it.
        if (currentState.ayah !is ScreenState.Content) return
        alikeJob?.cancel()
        alikeJob = launch(twiceIsSafe = true) {
            val (alike, first) = alikeOf(key) ?: return@launch
            setState { copy(alike = alike, shown = first) }
        }
    }

    /** The ayahs like [key] with those that fill the screen; null where they could not be read, which is then said. */
    private suspend fun alikeOf(key: AyahKey): Pair<AyahAlike, Map<Int, FoundAyah>>? {
        verses.followTheForm()
        val like = when (val read = studying.ayahsLike(key)) {
            is AppResult.Success -> read.value
            is AppResult.Failure -> return null.also { fail(read.error) }
        }
        val card = when (val read = studying.drawn(listOf(AyahHit(key, like.shared)))) {
            is AppResult.Success -> read.value.single()
            is AppResult.Failure -> return null.also { fail(read.error) }
        }
        return verses.begin(like.ayahs.map { AyahHit(it.key, it.shared) })?.let { AyahAlike(card, like.ayahs) to it }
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

    private fun fail(error: AppError) {
        fail(ScreenState.fromError(error), Problem.of(error, again = failures > 0))
        analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(ayah = state, problem = problem) }
        failures++
    }

    override fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        analytics.problem(cause, ProblemPart.QuranData)
    }
}
