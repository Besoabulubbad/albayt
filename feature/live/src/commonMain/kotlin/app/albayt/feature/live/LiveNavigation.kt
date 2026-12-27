package app.albayt.feature.live

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.live.LiveId
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.ReciteKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The live's destinations: the listener's page of one live, which «انضم للبث» opens from the live's card on ذِكر; and
 * the reciter's page of his own, which «ابدأ» opens from his line there.
 */
fun EntryProviderScope<NavKey>.liveEntries(navigator: Navigator) {
    entry<LiveKey> { key -> LiveRoute(navigator, key.live) }
    entry<ReciteKey> { key -> ReciteRoute(navigator, key.live) }
}

/**
 * Koin module: [LiveViewModel] and [ReciteViewModel], each given the live whose page it is; and the sound of a live, bound to none until the
 * voice is built ([NoLiveSound]). The module that owns the voice gives its own in this one's place.
 */
val liveModule: Module = module {
    single<LiveSound> { NoLiveSound }
    viewModel { (live: String) -> LiveViewModel(LiveId(live), get(), get(), get(), get(), get(), get()) }
    viewModel { (live: String) ->
        ReciteViewModel(LiveId(live), get(), get(), get(), get(), get(), get(), get(), get(), get())
    }
}
