package app.albayt.feature.quran

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.domain.PlaceWords
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SearchDoor
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** القرآن's destinations: the index (the tab's root), search and the downloads. */
fun EntryProviderScope<NavKey>.quranHubEntries(navigator: Navigator) {
    entry<QuranHubKey> { QuranIndexRoute(navigator) }
    entry<MushafSearchKey> { key -> SearchRoute(key.query, navigator, key.from) }
    entry<DownloadsKey> { DownloadsRoute(navigator) }
}

/** Koin module: the index, search and downloads ViewModels. */
val quranHubModule: Module = module {
    viewModelOf(::QuranIndexViewModel)
    viewModelOf(::DownloadsViewModel)
    viewModel { (query: String?, from: SearchDoor?, words: PlaceWords) ->
        SearchViewModel(query, from, words, get(), get(), get(), get())
    }
}
