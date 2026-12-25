package app.albayt.feature.shelf

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.NoteKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The shelf's destinations: one collection opened, and the page a note is written on, which the reader and a
 * collection's page open too. The shelf itself is not a place of its own yet: it is the third tab of قُرآن's index,
 * which is given its list ([shelfList]).
 */
fun EntryProviderScope<NavKey>.shelfEntries(navigator: Navigator) {
    entry<CollectionKey> { key -> CollectionRoute(key.id, navigator) }
    entry<NoteKey> { key -> NoteRoute(NotePlace(key.surah, key.fromAyah, key.toAyah), navigator) }
}

/** Koin module: the shelf's ViewModel; a collection's, keyed by the collection; and a note's, by its place. */
val shelfModule: Module = module {
    viewModelOf(::ShelfViewModel)
    viewModel { (id: String) -> CollectionViewModel(id, get(), get(), get()) }
    viewModel { (place: NotePlace) -> NoteViewModel(place, get(), get(), get()) }
}
