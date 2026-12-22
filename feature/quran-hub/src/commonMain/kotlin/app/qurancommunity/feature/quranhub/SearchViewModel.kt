package app.qurancommunity.feature.quranhub

import androidx.lifecycle.viewModelScope
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.domain.AdvancedSearch
import app.qurancommunity.core.domain.AyahHit
import app.qurancommunity.core.domain.GetQuranIndex
import app.qurancommunity.core.domain.IndexPart
import app.qurancommunity.core.domain.PlaceWords
import app.qurancommunity.core.domain.QuranIndex
import app.qurancommunity.core.domain.SearchAnswer
import app.qurancommunity.core.domain.SearchLevel
import app.qurancommunity.core.domain.SearchQuranText
import app.qurancommunity.core.domain.TypedPlace
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The search, live with every letter (search-rules §5: the last word is a prefix until the reader stops or submits).
 * It answers in milliseconds, so it does not wait for a pause in typing: a new letter cancels the search before it.
 * Submitting runs it as finished and keeps it in the recent searches.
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
        SearchIntent.ForgetRecent -> launch { search.forget() }
        is SearchIntent.ShowLevel -> showLevel(intent.level)
        SearchIntent.More -> more()
        is SearchIntent.OpenAyah -> sendEffect(SearchEffect.Navigate(MushafKey(verseKey = intent.verseKey)))
        SearchIntent.OpenPlace -> openPlace()
        SearchIntent.Back -> sendEffect(SearchEffect.Back)
        is SearchIntent.Advanced -> advanced(intent)
    }

    private fun type(text: String) {
        setState { copy(query = text) }
        if (text.isBlank()) {
            running?.cancel()
            setState { copy(answer = null, level = null, hits = emptyList(), shown = emptyList(), failed = false) }
        } else {
            run(typing = true)
        }
    }

    /** «22:21» and the search key: straight to the place. A surah's name may also be a word, so it only searches. */
    private fun submit() {
        val text = currentState.query.trim()
        if (text.isEmpty()) return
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
        running?.cancel()
        running = viewModelScope.launch {
            if (remember) search.remember(text)
            search(text, typing)
        }
    }

    /** The simple search, or the advanced one with the reader's choices; a typed place is a jump in both. */
    private suspend fun search(text: String, typing: Boolean) {
        val choices = currentState.advanced ?: return simple(text, typing)
        val jump = search.jump(text, words)
        if (jump != null) return answered(jump)
        when (val hits = search.advanced(text, choices)) {
            is AppResult.Success ->
                showFirst(hits.value) { copy(answer = null, level = null, failed = false) }
            is AppResult.Failure -> setState { copy(failed = true) }
        }
    }

    private suspend fun simple(text: String, typing: Boolean) = when (val result = search.smart(text, typing, words)) {
        is AppResult.Success -> answered(result.value)
        is AppResult.Failure -> setState { copy(failed = true) }
    }

    /** Shows what was found, or the one verse a typed place names. */
    private suspend fun answered(answer: SearchAnswer) {
        val verse = (answer.place as? TypedPlace.Verse)?.key.takeIf { answer.level == null }
        val hits = verse?.let { listOf(AyahHit(it, emptyList())) } ?: answer.hits
        showFirst(hits) { copy(answer = answer, level = answer.level, failed = false) }
    }

    private fun showLevel(level: SearchLevel) {
        val text = currentState.query.trim()
        running?.cancel()
        running = viewModelScope.launch {
            when (val hits = search.atLevel(text, level)) {
                is AppResult.Success -> showFirst(hits.value) { copy(level = level) }
                is AppResult.Failure -> setState { copy(failed = true) }
            }
        }
    }

    /**
     * Shows the results that fill the screen, together with what [change] says about them, then the rest of the first
     * page: the reader sees the answer without waiting for verses below the screen.
     */
    private suspend fun showFirst(hits: List<AyahHit>, change: SearchUiState.() -> SearchUiState = { this }) {
        when (val first = search.show(hits.take(SCREENFUL))) {
            is AppResult.Success -> setState { change().copy(hits = hits, shown = first.value) }
            is AppResult.Failure -> setState { copy(failed = true) }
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
        SearchIntent.LeaveAdvanced -> {
            setState { copy(advanced = null, panelOpen = false) }
            type(currentState.query)
        }
    }

    private fun toggleAdvanced() {
        if (currentState.panelOpen) {
            setState { copy(panelOpen = false) }
            return
        }
        val first = currentState.advanced == null
        setState { copy(panelOpen = true, advanced = advanced ?: AdvancedSearch()) }
        if (first) type(currentState.query)
        launch {
            val surahs = (getIndex() as? AppResult.Success)?.value?.surahs.orEmpty()
            setState { copy(surahs = surahs) }
        }
    }

    private fun choose(choices: AdvancedSearch) {
        setState { copy(advanced = choices) }
        type(currentState.query)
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
    }
}
