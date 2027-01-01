package app.albayt.feature.quran

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.StudyDoor
import app.albayt.core.domain.Studying
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.IndexDoor
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.SearchDoor
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * القرآن's destinations: the index (the tab's root), search and the downloads. [shelf] is the list of the index's
 * third tab, «المرجعيات», which is another feature's ([IndexShelf]).
 */
fun EntryProviderScope<NavKey>.quranHubEntries(navigator: Navigator, shelf: @Composable () -> IndexShelf) {
    entry<QuranHubKey> { QuranIndexRoute(navigator, shelf) }
    entry<QuranHubTabKey> { key -> QuranIndexRoute(navigator, shelf, key.tab.tab()) }
    entry<MushafSearchKey> { key -> SearchRoute(key.query, navigator, key.from) }
    entry<DownloadsKey> { DownloadsRoute(navigator) }
}

private fun IndexDoor.tab(): IndexTab = when (this) {
    IndexDoor.Juz -> IndexTab.Juz
    IndexDoor.Shelf -> IndexTab.Shelf
}

/** Koin module: the index, search and downloads ViewModels. */
val quranHubModule: Module = module {
    viewModel { (tab: IndexTab) -> QuranIndexViewModel(get(), get(), get(), get(), tab) }
    viewModelOf(::DownloadsViewModel)
    viewModel { (query: String?, from: SearchDoor?, words: PlaceWords) ->
        val door = get<StudyDoor>()
        val studying = if (door.open) get<Studying>() else null
        SearchViewModel(query, from, words, get(), get(), get(), get(), studying, door.locked)
    }
}
