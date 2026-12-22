package app.qurancommunity.feature.quranhub

import androidx.lifecycle.viewModelScope
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.domain.AyahHit
import app.qurancommunity.core.domain.GetQuranIndex
import app.qurancommunity.core.domain.IndexPart
import app.qurancommunity.core.domain.PlaceWords
import app.qurancommunity.core.domain.QuranIndex
import app.qurancommunity.core.domain.SearchLevel
import app.qurancommunity.core.domain.SearchQuranText
import app.qurancommunity.core.domain.TypedPlace
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Smart search, live while typing (search-rules §5: the last word is a prefix until the reader stops or submits). A
 * pause of [TYPING_PAUSE_MS] runs the search; submitting runs it as finished and keeps it in the recent searches.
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
        SearchIntent.Submit -> run(typing = false, remember = true)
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
    }

    private fun type(text: String) {
        setState { copy(query = text) }
        running?.cancel()
        if (text.isBlank()) {
            setState { copy(answer = null, level = null, hits = emptyList(), shown = emptyList(), failed = false) }
            return
        }
        running = viewModelScope.launch {
            delay(TYPING_PAUSE_MS)
            search(text, typing = true)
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

    private suspend fun search(text: String, typing: Boolean) {
        when (val result = search.smart(text, typing, words)) {
            is AppResult.Success -> {
                val answer = result.value
                setState { copy(answer = answer, level = answer.level, typing = typing, failed = false) }
                showFirst(answer.hits)
            }
            is AppResult.Failure -> setState { copy(failed = true) }
        }
    }

    private fun showLevel(level: SearchLevel) {
        val text = currentState.query.trim()
        running?.cancel()
        running = viewModelScope.launch {
            when (val hits = search.atLevel(text, level)) {
                is AppResult.Success -> {
                    setState { copy(level = level) }
                    showFirst(hits.value)
                }
                is AppResult.Failure -> setState { copy(failed = true) }
            }
        }
    }

    private suspend fun showFirst(hits: List<AyahHit>) {
        when (val shown = search.show(hits.take(PAGE))) {
            is AppResult.Success -> setState { copy(hits = hits, shown = shown.value) }
            is AppResult.Failure -> setState { copy(failed = true) }
        }
    }

    private fun more() {
        val state = currentState
        if (!state.hasMore) return
        launch {
            val next = state.hits.drop(state.shown.size).take(PAGE)
            when (val page = search.show(next)) {
                is AppResult.Success -> setState { copy(shown = shown + page.value) }
                is AppResult.Failure -> setState { copy(failed = true) }
            }
        }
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
        /** How many results load at a time. */
        const val PAGE = 20

        /** The pause in typing that runs a live search: a search takes a few milliseconds, so it need not be long. */
        const val TYPING_PAUSE_MS = 100L
    }
}
