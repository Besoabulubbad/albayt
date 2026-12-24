package app.albayt.core.data

import org.koin.core.module.Module
import org.koin.dsl.module

/** Koin module: the repositories. */
val dataModule: Module = module {
    single<CollectionsRepository> { LocalCollectionsRepository(get(), get(), get()) }
    single<ReadingRepository> { LocalReadingRepository(get(), get(), get()) }
    single<SearchHistoryRepository> { LocalSearchHistoryRepository(get(), get(), get()) }
    single<PreferencesRepository> { LocalPreferencesRepository(get(), get()) }
    single<ReadingTimeRepository> { LocalReadingTimeRepository(get(), get()) }
    single<SkyRepository> { EngineSkyRepository(get()) }
    single<CityRepository> { BundledCityRepository(get(), get()) }
    single<MoonCalendarRepository> { EngineMoonCalendar(get(), get()) }
    single<SunAndStarsRepository> { EngineSunAndStars(get(), get()) }
}
