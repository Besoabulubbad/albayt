package app.albayt.feature.mushaf

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
import app.albayt.core.navigation.RadioKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The reader's destination: the Mushaf at a page or a verse. Its page fills the width of the screen, where every
 * other page keeps to its column (design answers, "Sizes").
 *
 * [openRadio] opens the radio's own page from the words of the radio's dock, which the reader holds while the radio
 * plays. The app's shell gives its own, which also counts that page as reached through the dock.
 */
fun EntryProviderScope<NavKey>.mushafEntries(
    navigator: Navigator,
    openRadio: () -> Unit = { navigator.goTo(RadioKey) },
) {
    entry<MushafKey>(metadata = PageMeta.fillsWidth) { key -> MushafRoute(key, navigator, openRadio) }
}

/** Koin module: the reader's ViewModel, keyed by where it opens. */
val mushafModule: Module = module {
    viewModel { (key: MushafKey) ->
        MushafViewModel(
            key,
            get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(),
            daily = get(),
            door = get(),
            parts = get(),
            clips = get(),
        )
    }
}
