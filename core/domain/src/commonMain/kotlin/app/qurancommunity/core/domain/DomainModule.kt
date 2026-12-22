package app.qurancommunity.core.domain

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Koin module: the use cases. */
val domainModule: Module = module {
    factoryOf(::GetAyahStudy)
    factoryOf(::GetMoonToday)
    factoryOf(::GetTilawaToday)
    factory { PickTadhkira(get(), get(), get(), get()) }
    factoryOf(::GetReadingWeek)
    factoryOf(::GetQuranIndex)
    factoryOf(::SearchQuranText)
    factoryOf(::ReadMushaf)
    factoryOf(::AyahActions)
    factoryOf(::DownloadedMushafFonts) bind MushafFonts::class
    factoryOf(::DeviceDownloads) bind Downloads::class
    factoryOf(::ReaderSettings)
    factoryOf(::Listening)
}
