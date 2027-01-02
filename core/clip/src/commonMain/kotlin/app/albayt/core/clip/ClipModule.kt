package app.albayt.core.clip

import org.koin.core.module.Module
import org.koin.dsl.module

/** Koin module: the sound of a clip, and what makes, plays, saves and sends it (ADR 0074). */
val clipModule: Module = module {
    includes(clipPlatformModule)
    single { ClipTimes() }
    single<ClipSounds> { ServedClipSounds(get(), get(), get(), get()) }
}
