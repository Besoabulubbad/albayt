package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationStore
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/** The platform's [AudioEngine], and its storage and scheduler for downloads. */
internal expect val audioEngineModule: Module

/**
 * Koin module: one [RecitationPlayer] for the app, over the platform engine, and one [RecitationDownloader]. The
 * player lives as long as the app, not as long as a screen: it follows the recitation, and counts «مؤقت النوم», while
 * the app is in the background. The domain gives it the surahs' names, the person's choices and the usage counts.
 *
 * [OneSound] is the app's one: every player over the engine is given it. The radio's player is not here yet: nothing
 * gives a station its table and the start of its loop (`RadioStations`; the map of stage 4, version 6).
 */
val audioModule: Module = module {
    includes(audioEngineModule)
    single { HttpClient() }
    single { FunctionRecitationSource(get()) }
    single { RecitationStore(get()) }
    single<RecitationSource> { DeviceFirstRecitationSource(get(), get<FunctionRecitationSource>(), get()) }
    single { RecitationDownloader(get(), get<FunctionRecitationSource>(), get(), get(), get()) }
    single { OneSound() }
    single {
        RecitationPlayer(
            source = get(),
            engine = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
            names = get(),
            choices = get(),
            clock = get(),
            usage = get(),
            sound = get(),
        )
    }
}
