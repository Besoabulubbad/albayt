package app.albayt.feature.live

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.NoLiveSound
import app.albayt.core.domain.VoiceLiveSound
import app.albayt.core.live.LiveId
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.ReciteKey
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.canBeHeard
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
 * Koin module: [LiveViewModel] and [ReciteViewModel], each given the live whose page it is; and the sound of a live,
 * one for the app: by the voice server where this build and this phone have a voice ([VoiceLiveSound]), and none
 * where they do not ([NoLiveSound]). What is typed in a live's chat and has not arrived is held once for the app
 * ([ChatMemory]), so that it outlives the page it was typed on.
 */
val liveModule: Module = module {
    single<LiveSound> {
        val voice = get<Voice>()
        if (voice.canBeHeard) VoiceLiveSound(voice, get(), get(), get()) else NoLiveSound
    }
    single { WhatTakesAMicrophone(get(), get()) }
    single { ChatMemory() }
    // Two pages, one kind of argument: each is asked for by its own type.
    viewModel { (live: String) ->
        LiveViewModel(LiveId(live), get(), get(), get(), get(), get(), get(), get(), get(), get())
    }
    viewModel { (live: String) ->
        ReciteViewModel(LiveId(live), get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
    }
}
