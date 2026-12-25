package app.albayt.feature.mushaf

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The reader's destination: the Mushaf at a page or a verse. Its page fills the width of the screen, where every
 * other page keeps to its column (design answers, "Sizes").
 */
fun EntryProviderScope<NavKey>.mushafEntries(navigator: Navigator) {
    entry<MushafKey>(metadata = PageMeta.fillsWidth) { key -> MushafRoute(key, navigator) }
}

/** Koin module: the reader's ViewModel, keyed by where it opens. */
val mushafModule: Module = module {
    viewModel { (key: MushafKey) ->
        MushafViewModel(key, get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
    }
}
