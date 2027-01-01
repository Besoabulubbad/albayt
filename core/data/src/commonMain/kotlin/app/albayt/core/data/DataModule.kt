package app.albayt.core.data

import app.albayt.core.astronomy.MonthCountSource
import app.albayt.core.database.KeptFile
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

/** Koin module: the repositories. */
val dataModule: Module = module {
    single<CollectionsRepository> { LocalCollectionsRepository(get(), get(), get(), get()) }
    single<StudyWordsRepository> { LocalStudyWordsRepository(get(), get(), get()) }
    single<StudyPartsRepository> { LocalStudyPartsRepository(get(), get(), get(), get()) }
    single<FindingsRepository> { LocalFindingsRepository(get(), get(), get(), get()) }
    single<RootNotesRepository> { LocalRootNotesRepository(get(), get(), get(), get()) }
    single<NotesRepository> { LocalNotesRepository(get(), get(), get(), get()) }
    single<ReadingRepository> { LocalReadingRepository(get(), get(), get()) }
    single { LocalSearchHistoryRepository(get(), get(), get()) } binds
        arrayOf(SearchHistoryRepository::class, KeptSearches::class)
    single<PreferencesRepository> { LocalPreferencesRepository(get(), get()) }
    // The engine asks this each time it counts a night (core:astronomy's module looks for it).
    single { MonthCountStore(get()) }
    single { UsageStore(get(), get(), whole = { get<KeptFile>().news.value == null }) }
    single<MonthCountSource> { get<MonthCountStore>().let { store -> MonthCountSource { store.current() } } }
    single<SkyRepository> { EngineSkyRepository(get()) }
    single<StarsRepository> { BundledStarsRepository(get()) }
    single<CityRepository> { BundledCityRepository(get(), get()) }
    single<MoonCalendarRepository> { EngineMoonCalendar(get(), get(), get()) }
    single<SunAndStarsRepository> { EngineSunAndStars(get(), get()) }
    single<SunTimesRepository> { EngineSunTimes(get()) }
}
