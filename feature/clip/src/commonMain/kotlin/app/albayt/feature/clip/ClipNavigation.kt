package app.albayt.feature.clip

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.model.ClipRun
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.Navigator
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** «مقطع فيديو» (design v10 V2 to V6, ADR 0074). */
fun EntryProviderScope<NavKey>.clipEntries(navigator: Navigator) {
    entry<ClipKey> { key -> ClipRoute(ClipRun(key.surah, key.from, key.to), navigator) }
}

/** Koin module: the page of a clip, keyed by the ayahs it opens with. */
val clipPageModule: Module = module {
    viewModel { (run: ClipRun) -> ClipViewModel(run, get(), get(), get(), get(), get()) }
}
