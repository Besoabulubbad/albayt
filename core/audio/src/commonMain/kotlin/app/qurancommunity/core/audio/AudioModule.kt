package app.qurancommunity.core.audio

import app.qurancommunity.core.audio.download.RecitationDownloader
import app.qurancommunity.core.audio.download.RecitationStore
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/** The platform's [AudioEngine], and its storage and scheduler for downloads. */
internal expect val audioEngineModule: Module

/** Koin module: one [RecitationPlayer] for the app, over the platform engine, and one [RecitationDownloader]. */
val audioModule: Module = module {
    includes(audioEngineModule)
    single { HttpClient() }
    single { FunctionRecitationSource(get()) }
    single { RecitationStore(get()) }
    single<RecitationSource> { DeviceFirstRecitationSource(get(), get<FunctionRecitationSource>(), get()) }
    single { RecitationDownloader(get(), get<FunctionRecitationSource>(), get(), get(), get()) }
    single { RecitationPlayer(get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Main), names = get()) }
}
