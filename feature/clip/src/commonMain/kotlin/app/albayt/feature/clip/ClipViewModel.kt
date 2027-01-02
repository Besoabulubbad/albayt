package app.albayt.feature.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.Problem
import app.albayt.core.common.causeOf
import app.albayt.core.designsystem.clip.ClipStage
import app.albayt.core.domain.ClipContent
import app.albayt.core.domain.Clips
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.VerseFonts
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipRun
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.dataOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * «مقطع فيديو» (design v10 V2 to V6; docs/specs/screens/clip.md): a clip of a run of ayahs, set up, seen and heard,
 * made, and then sent or saved.
 *
 * - **What is heard is the recitation on the phone.** Where it is not there, the press that needs it asks first (V6),
 *   and is done once it has come.
 * - **One sound** (ADR 0038): a clip that plays stops what else played, and another sound stops it.
 * - **Away from the front** nothing of it is heard, and the making waits.
 */
class ClipViewModel(
    run: ClipRun,
    private val clips: Clips,
    private val verseFonts: VerseFonts,
    private val mushafFonts: MushafFonts,
    private val network: NetworkInfo,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<ClipUiState, ClipIntent, ClipEffect>(ClipUiState(run, saves = clips.saves)) {
    private val front = MutableStateFlow(true)
    private val followed = mutableSetOf<Int>()
    private var reading: Job? = null
    private var fetching: Job? = null
    private var making: Job? = null
    private var closing: Job? = null
    private var failures = 0

    /** What was pressed while the recitation was not on the phone: done once it is. */
    private var waiting: (() -> Unit)? = null

    /** The pictures of the clip that is being made, for «أعد المحاولة». */
    private var pictures: (() -> ClipFrames)? = null

    init {
        read()
        launch { clips.playing.collect(::heard) }
    }

    /** How far into the clip its sound is, for what draws it. */
    fun positionMs(): Long = clips.positionMs()

    override fun handle(intent: ClipIntent) {
        when (intent) {
            ClipIntent.Back -> back()
            ClipIntent.Retry -> read()
            is ClipIntent.Front -> front(intent.here)
            ClipIntent.PressPicture -> pressPicture()
            is ClipIntent.Choose -> choose(intent)
            is ClipIntent.Open -> setState { copy(sheet = intent.sheet) }
            ClipIntent.CloseSheet -> closeSheet()
            ClipIntent.Fetch -> fetch(asked = false)
            ClipIntent.FetchAnyway -> fetch(asked = true)
            is ClipIntent.Make -> whenHere { make(intent.pictures) }
            ClipIntent.Stop -> stop()
            is ClipIntent.OfFilm -> ofFilm(intent)
        }
    }

    private fun ofFilm(intent: ClipIntent.OfFilm) = when (intent) {
        ClipIntent.FilmEnded -> filmStops()
        ClipIntent.Share -> currentState.film?.let { clips.share(it.clip) } ?: Unit
        ClipIntent.Save -> save()
    }

    /** Back from a clip that is made, or being made, returns to its setting, with every choice kept. */
    private fun back() = when {
        currentState.making != null -> stop()
        currentState.film != null -> {
            filmStops()
            setState { copy(film = null) }
        }
        else -> sendEffect(ClipEffect.Back)
    }

    private fun read() {
        reading?.cancel()
        reading = launch(twiceIsSafe = true) {
            val run = currentState.run
            when (val read = clips.content(run)) {
                is AppResult.Success -> {
                    setState { copy(content = ScreenState.Content(read.value)) }
                    follow(read.value)
                }
                is AppResult.Failure -> setState { copy(content = ScreenState.fromError(read.error)) }
            }
        }
    }

    /** The font of each page the clip has, now and when its own arrives. */
    private fun follow(content: ClipContent) = content.pages.map { it.number }.filter(followed::add).forEach { page ->
        launch { verseFonts.font(page).collect { font -> setState { copy(fonts = fonts + (page to font)) } } }
    }

    private fun front(here: Boolean) {
        front.value = here
        setState { copy(making = making?.copy(waits = !here)) }
        if (!here) {
            silence()
            filmStops()
        }
    }

    private fun choose(choice: ClipIntent.Choose) {
        if (choice is ClipIntent.Run) return choose(choice)
        setState {
            copy(
                choice = when (choice) {
                    is ClipIntent.Design -> this.choice.copy(design = choice.design)
                    is ClipIntent.Shape -> this.choice.copy(shape = choice.shape)
                    is ClipIntent.Follow -> this.choice.copy(follow = choice.follow)
                    is ClipIntent.Named -> this.choice.copy(named = choice.on)
                    is ClipIntent.Run -> this.choice
                },
                // One of a few was chosen: its sheet has done what it was opened for.
                sheet = null,
            )
        }
    }

    private fun choose(run: ClipIntent.Run) {
        val most = currentState.content.dataOrNull?.surah?.ayahCount ?: return
        if (run.from !in 1..run.to || run.to > most) return
        silence()
        setState { copy(run = this.run.copy(from = run.from, to = run.to), playback = Playback.Still()) }
        read()
    }

    // ---- What is heard while it is set up

    private fun pressPicture() {
        val film = currentState.film
        when {
            film != null -> if (film.playing) filmStops() else playFilm()
            currentState.playback is Playback.Still -> whenHere(::play)
            else -> silence()
        }
    }

    private fun play() {
        val length = currentState.settled?.score?.lengthMs ?: return
        val from = (currentState.playback as? Playback.Still)?.atMs?.takeIf { it < length } ?: 0
        launch {
            val played = clips.play(currentState.run, from)
            if (played is AppResult.Failure) failed(causeOf(played.error))
        }
    }

    private fun heard(playing: Boolean) {
        val length = currentState.settled?.score?.lengthMs
        when {
            playing -> {
                closing?.cancel()
                setState { copy(playback = Playback.Playing) }
            }
            currentState.playback != Playback.Playing -> Unit
            length != null && clips.positionMs() >= length - NEAR_END -> ended()
            else -> setState { copy(playback = Playback.Still(clips.positionMs())) }
        }
    }

    /** The sound is over: «الخاتمة» is shown for its two seconds, and the picture stands again. */
    private fun ended() {
        clips.pause()
        if (!currentState.choice.named) return setState { copy(playback = Playback.Still()) }
        setState { copy(playback = Playback.Closing) }
        closing = launch {
            delay(ClipStage.closingMs(named = true))
            setState { if (playback == Playback.Closing) copy(playback = Playback.Still()) else this }
        }
    }

    private fun silence() {
        closing?.cancel()
        if (currentState.playback == Playback.Closing) setState { copy(playback = Playback.Still()) }
        if (currentState.playback == Playback.Playing) clips.pause()
    }

    // ---- The recitation, brought to the phone

    /** Does [what] at once where the recitation is on the phone; where it is not, asks for it first. */
    private fun whenHere(what: () -> Unit) {
        val content = currentState.settled ?: return
        if (currentState.tooLong) return
        launch {
            if (clips.here(content.run)) {
                what()
            } else {
                waiting = what
                setState { copy(sheet = ClipSheet.Fetch(content.bytes)) }
            }
        }
    }

    private fun fetch(asked: Boolean) {
        val content = currentState.settled ?: return
        if (fetching?.isActive == true) return
        fetching = launch {
            if (!asked && network.metered() && mushafFonts.mobileData() == MobileData.WifiOnly) {
                setState { copy(sheet = ClipSheet.Network(content.bytes)) }
                return@launch
            }
            setState { copy(sheet = ClipSheet.Fetch(content.bytes, percent = 0)) }
            when (val fetched = clips.fetch(content.run, ::came)) {
                is AppResult.Success -> {
                    setState { copy(sheet = null) }
                    waiting?.invoke()
                    waiting = null
                }
                is AppResult.Failure -> {
                    val problem = problem(fetched.error)
                    setState { copy(sheet = ClipSheet.Fetch(content.bytes, problem = problem)) }
                }
            }
        }
    }

    private fun came(part: Float) = setState {
        val fetch = sheet as? ClipSheet.Fetch
        if (fetch?.percent == null) this else copy(sheet = fetch.copy(percent = (part * WHOLE).toInt()))
    }

    private fun closeSheet() {
        fetching?.cancel()
        waiting = null
        setState { copy(sheet = null) }
    }

    // ---- The film

    private fun make(from: () -> ClipFrames) {
        silence()
        pictures = from
        making?.cancel()
        setState { copy(making = Making(waits = !front.value)) }
        making = launch {
            val frames = withContext(dispatchers.default) { from() }
            when (val made = clips.make(currentState.run, frames, front, ::done)) {
                is AppResult.Success -> {
                    failures = 0
                    setState { copy(making = null, film = Film(made.value)) }
                }
                is AppResult.Failure -> notMade(problem(made.error))
            }
        }
    }

    private fun done(part: Float) = setState {
        val percent = (part * WHOLE).toInt()
        // Thirty pictures go by in a second, and the line changes with the hundredth part.
        if (making == null || making.percent == percent) this else copy(making = making.copy(percent = percent))
    }

    private fun notMade(problem: Problem) = setState { copy(making = Making(problem = problem)) }

    private fun stop() {
        making?.cancel()
        setState { copy(making = null) }
    }

    private fun playFilm() {
        launch {
            clips.beginFilm(::filmStops)
            setState { copy(film = film?.copy(playing = true)) }
        }
    }

    private fun filmStops() {
        if (currentState.film?.playing != true) return
        setState { copy(film = film?.copy(playing = false)) }
        clips.endFilm()
    }

    private fun save() {
        val film = currentState.film?.takeIf { !it.saving } ?: return
        setState { copy(film = film.copy(saving = true, said = null)) }
        write(onFailed = ::notSaved) {
            when (val saved = clips.save(film.clip)) {
                is AppResult.Success -> {
                    failures = 0
                    said(Saved.Done)
                }
                is AppResult.Failure -> said(Saved.Failed(problem(saved.error)))
            }
        }
    }

    private fun notSaved(cause: Cause) = said(Saved.Failed(Problem.of(cause, again = failures++ > 0)))

    private fun said(saved: Saved) = setState { copy(film = film?.copy(saving = false, said = saved)) }

    private fun problem(error: AppError) = Problem.of(causeOf(error), again = failures++ > 0)

    override fun failed(cause: Cause) {
        val problem = Problem.of(cause, again = failures++ > 0)
        val sheet = currentState.sheet
        when {
            currentState.making != null -> notMade(problem)
            sheet is ClipSheet.Fetch -> setState { copy(sheet = sheet.copy(percent = null, problem = problem)) }
            currentState.content is ScreenState.Loading -> setState {
                copy(
                    content = ScreenState.Error(AppError.Unexpected()),
                )
            }
            else -> super.failed(cause)
        }
    }

    override fun onCleared() {
        clips.leave()
        super.onCleared()
    }

    private companion object {
        const val WHOLE = 100

        /** The player ends a little before the last of the sound that was asked for, or a little after. */
        const val NEAR_END = 250
    }
}
