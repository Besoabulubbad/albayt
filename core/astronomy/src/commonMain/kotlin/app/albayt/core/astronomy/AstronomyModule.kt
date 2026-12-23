package app.albayt.core.astronomy

import app.albayt.core.astronomy.resources.Res
import org.koin.core.module.Module
import org.koin.dsl.module

/** Koin module: the [Sky] and its [SunAndStars] on Astronomy Engine, its notable moments, and the bundled city list. */
val astronomyModule: Module = module {
    single<Sky> { EngineSky() }
    single<SunAndStars> { EngineSky() } // the engine keeps nothing between calls, so a second one costs nothing
    single<NotableMoments> { EngineMoments(get()) }
    single<CityDirectory> { BundledCities { path -> Res.readBytes(path) } }
}
