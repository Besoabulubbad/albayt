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
import app.albayt.core.domain.SearchedAyah
import app.albayt.core.domain.SearchedAyahs
import app.albayt.core.domain.StudySearching
import app.albayt.core.domain.Studying
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine

/** What a result is read from. */
internal class FoundSources(
    val searching: StudySearching,
    val studying: Studying,
    val actions: AyahActions,
    val look: VerseListLook,
    val analytics: Analytics,
)

/** Where a result stands in its page: what the page holds of it ([now]), how that changes, and what it sends. */
internal class FoundPlace(
    val now: () -> FoundUiState,
    val change: (FoundUiState.() -> FoundUiState) -> Unit,
    val send: (FoundEffect) -> Unit,
)

/**
 * The result of a search as it is looked at in four ways, kept in a study, and walked place by place (design v10 Q7c):
 * the whole of a result's own page, and each list of «قارن كلمتين» (Q7e). The counts are the whole result's from the
 * first moment; the ayahs are read as the list comes to them.
 */
internal class FoundPart(
    private val from: FoundSources,
    private val work: PageWork,
    private val place: FoundPlace,
) {
    private val searching = from.searching
    private val studying = from.studying
    private val look = from.look

    /** A part of the result with the ayahs its heading opens. */
    private class Part(val name: PartName, val count: Int, val verses: List<FoundLine.Verse>)

    private var found = SearchedAyahs(emptyList(), emptyList())
    private var groups: FoundGroups? = null
    private var parts: List<Part> = emptyList()
    private val open = mutableSetOf<PartName>()

    /** The ayahs that are read, or being read. */
    private val asked = HashSet<AyahHit>()
    private var reading: Job? = null
    private var turning: Job? = null
    private var following: Job? = null
    private var keptJob: Job? = null
    private var alone = false
    private var failures = 0

    /** The form the person chose, once it is read: the ayahs wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    private val keeper = StudyKeeper(studying, from.actions, work)
    private val fonts = PageFonts(look, work) { page, font -> setState { copy(fonts = fonts + (page to font)) } }

    init {
        work.read { keeper.pick.collect { setState { copy(pick = it) } } }
    }

    private val currentState: FoundUiState get() = place.now()

    private fun setState(change: FoundUiState.() -> FoundUiState) = place.change(change)

    /**
     * Shows what [search] finds, from its beginning. Where it finds nothing, the nearest searches that do are offered
     * ([FoundUiState.looser]), unless [alone]: a list beside others is empty and no more.
     */
    fun begin(search: StudySearch, alone: Boolean = false) {
        this.alone = alone
        forget()
        setState { copy(search = search, keptIn = emptyList()) }
        followKept(search)
        read()
    }

    /** There is no search to show any more. */
    fun forget() {
        listOf(reading, turning, keptJob).forEach { it?.cancel() }
        found = SearchedAyahs(emptyList(), emptyList())
        groups = null
        parts = emptyList()
        open.clear()
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page can be asked: the list is the point
    fun handle(intent: FoundIntent) {
        when (intent) {
            FoundIntent.Back -> place.send(FoundEffect.Back)
            FoundIntent.Retry -> {
                fonts.forget()
                read()
            }
            FoundIntent.Conditions ->
                currentState.search?.let { place.send(FoundEffect.Replace(StudySearchKey(it.code))) }
            is FoundIntent.Look -> look(intent.look)
            is FoundIntent.Turn -> {
                if (!open.add(intent.name)) open.remove(intent.name)
                setState { copy(lines = lines()) }
            }
            is FoundIntent.Near -> near(intent.index)
            is FoundIntent.OpenAyah ->
                place.send(FoundEffect.Navigate(MushafKey(verseKey = intent.key.toString())))
            is FoundIntent.Take -> place.send(FoundEffect.Replace(StudyFoundKey(intent.looser.search.code)))
            FoundIntent.Walk -> kept()?.let { place.send(FoundEffect.Navigate(StudyWalkKey(it.code))) }
            is FoundIntent.Keep -> setState { copy(keeping = intent.asking) }
            FoundIntent.KeepSearch -> keep(kept()?.let(ToKeep::Word))
            FoundIntent.KeepAyahs -> keep(ToKeep.Verses(found.ayahs.map { it.hit.key }))
            is FoundIntent.Picked -> keeper.picked(intent.picked)
        }
    }

    /** The search as a study keeps it. */
    private fun kept(): StudyWord.Search? = currentState.search?.let(StudyWord::Search)

    private fun keep(what: ToKeep?) {
        setState { copy(keeping = false) }
        what?.let(keeper::open)
    }

    /** The studies that keep this search, by their names, live. */
    private fun followKept(search: StudySearch) {
        keptJob = work.read {
            combine(studying.studiesWith(StudyWord.Search(search)), studying.studies()) { holding, studies ->
                studies.filter { it.id in holding }.mapNotNull { it.name }
            }.collect { setState { copy(keptIn = it) } }
        }
    }

    private fun read() {
        reading?.cancel()
        asked.clear()
        setState { copy(counts = ScreenState.Loading, shown = emptyMap(), problem = null) }
        followTheForm()
        reading = work.readAgain {
            val search = currentState.search ?: return@readAgain
            val names = when (val read = searching.surahs()) {
                is AppResult.Success -> read.value.associate { it.number to it.name }
                is AppResult.Failure -> return@readAgain fail(read.error)
            }
            setState { copy(surahNames = names) }
            when (val read = searching.find(search)) {
                is AppResult.Success -> show(search, read.value)
                is AppResult.Failure -> fail(read.error)
            }
        }
    }

    private fun followTheForm() {
        if (following?.isActive == true) return
        following = work.readAgain {
            look.form.collect { form ->
                // The fonts first, so the ayahs change their form once.
                if (form == TextForm.Printed) fonts.follow(currentState.shown.values.toList())
                setState { copy(form = form) }
                formRead.complete(Unit)
            }
        }
    }

    /** The counts and the ayahs that fill the screen, together; or the searches near one that found nothing. */
    private suspend fun show(search: StudySearch, result: SearchedAyahs) {
        found = result
        if (result.ayahs.isEmpty()) {
            val looser = when (val read = if (alone) AppResult.Success(emptyList()) else searching.looser(search)) {
                is AppResult.Success -> read.value
                is AppResult.Failure -> return fail(read.error)
            }
            setState { copy(counts = ScreenState.Empty, looser = looser) }
            return
        }
        formRead.await()
        val lines = inOrder(result.ayahs)
        val first = ayahs(lines.take(SCREENFUL).map { it.hit }.filter(asked::add)) ?: return
        failures = 0
        setState {
            copy(
                counts = ScreenState.Content(
                    FoundCounts(
                        ayahs = result.ayahs.size,
                        places = result.places.size,
                        surahs = result.ayahs.distinctBy { it.hit.key.surah }.size,
                        dropped = result.dropped,
                    ),
                ),
                look = FoundLook.InOrder,
                lines = lines,
                shown = first,
                problem = null,
            )
        }
    }

    /** Every found ayah in the Mushaf's order, each with the ones shown with it on its own side of it. */
    private fun inOrder(ayahs: List<SearchedAyah>): List<FoundLine.Verse> = ayahs.flatMap { (hit, beside) ->
        val (before, after) = beside.partition { it.key.ayah < hit.key.ayah }
        before.map { FoundLine.Verse(it, Beside.Before) } + FoundLine.Verse(hit) +
            after.map { FoundLine.Verse(it, Beside.After) }
    }

    private fun look(look: FoundLook) {
        if (look == currentState.look) return
        turning?.cancel()
        turning = work.readAgain {
            open.clear()
            parts = when (look) {
                FoundLook.InOrder -> emptyList()
                FoundLook.BySurah -> found.ayahs.groupBy { it.hit.key.surah }.map { (surah, ayahs) ->
                    Part(PartName.Surah(surah), ayahs.size, inOrder(ayahs))
                }
                FoundLook.ByForm -> grouped()?.forms?.map { part(PartName.Form(it.words), it.places) }
                FoundLook.ByShape -> grouped()?.shapes?.map { part(PartName.Shape(it.letters), it.places) }
            } ?: return@readAgain
            // One heading has nothing to choose between: what is under it is shown.
            parts.singleOrNull()?.let { open += it.name }
            setState { copy(look = look).let { it.copy(lines = it.lines()) } }
            place.send(FoundEffect.ToTop)
        }
    }

    /** A part of these [places]: each of its ayahs has the light of its own places there, and of no other. */
    private fun part(name: PartName, places: List<WordRange>) = Part(
        name,
        places.size,
        places.groupBy { it.key }.map { (key, here) -> FoundLine.Verse(AyahHit(key, here)) },
    )

    private suspend fun grouped(): FoundGroups? = groups ?: when (val read = searching.groups(found.places)) {
        is AppResult.Success -> read.value.also { groups = it }
        is AppResult.Failure -> null.also { fail(read.error) }
    }

    /** The lines of the look this state has, with what is open under its headings. */
    private fun FoundUiState.lines(): List<FoundLine> = if (look == FoundLook.InOrder) {
        inOrder(found.ayahs)
    } else {
        parts.flatMap { part ->
            val isOpen = part.name in open
            listOf(FoundLine.Part(part.name, part.count, isOpen)) + if (isOpen) part.verses else emptyList()
        }
    }

    /** Reads the ayahs around the line at [index] when one that is close is not read yet. */
    private fun near(index: Int) {
        val lines = currentState.lines
        fun hits(range: IntRange) =
            range.mapNotNull { (lines.getOrNull(it) as? FoundLine.Verse)?.hit }.filterNot { it in asked }
        if (hits(index - CLOSE..index + CLOSE).isEmpty()) return
        val wanted = hits(index - CLOSE..index + STEP).filter(asked::add)
        work.readAgain { ayahs(wanted)?.let { setState { copy(shown = shown + it) } } }
    }

    /** [hits] ready to draw; null where they could not be read, which the page then says. */
    private suspend fun ayahs(hits: List<AyahHit>): Map<AyahHit, FoundAyah>? =
        when (val read = studying.drawn(hits)) {
            is AppResult.Success -> {
                if (currentState.form == TextForm.Printed) fonts.follow(read.value)
                hits.zip(read.value).toMap()
            }
            is AppResult.Failure -> null.also { fail(read.error) }
        }

    fun fail(error: AppError) {
        fail(ScreenState.fromError(error), Problem.of(error, again = failures > 0))
        from.analytics.problem(error, ProblemPart.QuranData)
    }

    private fun fail(state: ScreenState<Nothing>, problem: Problem) {
        setState { copy(counts = state, keeping = false, problem = problem) }
        failures++
    }

    /** Work of this part failed, and nothing caught it. */
    fun failed(cause: Cause) {
        fail(ScreenState.Error(AppError.Unexpected()), Problem.of(cause, again = failures > 0))
        from.analytics.problem(cause, ProblemPart.QuranData)
    }

    companion object {
        /** How many ayahs are read at a time, how many of the first fill a screen, and how near is near. */
        const val STEP = 20
        const val SCREENFUL = 6
        private const val CLOSE = 6
    }
}
