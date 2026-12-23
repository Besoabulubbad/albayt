package app.albayt.feature.quranhub

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppResult
import app.albayt.core.domain.DownloadsInvitation
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.launch

class QuranIndexViewModel(
    private val getIndex: GetQuranIndex,
    private val search: SearchQuranText,
    private val invitation: DownloadsInvitation,
) : ScreenViewModel<QuranIndexUiState, QuranIndexIntent, QuranIndexEffect>(QuranIndexUiState()) {

    init {
        load()
        // The search field is on this screen: its index is built before the reader taps it (PrepareQuran began it).
        viewModelScope.launch { search.prepare() }
        viewModelScope.launch { invitation.shown.collect { shown -> setState { copy(invite = shown) } } }
    }

    override fun handle(intent: QuranIndexIntent) = when (intent) {
        QuranIndexIntent.Back -> sendEffect(QuranIndexEffect.Back)
        is QuranIndexIntent.SelectTab -> setState { copy(tab = intent.tab) }
        QuranIndexIntent.OpenSearch -> sendEffect(QuranIndexEffect.Navigate(MushafSearchKey()))
        QuranIndexIntent.OpenDownloads -> sendEffect(QuranIndexEffect.Navigate(DownloadsKey))
        QuranIndexIntent.CloseInvitation -> {
            viewModelScope.launch { invitation.close() }
            Unit
        }
        is QuranIndexIntent.OpenPage -> sendEffect(QuranIndexEffect.Navigate(MushafKey(page = intent.page)))
        QuranIndexIntent.Retry -> load()
    }

    private fun load() {
        setState { copy(index = ScreenState.Loading) }
        viewModelScope.launch {
            val index = when (val result = getIndex()) {
                is AppResult.Success -> ScreenState.Content(result.value)
                is AppResult.Failure -> ScreenState.fromError(result.error)
            }
            setState { copy(index = index) }
        }
    }
}
