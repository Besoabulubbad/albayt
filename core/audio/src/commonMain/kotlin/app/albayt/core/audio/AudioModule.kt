package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationStore
import app.albayt.core.audio.radio.OnAirStations
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStations
import app.albayt.core.audio.radio.StationSound
import app.albayt.core.common.CorrectedClock
import app.albayt.core.common.SteadyTime
import app.albayt.core.common.net
import app.albayt.core.model.Reciter
import app.albayt.core.platform.NetworkInfo
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.TimeSource

/** The platform's [AudioEngine], and its storage and scheduler for downloads. */
internal expect val audioEngineModule: Module

/**
 * Koin module: one [RecitationPlayer] for the app, over the platform engine, and one [RecitationDownloader]. The
 * player lives as long as the app, not as long as a screen: it follows the recitation, and counts «مؤقت النوم», while
 * the app is in the background. The domain gives it the surahs' names, the person's choices and the usage counts.
 *
 * **The reciters** (ADR 0076). The one [RecitationSource] is علي جابر's; the [OtherReciters] have their own. The
 * player asks the one the person chose, and each reciter's station plays its own (ADR 0077).
 *
 * [OneSound] is the app's one: every player over the engine is given it, the recitation's and the radio's.
 *
 * **The radio** (ADR 0052) has its one [RadioPlayer], which lives as long as the app too. Its stations are the
 * app's own ([OnAirStations]: a table for each reciter and the loop's fixed start), and its clock is the one
 * [CorrectedClock]: the phone's clock, corrected by the time of the `recitation` function's answers, which
 * [FunctionRecitationSource] hands it, or of the host a station's surah comes from ([StationSound]), and held against
 * [SteadyTime]. Only the radio reads that clock; the
 * recitation's timer and everything else stay on the phone's own. The domain gives the radio its timer's choice and
 * its usage counts. The radio says which ayah is on air, for the Mushaf page, only once that clock has been
 * corrected: until then what this phone plays is not known to be what is on air.
 */
val audioModule: Module = module {
    includes(audioEngineModule)
    single { HttpClient() }
    single<TimeSource.WithComparableMarks> { SteadyTime }
    single { CorrectedClock(phone = get(), steady = get()) }
    single { FunctionRecitationSource(get(), clock = get()) }
    single { RecitationStore(get()) }
    single<RecitationSource> {
        DeviceFirstRecitationSource(
            store = get(),
            remote = get<FunctionRecitationSource>(),
            records = get<FunctionRecitationSource>(),
            downloader = get(),
            dispatchers = get(),
        )
    }
    single { RecitationDownloader(get(), get<FunctionRecitationSource>(), get(), get(), get()) }
    single { OtherReciters(storage = get(), client = get(), clock = get(), dispatchers = get()) }
    single {
        RecitationDownloaders(
            mapOf(Reciter.AliJaber to get<RecitationDownloader>()) + get<OtherReciters>().downloaders,
        )
    }
    single { OneSound() }
    single {
        // The net under the player's work: what nothing caught does not end the app; the recitation says it failed.
        lateinit var player: RecitationPlayer
        val net = net { player.unexpected() }
        val choices = get<ListeningChoices>()
        player = RecitationPlayer(
            source = ChosenRecitationSource(
                sources = mapOf(Reciter.AliJaber to get<RecitationSource>()) + get<OtherReciters>().sources,
                chosen = choices::reciter,
            ),
            engine = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + net),
            names = get(),
            choices = choices,
            clock = get(),
            usage = get(),
            sound = get(),
            connected = get<NetworkInfo>().connected,
        )
        player
    }
    single<RadioStations> { OnAirStations(get<OtherReciters>().times) }
    single {
        // The same net under the radio's work: its state says that it failed.
        lateinit var radio: RadioPlayer
        val net = net { radio.unexpected() }
        val clock = get<CorrectedClock>()
        radio = RadioPlayer(
            stations = get(),
            source = get(),
            engine = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + net),
            names = get(),
            clock = clock,
            sound = get(),
            usage = get(),
            choices = get(),
            steady = get(),
            others = get<OtherReciters>().sources.entries.associate { (reciter, surahs) ->
                reciter.code to StationSound(surahs, client = get(), clock = clock)
            },
            connected = get<NetworkInfo>().connected,
        )
        radio
    }
}
