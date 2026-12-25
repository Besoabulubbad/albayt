package app.albayt.feature.shelf

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Koin module: the shelf's ViewModel. */
val shelfModule: Module = module {
    viewModelOf(::ShelfViewModel)
}
