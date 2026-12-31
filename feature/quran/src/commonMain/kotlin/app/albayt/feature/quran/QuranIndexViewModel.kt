package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.IndexTabCode
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppResult
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel

class QuranIndexViewModel(
    private val getIndex: GetQuranIndex,
    private val search: SearchQuranText,
    fonts: MushafFonts,
    private val analytics: Analytics,
    opensAt: IndexTab = IndexTab.Surahs,
) : ScreenViewModel<QuranIndexUiState, QuranIndexIntent, QuranIndexEffect>(QuranIndexUiState(tab = opensAt)) {

    private var deadEndCounted = false

    init {
        load()
        // The search field is on this screen: its index is built before the reader taps it (PrepareQuran began it).
        launch { search.prepare() }
        // The names are drawn in the app's font first, and in the Mushaf's own the moment that font is on the device.
        launch { fonts.surahNames().collect { font -> setState { copy(surahNames = font) } } }
    }

    override fun handle(intent: QuranIndexIntent) = when (intent) {
        QuranIndexIntent.Back -> sendEffect(QuranIndexEffect.Back)
        is QuranIndexIntent.SelectTab -> select(intent.tab)
        QuranIndexIntent.OpenSearch -> sendEffect(QuranIndexEffect.Navigate(MushafSearchKey(from = SearchDoor.Index)))
        QuranIndexIntent.OpenMenu -> setState { copy(menu = true) }
        QuranIndexIntent.CloseMenu -> setState { copy(menu = false) }
        QuranIndexIntent.OpenDownloads -> {
            setState { copy(menu = false) }
            sendEffect(QuranIndexEffect.Navigate(DownloadsKey))
        }
        QuranIndexIntent.OpenTextForm -> {
            setState { copy(menu = false) }
            sendEffect(QuranIndexEffect.Navigate(SettingsTextFormKey))
        }
        is QuranIndexIntent.OpenPage -> sendEffect(QuranIndexEffect.Navigate(MushafKey(page = intent.page)))
        QuranIndexIntent.Retry -> load()
    }

    /** A tab the person chose is counted once (`index_tab`); the one already shown is not chosen again. */
    private fun select(tab: IndexTab) {
        if (tab == currentState.tab) return
        setState { copy(tab = tab) }
        analytics.log(AnalyticsEvent.IndexTab(tab.code))
    }

    private fun load() {
        setState { copy(index = ScreenState.Loading) }
        launch {
            val index = when (val result = getIndex()) {
                is AppResult.Success -> ScreenState.Content(result.value)
                is AppResult.Failure -> ScreenState.fromError(result.error)
            }
            setState { copy(index = index) }
            countDeadEnd(index)
        }
    }

    /** An index that cannot be read is a dead end, counted once in a visit however often it is tried again. */
    private fun countDeadEnd(index: ScreenState<QuranIndex>) {
        val state = when (index) {
            is ScreenState.Error -> ScreenStateCode.Error
            is ScreenState.Offline -> ScreenStateCode.Offline
            is ScreenState.Content, ScreenState.Loading, ScreenState.Empty -> return
        }
        if (deadEndCounted) return
        deadEndCounted = true
        analytics.log(AnalyticsEvent.ScreenState(ScreenName.Index, state))
    }
}

/** The tab's name in the tracking plan. */
private val IndexTab.code: IndexTabCode
    get() = when (this) {
        IndexTab.Surahs -> IndexTabCode.Surah
        IndexTab.Juz -> IndexTabCode.Juz
        IndexTab.Shelf -> IndexTabCode.Shelf
    }
