package app.albayt.core.astronomy

import app.albayt.core.astronomy.resources.Res
import app.albayt.core.model.MonthCount
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Koin module: the [Sky] and its [SunAndStars] on Astronomy Engine, its notable moments, and the bundled stars
 * and city list.
 */
val astronomyModule: Module = module {
    // The engine asks how the person counts the month each time it counts; with nobody to ask, the app's own way.
    single<Sky> { EngineSky(getOrNull() ?: MonthCountSource { MonthCount.Crescent }) }
    // The engine keeps nothing between calls, so a second one costs nothing.
    single<SunAndStars> { EngineSky(getOrNull() ?: MonthCountSource { MonthCount.Crescent }) }
    single<NotableMoments> { EngineMoments(get()) }
    single<StarsAroundMoon> { BundledStars { path -> Res.readBytes(path) } }
    single<CityDirectory> { BundledCities { path -> Res.readBytes(path) } }
}
