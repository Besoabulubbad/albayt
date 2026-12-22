package app.qurancommunity.core.domain

import app.qurancommunity.core.audio.SurahNames
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.quran.QuranReader
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Koin module: the use cases. */
val domainModule: Module = module {
    factoryOf(::GetAyahStudy)
    factoryOf(::GetMoonToday)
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
    factoryOf(::Listening)
    single<SurahNames> {
        val quran = get<QuranReader>()
        SurahNames { surah -> (quran.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name }
    }
}
