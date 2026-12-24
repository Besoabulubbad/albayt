package app.albayt.core.domain

import app.albayt.core.audio.SurahNames
import app.albayt.core.common.AppResult
import app.albayt.core.quran.QuranReader
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Koin module: the use cases. */
val domainModule: Module = module {
    factoryOf(::GetAyahStudy)
    factoryOf(::GetMoonToday)
    factoryOf(::GetMoonTonight)
    factoryOf(::CityChoice)
    factoryOf(::GetMoonMonth)
    factoryOf(::GetNextCrescent)
    factoryOf(::GetNotableMoments)
    factoryOf(::GetMoonDoors)
    factoryOf(::GetMoonWithSun)
    factoryOf(::GetMoonRoad)
    singleOf(::MoonReminderSettings)
    factoryOf(::MonthCountChoice)
    factoryOf(::MoonRemindersAsked)
    factoryOf(::PlanMoonReminders)
    factoryOf(::MomentReminderTime)
    factoryOf(::GetTilawaToday)
    factory { PickTadhkira(get(), get(), get(), get()) }
    factoryOf(::GetReadingWeek)
    singleOf(::GetQuranIndex) // keeps the index it built
    factoryOf(::SearchQuranText)
    factoryOf(::PrepareQuran)
    factoryOf(::ReadMushaf)
    factoryOf(::AyahActions)
    factoryOf(::DownloadedMushafFonts) bind MushafFonts::class
    factoryOf(::DeviceDownloads) bind Downloads::class
    factoryOf(::DownloadsInvitation)
    factoryOf(::ReaderSettings)
    factoryOf(::AppSettings)
    singleOf(::UsageCounting) // counts one opening each time the app starts
    factoryOf(::Listening)
    single<SurahNames> {
        val quran = get<QuranReader>()
        SurahNames { surah -> (quran.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name }
    }
}
