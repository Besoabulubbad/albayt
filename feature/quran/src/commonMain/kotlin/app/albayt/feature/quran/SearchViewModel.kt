package app.albayt.feature.quran

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.IndexPart
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.TypedPlace
import app.albayt.core.navigation.MushafKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The search, live with every letter (search-rules §5: the last word is a prefix until the reader stops or submits).
 * It answers in milliseconds, so it does not wait for a pause in typing: a new letter cancels the search before it.
 * Submitting runs it as finished and keeps it in the recent searches. Only when typing rests on a text that finds
 * nothing is it searched as finished, so «لم نجد» is never said about a word that is not written yet.
 */
class SearchViewModel(
    initialQuery: String?,
    private val words: PlaceWords,
    private val search: SearchQuranText,
    private val getIndex: GetQuranIndex,
) : ScreenViewModel<SearchUiState, SearchIntent, SearchEffect>(SearchUiState(query = initialQuery.orEmpty())) {

    private var running: Job? = null

    init {
        viewModelScope.launch { search.prepare() }
        viewModelScope.launch { search.recent().collect { recent -> setState { copy(recent = recent) } } }
        if (!initialQuery.isNullOrBlank()) run(typing = false)
    }

    override fun handle(intent: SearchIntent) = when (intent) {
        is SearchIntent.Type -> type(intent.text)
        SearchIntent.Submit -> submit()
        is SearchIntent.Pick -> {
            setState { copy(query = intent.text) }
            run(typing = false, remember = true)
        }
        is SearchIntent.Forget -> launch { search.forget(intent.text) }
        SearchIntent.ForgetRecent -> launch { search.forget() }
        is SearchIntent.ShowLevel -> showLevel(intent.level)
        SearchIntent.More -> more()
        is SearchIntent.OpenAyah -> sendEffect(SearchEffect.Navigate(MushafKey(verseKey = intent.verseKey)))
        SearchIntent.OpenPlace -> openPlace()
        SearchIntent.Back -> sendEffect(SearchEffect.Back)
        is SearchIntent.Advanced -> advanced(intent)
    }

    /** Live results are under the field, so typing closes the choices. */
    private fun type(text: String) {
        setState { copy(query = text, panelOpen = panelOpen && text.isBlank()) }
        search(typing = true)
    }

    private fun search(typing: Boolean) {
        if (currentState.query.isBlank()) {
            running?.cancel()
            setState { cleared() }
        } else {
            run(typing)
        }
    }

    private fun SearchUiState.cleared() = copy(
        answer = null,
        placeFacts = null,
        level = null,
        found = null,
        hits = emptyList(),
        shown = emptyList(),
        failed = false,
        searching = false,
    )

    /** «22:21» and the search key: straight to the place. A surah's name may also be a word, so it only searches. */
    private fun submit() {
        val text = currentState.query.trim()
        if (text.isEmpty()) return
        setState { copy(panelOpen = false, searching = true) }
        running?.cancel()
        running = viewModelScope.launch {
            search.remember(text)
            search(text, typing = false)
            val place = currentState.answer?.place
            if (place != null && place !is TypedPlace.Chapter) openPlace()
        }
    }

    private fun run(typing: Boolean, remember: Boolean = false) {
        val text = currentState.query.trim()
        if (text.isEmpty()) return
        setState { copy(searching = true) }
        running?.cancel()
        running = viewModelScope.launch {
            if (remember) search.remember(text)
            search(text, typing)
            if (typing && currentState.foundNothing) {
                delay(REST)
                search(text, typing = false)
            }
        }
    }

    private val SearchUiState.foundNothing get() = hits.isEmpty() && !failed && answer?.place == null

    /** The simple search, or the advanced one with the reader's choices; a typed place is a jump in both. */
    private suspend fun search(text: String, typing: Boolean) {
        val choices = currentState.advanced ?: return simple(text, typing)
        val jump = search.jump(text, words)
        if (jump != null) return answered(jump, typing)
        when (val found = search.advanced(text, choices, typing)) {
            is AppResult.Success -> showFirst(found.value.hits, typing) {
                copy(answer = null, placeFacts = null, level = null, found = found.value, failed = false)
            }
            is AppResult.Failure -> fail()
        }
    }

    private fun fail() = setState { copy(failed = true, searching = false) }

    private suspend fun simple(text: String, typing: Boolean) = when (val result = search.smart(text, typing, words)) {
        is AppResult.Success -> answered(result.value, typing)
        is AppResult.Failure -> fail()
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
            copy(answer = answer, placeFacts = facts, level = answer.level, found = null, failed = false)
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
        running?.cancel()
        running = viewModelScope.launch {
            when (val hits = search.atLevel(text, level)) {
                is AppResult.Success -> showFirst(hits.value, typing = false) { copy(level = level) }
                is AppResult.Failure -> fail()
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
        when (val first = search.show(hits.take(SCREENFUL))) {
            is AppResult.Success -> setState {
                change().copy(hits = hits, shown = first.value).let { it.copy(searching = typing && it.foundNothing) }
            }
            is AppResult.Failure -> return fail()
        }
        val rest = hits.drop(SCREENFUL).take(PAGE - SCREENFUL)
        if (rest.isEmpty()) return
        (search.show(rest) as? AppResult.Success)?.let { setState { copy(shown = shown + it.value) } }
    }

    private fun more() {
        val state = currentState
        if (!state.hasMore) return
        launch {
            val next = state.hits.drop(state.shown.size).take(PAGE)
            when (val page = search.show(next)) {
                // Unless another search came meanwhile.
                is AppResult.Success -> if (currentState.shown === state.shown) {
                    setState { copy(shown = shown + page.value) }
                }
                is AppResult.Failure -> setState { copy(failed = true) }
            }
        }
    }

    private fun advanced(intent: SearchIntent.Advanced) = when (intent) {
        SearchIntent.ToggleAdvanced -> toggleAdvanced()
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

    private fun toggleAdvanced() {
        if (currentState.panelOpen) {
            setState { copy(panelOpen = false) }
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

    /** A typed place opens the Mushaf there (search-rules §8); a juz or hizb at its first page. */
    private fun openPlace() {
        val place = currentState.answer?.place ?: return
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

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        /** How many results load at a time, and how many of the first fill a screen. */
        const val PAGE = 20
        const val SCREENFUL = 6

        /** How long typing rests before a text that finds nothing is taken as finished. */
        const val REST = 600L
    }
}
