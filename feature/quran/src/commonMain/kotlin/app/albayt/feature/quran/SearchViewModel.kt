package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.analytics.RankBucket
import app.albayt.core.analytics.ResultsBucket
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.analytics.SearchFrom
import app.albayt.core.analytics.SearchKind
import app.albayt.core.analytics.SearchOptionCode
import app.albayt.core.analytics.SearchStepCode
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.Problems
import app.albayt.core.common.causeOf
import app.albayt.core.common.underNet
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.IndexPart
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.Studying
import app.albayt.core.domain.TypedPlace
import app.albayt.core.domain.VerseListLook
import app.albayt.core.model.PageFont
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The search, live with every letter (search-rules §5: the last word is a prefix until the reader stops or submits).
 * It answers in milliseconds, so it does not wait for a pause in typing: a new letter cancels the search before it.
 * Submitting runs it as finished and keeps it in the recent searches. Only when typing rests on a text that finds
 * nothing is it searched as finished, so «لم نجد» is never said about a word that is not written yet.
 *
 * A result shows its verse in the form chosen in الإعدادات ([VerseListLook], ADR 0050); for «رسم المصحف» the font
 * of a result's page comes with the result.
 *
 * A query is counted once, when the person is done with it, and so is each result opened from it (tracking plan,
 * "When a search is counted"): never its words, and never the verse. [from] is the door the search was opened
 * through; a search opened through none that is known is not counted: neither its queries nor the results opened
 * from them, so no opened result is ever counted without its search.
 */
@Suppress("LongParameterList") // where it opens, and one for each thing the search asks of the app
class SearchViewModel(
    initialQuery: String?,
    private val from: SearchDoor?,
    private val words: PlaceWords,
    private val search: SearchQuranText,
    private val getIndex: GetQuranIndex,
    private val look: VerseListLook,
    private val analytics: Analytics,
    private val studying: Studying? = null,
    private val studyLocked: Flow<Boolean> = flowOf(false),
) : ScreenViewModel<SearchUiState, SearchIntent, SearchEffect>(SearchUiState(query = initialQuery.orEmpty())) {

    private var running: Job? = null

    /** The form the person chose, once it is read: the first results wait for it, so they are drawn once. */
    private val formRead = CompletableDeferred<Unit>()

    /** Each page whose font is followed, with the first font it was given. */
    private val firstFonts = mutableMapOf<Int, CompletableDeferred<PageFont>>()

    /** Whether the words' places are ready, so that a search can say what its word is studied as at once. */
    private var studyReady = false

    /** What the results on screen answer: the words and the choices they were searched with. */
    private var answeredFor: Asked? = null

    /** The queries counted while this search has been open: none is counted twice. */
    private val counted = mutableSetOf<Asked>()

    /** Whether this visit has said that a search could not be run: it is said once. */
    private var failureCounted = false

    /** «دراسة» is closed for this person (design v10 Q8L): the simple search stays as it is without it. */
    private var locked = false

    /** How many searches in a row could not be run: the second says more than the first. */
    private var failures = 0

    /** What the search follows while it is open: the recent searches and the form of a verse. */
    private var following: List<Job> = emptyList()

    init {
        launch(twiceIsSafe = true) { search.prepare() }
        // The words' places are made ready after the search itself, which does not wait for them: a word answered
        // before they are ready gets its row when they are.
        studying?.let {
            launch { studyLocked.collect { closed -> studyIs(closed) } }
            launch(twiceIsSafe = true) {
                it.prepare()
                studyReady = true
                val studies = studiesOf(currentState.hits, currentState.answer)
                setState { copy(studies = studies) }
            }
        }
        watch()
        if (!initialQuery.isNullOrBlank()) run(typing = false)
    }

    /**
     * Follows the recent searches and the chosen form. Both are reading, so each is tried once more by itself if it
     * throws; one that still ended is started anew when the person searches again, since the results wait for the
     * form.
     */
    private fun watch() {
        if (following.isNotEmpty() && following.all { it.isActive }) return
        following.forEach(Job::cancel)
        following = listOf(
            launch(twiceIsSafe = true) { search.recent().collect { recent -> setState { copy(recent = recent) } } },
            launch(twiceIsSafe = true) {
                look.form.collect { form ->
                    // The fonts first, so the results change their form once.
                    if (form == TextForm.Printed) follow(currentState.shown)
                    setState { copy(form = form) }
                    formRead.complete(Unit)
                }
            },
        )
    }

    override fun handle(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.Type -> type(intent.text)
            SearchIntent.Submit -> submit()
            is SearchIntent.Pick -> {
                setState { copy(query = intent.text) }
                run(typing = false, remember = true)
            }
            is SearchIntent.Forget -> write { search.forget(intent.text) }
            SearchIntent.ForgetRecent -> write { search.forget() }
            is SearchIntent.ShowLevel -> showLevel(intent.level)
            SearchIntent.More -> more()
            is SearchIntent.OpenAyah -> openAyah(intent.verseKey)
            SearchIntent.OpenPlace -> openPlace()
            is SearchIntent.Study -> {
                count()
                sendEffect(SearchEffect.Navigate(StudyWordKey(intent.word.code)))
            }
            SearchIntent.Back -> {
                count()
                sendEffect(SearchEffect.Back)
            }
            is SearchIntent.Advanced -> advanced(intent)
        }
    }

    /**
     * The search is closed, by its own arrow, the phone's Back or any other way, with words still in the field.
     * Going on to the reader through a result does not close it, nor does the app going out of sight.
     */
    override fun onCleared() {
        count()
        super.onCleared()
    }

    /** A result opens in the Mushaf at its ayah, and is counted by its place in the list. */
    private fun openAyah(verseKey: String) {
        count()
        val rank = currentState.shown.indexOfFirst { it.ayah.key.toString() == verseKey } + 1
        countOpened(rank.toRank())
        sendEffect(SearchEffect.Navigate(MushafKey(verseKey = verseKey)))
    }

    /**
     * Live results are under the field, so typing closes the choices. Emptying the field is being done with what
     * was in it; a letter changed is not.
     */
    private fun type(text: String) {
        if (text.isBlank()) count()
        setState { copy(query = text, panelOpen = panelOpen && text.isBlank()) }
        search(typing = true)
    }

    private fun search(typing: Boolean) {
        if (currentState.query.isBlank()) {
            running?.cancel()
            answeredFor = null
            setState { cleared() }
        } else {
            run(typing)
        }
    }

    private fun SearchUiState.cleared() = copy(
        answer = null,
        placeFacts = null,
        level = null,
        places = null,
        found = null,
        hits = emptyList(),
        shown = emptyList(),
        studies = emptyList(),
        problem = null,
        searching = false,
    )

    /** «22:21» and the search key: straight to the place. A surah's name may also be a word, so it only searches. */
    private fun submit() {
        val text = currentState.query.trim()
        if (text.isEmpty()) return
        setState { copy(panelOpen = false, searching = true) }
        watch()
        running?.cancel()
        // The search ends with its page, or with the next one typed; what was searched for is remembered all the same.
        keep(text)
        running = launch {
            search(text, typing = false)
            count()
            val place = currentState.answer?.place
            if (place != null && place !is TypedPlace.Chapter) openPlace()
        }
    }

    private fun run(typing: Boolean, remember: Boolean = false) {
        val text = currentState.query.trim()
        if (text.isEmpty()) return
        setState { copy(searching = true) }
        running?.cancel()
        if (remember) keep(text)
        running = launch {
            search(text, typing)
            if (typing && currentState.foundNothing) {
                delay(REST)
                search(text, typing = false)
            }
        }
    }

    /**
     * Keeps [text] among the recent searches, beside the search itself. When that alone fails, what was found stands,
     * and the app's shell says its one line over it: «تعذّر البحث.» would not be true, and which of the two ends
     * first would decide what the page says.
     */
    private fun keep(text: String) = write { underNet { search.remember(text) }?.let(Problems::unanswered) }

    private val SearchUiState.foundNothing get() = hits.isEmpty() && !failed && answer?.place == null

    /** The simple search, or the advanced one with the reader's choices; a typed place is a jump in both. */
    private suspend fun search(text: String, typing: Boolean) {
        val choices = currentState.advanced ?: return simple(text, typing)
        val jump = search.jump(text, words)
        if (jump != null) return answered(jump, typing)
        when (val found = search.advanced(text, choices, typing)) {
            is AppResult.Success -> showFirst(found.value.hits, typing) {
                copy(answer = null, placeFacts = null, level = null, places = null, found = found.value)
            }
            is AppResult.Failure -> fail(found.error)
        }
    }

    /**
     * A search that could not be run is not a search that found nothing: the screen says so, with the cause's own
     * line and «أعد المحاولة», and it is counted so. When trying again fails once more, the line says more.
     */
    private fun fail(error: AppError) {
        said(causeOf(error))
        analytics.problem(error, ProblemPart.Search)
    }

    private fun fail(cause: Cause) {
        said(cause)
        analytics.problem(cause, ProblemPart.Search)
    }

    /** The page says [cause]'s line; the dead end is counted once in a visit. */
    private fun said(cause: Cause) {
        answeredFor = null
        setState { copy(problem = Problem.of(cause, again = failures > 0), searching = false) }
        failures++
        if (failureCounted) return
        failureCounted = true
        analytics.log(AnalyticsEvent.ScreenState(ScreenName.Search, ScreenStateCode.Error))
    }

    /**
     * What nothing caught, in any work of the search (docs/specs/errors.md, version 1): the page says that something
     * the app did not expect happened, as it says a search that could not be run, and «أعد المحاولة» searches again.
     * With nothing in the field the page shows the recent searches and has no place for those words: then the shell
     * says the line, as it does for any page without words of its own.
     */
    override fun failed(cause: Cause) = if (currentState.query.isBlank()) super.failed(cause) else fail(cause)

    private suspend fun simple(text: String, typing: Boolean) = when (val result = search.smart(text, typing, words)) {
        is AppResult.Success -> answered(result.value, typing)
        is AppResult.Failure -> fail(result.error)
    }

    /**
     * Shows what was found, and what the index knows of the place the text names. A typed ayah is its own one
     * result: the row that opens it is all the screen draws of it (Q6b), and the advanced search's button counts it.
     */
    private suspend fun answered(answer: SearchAnswer, typing: Boolean) {
        val verse = (answer.place as? TypedPlace.Verse)?.key.takeIf { answer.level == null }
        val hits = verse?.let { listOf(AyahHit(it, emptyList())) } ?: answer.hits
        val facts = answer.place?.let { factsOf(it) }
        showFirst(hits, typing) {
            copy(answer = answer, placeFacts = facts, level = answer.level, places = answer.places, found = null)
        }
    }

    /** Where [place] is, as the index has it. Without the index the row says its place alone. */
    private suspend fun factsOf(place: TypedPlace): PlaceFacts? {
        val index = (getIndex() as? AppResult.Success)?.value ?: return null
        fun surah(number: Int) = index.surahs.firstOrNull { it.number == number }
        return when (place) {
            is TypedPlace.Verse -> surah(place.key.surah)?.let { PlaceFacts(ayahs = it.ayahCount) }
            is TypedPlace.Verses -> surah(place.from.surah)?.let { PlaceFacts(ayahs = it.ayahCount) }
            is TypedPlace.Chapter -> surah(place.number)?.let { PlaceFacts(page = it.firstPage) }
            is TypedPlace.Juz -> index.juz.firstPageOf(place.number)?.let { PlaceFacts(page = it) }
            is TypedPlace.Hizb -> index.hizbs.firstPageOf(place.number)?.let { PlaceFacts(page = it) }
            is TypedPlace.Page -> null
        }
    }

    private fun showLevel(level: SearchLevel) {
        val text = currentState.query.trim()
        val typing = currentState.answer?.typing == true
        running?.cancel()
        running = launch {
            when (val hits = search.atLevel(text, level, typing)) {
                is AppResult.Success -> showFirst(hits.value.hits, typing = false) {
                    copy(level = level, places = hits.value.places)
                }
                is AppResult.Failure -> fail(hits.error)
            }
        }
    }

    /**
     * Shows the results that fill the screen, together with what [change] says about them, then the rest of the first
     * page: the reader sees the answer without waiting for verses below the screen. While [typing], an empty answer is
     * not the last word yet.
     */
    private suspend fun showFirst(
        hits: List<AyahHit>,
        typing: Boolean,
        change: SearchUiState.() -> SearchUiState,
    ) {
        formRead.await()
        when (val first = show(hits.take(SCREENFUL))) {
            is AppResult.Success -> {
                failures = 0
                val studies = studiesOf(hits, currentState.change().answer)
                setState {
                    change().copy(hits = hits, shown = first.value, studies = studies, problem = null)
                        .let { it.copy(searching = typing && it.foundNothing) }
                }
                answeredFor = asked()
            }
            is AppResult.Failure -> return fail(first.error)
        }
        val rest = hits.drop(SCREENFUL).take(PAGE - SCREENFUL)
        if (rest.isEmpty()) return
        (show(rest) as? AppResult.Success)?.let { setState { copy(shown = shown + it.value) } }
    }

    /** The house closed «دراسة» for this person, or opened it: the row that leads to it goes, or comes. */
    private suspend fun studyIs(closed: Boolean) {
        if (closed == locked) return
        locked = closed
        val studies = studiesOf(currentState.hits, currentState.answer)
        setState { copy(studies = studies) }
    }

    /**
     * What the one word typed is studied as (Q6, «ادرس هذه الكلمة»): the words behind its places. Several words typed
     * have none, nor has a place that lights no word. Where it cannot be read the results stand without the row. The
     * letters as they were typed say which word is meant, so what is attached to them counts only where they are
     * nowhere by themselves.
     */
    private suspend fun studiesOf(hits: List<AyahHit>, answer: SearchAnswer?): List<StudyWord> {
        val one = currentState.query.trim().let { it.isNotEmpty() && ' ' !in it }
        val studying = studying.takeUnless { locked }
        if (studying == null || !studyReady || !one) return emptyList()
        val meant = answer?.takeIf { (it.counts[SearchLevel.AsWritten] ?: 0) > 0 }?.let { asWritten(it) } ?: hits
        return (studying.behind(meant) as? AppResult.Success)?.value.orEmpty()
    }

    private suspend fun asWritten(answer: SearchAnswer): List<AyahHit>? = search
        .atLevel(currentState.query.trim(), SearchLevel.AsWritten, typing = answer.typing)
        .let { (it as? AppResult.Success)?.value?.hits }

    /** [hits] as verses to draw, each with its page's font in hand when the form is the printed one. */
    private suspend fun show(hits: List<AyahHit>): AppResult<List<FoundAyah>> =
        search.show(hits).also { found ->
            if (found is AppResult.Success && currentState.form == TextForm.Printed) follow(found.value)
        }

    /**
     * Follows the font of each page [found] is printed on, and waits for what each is now: its own font, or the
     * fallback. So a verse is drawn once, in the shape it has, and changes only when its font arrives later.
     */
    private suspend fun follow(found: List<FoundAyah>) {
        found.map { it.ayah.page }.distinct().map { page ->
            firstFonts.getOrPut(page) {
                CompletableDeferred<PageFont>().also { first ->
                    launch {
                        look.font(page).collect { font ->
                            setState { copy(fonts = fonts + (page to font)) }
                            first.complete(font)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    private fun more() {
        val state = currentState
        if (!state.hasMore) return
        launch {
            val next = state.hits.drop(state.shown.size).take(PAGE)
            when (val page = show(next)) {
                // Unless another search came meanwhile.
                is AppResult.Success -> if (currentState.shown === state.shown) {
                    setState { copy(shown = shown + page.value) }
                }
                is AppResult.Failure -> fail(page.error)
            }
        }
    }

    private fun advanced(intent: SearchIntent.Advanced) = when (intent) {
        // Where the study is open, «بحث متقدم» is its own place, and it opens with what is typed here.
        SearchIntent.ToggleAdvanced -> if (studying == null || locked) toggleAdvanced() else openStudySearch()
        is SearchIntent.Choose -> choose(intent.choices)
        is SearchIntent.ListPlaces -> setState { copy(picking = intent.kind) }
        is SearchIntent.ChoosePlace -> {
            setState { copy(picking = null) }
            choose((currentState.advanced ?: AdvancedSearch()).copy(place = intent.place))
        }
        is SearchIntent.Take -> {
            setState { copy(query = intent.way.text, advanced = intent.way.choices) }
            search(typing = false)
        }
        SearchIntent.LeaveAdvanced -> {
            setState { copy(advanced = null, panelOpen = false) }
            search(typing = false)
        }
    }

    private fun openStudySearch() {
        val typed = currentState.query.trim()
        val search = if (typed.isEmpty()) null else StudySearch(SoughtWord(typed)).code
        sendEffect(SearchEffect.Navigate(StudySearchKey(search)))
    }

    private fun toggleAdvanced() {
        if (currentState.panelOpen) {
            // The choices close over what they found: the person is done choosing.
            setState { copy(panelOpen = false) }
            count()
            return
        }
        val first = currentState.advanced == null
        setState { copy(panelOpen = true, advanced = advanced ?: AdvancedSearch()) }
        if (first) search(typing = false)
        launch {
            val surahs = (getIndex() as? AppResult.Success)?.value?.surahs.orEmpty()
            setState { copy(surahs = surahs) }
        }
    }

    private fun choose(choices: AdvancedSearch) {
        setState { copy(advanced = choices) }
        search(typing = false)
    }

    /**
     * A typed place opens the Mushaf there (search-rules §8); a juz or hizb at its first page. The place's row is the
     * first result of what was typed, and is counted so.
     */
    private fun openPlace() {
        val place = currentState.answer?.place ?: return
        count()
        countOpened(RankBucket.First)
        launch {
            val key = when (place) {
                is TypedPlace.Verse -> MushafKey(verseKey = place.key.toString())
                is TypedPlace.Verses -> MushafKey(verseKey = place.from.toString())
                is TypedPlace.Page -> MushafKey(page = place.number)
                is TypedPlace.Chapter -> MushafKey(verseKey = "${place.number}:1")
                is TypedPlace.Juz -> pageOf { index -> index.juz.firstPageOf(place.number) }
                is TypedPlace.Hizb -> pageOf { index -> index.hizbs.firstPageOf(place.number) }
            } ?: return@launch
            sendEffect(SearchEffect.Navigate(key))
        }
    }

    private suspend fun pageOf(find: (QuranIndex) -> Int?): MushafKey? =
        (getIndex() as? AppResult.Success)?.value?.let(find)?.let { MushafKey(page = it) }

    private fun List<IndexPart>.firstPageOf(number: Int): Int? = firstOrNull { it.number == number }?.firstPage

    /** What was asked: the words and the advanced search's choices. */
    private data class Asked(val text: String, val choices: AdvancedSearch?)

    private fun asked() = Asked(currentState.query.trim(), currentState.advanced)

    /**
     * Counts the query on screen as one the person is done with, as the screen shows it at this moment: its kind,
     * the step on screen and how many ayahs it found, in buckets; for an advanced search, also each choice that is
     * set. Nothing is counted for an empty field, for words and choices counted already while this search has been
     * open, or while the results on screen are still those of other words.
     */
    private fun count() {
        val asked = asked()
        val state = currentState
        if (asked.text.isEmpty() || asked != answeredFor || !counted.add(asked)) return
        val door = from?.code() ?: return
        val kind = kind() ?: return
        // A place typed is itself one result, whatever else its words find.
        val results = maxOf(state.hits.size, if (state.answer?.place != null) 1 else 0)
        val step = state.level.toStep().takeIf { kind == SearchKind.Text }
        analytics.log(AnalyticsEvent.Search(kind, ResultsBucket.of(results), door, step))
        if (kind == SearchKind.Advanced) {
            asked.choices?.set().orEmpty().forEach { analytics.log(AnalyticsEvent.SearchOption(it)) }
        }
    }

    /** A result opened is counted with its search: not at all when the search has no door that is known. */
    private fun countOpened(rank: RankBucket) {
        if (from == null) return
        kind()?.let { analytics.log(AnalyticsEvent.SearchOpenResult(it, rank)) }
    }

    /**
     * How the query on screen was asked: with the advanced search's choices on; as a place («٢:٢٥٥», «صفحة ٥٠»); as
     * a surah's name; or as words. Null before anything is answered.
     */
    private fun kind(): SearchKind? {
        val state = currentState
        return when {
            state.advanced != null -> SearchKind.Advanced
            state.answer == null -> null
            state.answer.place is TypedPlace.Chapter -> SearchKind.Surah
            state.answer.place != null -> SearchKind.Reference
            else -> SearchKind.Text
        }
    }

    /** The choices that are set: each one that is not as the advanced search opens. */
    private fun AdvancedSearch.set(): List<SearchOptionCode> {
        val opens = AdvancedSearch()
        return listOfNotNull(
            SearchOptionCode.Forms.takeIf { forms != opens.forms },
            SearchOptionCode.Words.takeIf { words != opens.words },
            SearchOptionCode.Place.takeIf { place != opens.place },
            SearchOptionCode.Exclude.takeIf { exclude.isNotBlank() },
            SearchOptionCode.Marks.takeIf { exactMarks },
        )
    }

    private fun SearchLevel?.toStep(): SearchStepCode = when (this) {
        SearchLevel.AsWritten -> SearchStepCode.AsWritten
        SearchLevel.Attached -> SearchStepCode.Attached
        SearchLevel.Nearest -> SearchStepCode.Nearest
        SearchLevel.AllWords -> SearchStepCode.AllWords
        SearchLevel.AllForms -> SearchStepCode.AllForms
        SearchLevel.Root -> SearchStepCode.Root
        SearchLevel.NearSpelling -> SearchStepCode.Near
        null -> SearchStepCode.None
    }

    private fun Int.toRank(): RankBucket = when {
        this <= 1 -> RankBucket.First
        this <= RANK_NEAR -> RankBucket.TwoToFive
        else -> RankBucket.SixOrMore
    }

    private fun SearchDoor.code(): SearchFrom = when (this) {
        SearchDoor.Index -> SearchFrom.Index
        SearchDoor.Reader -> SearchFrom.Reader
        SearchDoor.Widget -> SearchFrom.Widget
        SearchDoor.Shortcut -> SearchFrom.Shortcut
    }

    companion object {
        /** How many results load at a time, and how many of the first fill a screen. */
        const val PAGE = 20
        const val SCREENFUL = 6

        /** How long typing rests before a text that finds nothing is taken as finished. */
        const val REST = 600L

        /** The last place in the list that is counted as near its top (`2-5`). */
        private const val RANK_NEAR = 5
    }
}
