package app.albayt.feature.shelf

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.RootNoteKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The shelf's destinations: one study opened; a finding of it, and the ayahs one may rest on; and the pages a note on
 * an ayah and a note on a root are written on, which the reader and a word's page open too. The shelf itself is not a
 * place of its own yet: it is the third tab of قُرآن's index, which is given its list ([shelfList]).
 */
fun EntryProviderScope<NavKey>.shelfEntries(navigator: Navigator) {
    entry<CollectionKey> { key -> CollectionRoute(key.id, navigator) }
    entry<NoteKey> { key -> NoteRoute(NotePlace(key.surah, key.fromAyah, key.toAyah), navigator) }
    entry<FindingKey> { key -> FindingRoute(key.studyId, key.id, navigator) }
    entry<FindingAyahsKey> { key -> FindingAyahsRoute(key.studyId, key.findingId, navigator) }
    entry<RootNoteKey> { key -> RootNoteRoute(key.root, navigator) }
}

/** Koin module: the shelf's ViewModel; and one for each of its pages, by what it is the page of. */
val shelfModule: Module = module {
    viewModel { ShelfViewModel(get(), get(), get(), get()) }
    viewModel { (id: String) ->
        CollectionViewModel(id, get(), get(), get(), get(), get(), get(), get(), get())
    }
    viewModel { (place: NotePlace) -> NoteViewModel(place, get(), get(), get()) }
    viewModel { (studyId: String, id: String) -> FindingViewModel(studyId, id, get(), get(), get(), get()) }
    viewModel { (studyId: String, findingId: String) ->
        FindingAyahsViewModel(studyId, findingId, get(), get(), get(), get())
    }
    viewModel { (root: String) -> RootNoteViewModel(root, get(), get()) }
}
