package app.albayt.core.domain

import app.albayt.core.audio.ListeningChoices
import app.albayt.core.audio.RecitationUsage
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.RadioChoices
import app.albayt.core.audio.radio.RadioUsage
import app.albayt.core.clip.ClipMaker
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
    factoryOf(::GetStarsAroundMoon)
    factoryOf(::GetMoonChange)
    factoryOf(::GetOnAirNow)
    factoryOf(::LastSearches)
    factoryOf(::CityChoice)
    singleOf(::DailyReadingStore)
    singleOf(::DailyHizbs) // keeps the spans it read
    singleOf(::DailyReading)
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
    factory { PickTadhkira(get(), get(), get(), get()) }
    singleOf(::GetQuranIndex) // keeps the index it built
    factoryOf(::SearchQuranText)
    factoryOf(::VerseListLook)
    factoryOf(::PrepareQuran)
    factoryOf(::ReadMushaf)
    factoryOf(::AyahActions)
    factoryOf(::Shelf)
    factoryOf(::Studying)
    factoryOf(::StudySearching)
    factoryOf(::StudyParts)
    factoryOf(::KeptOfAyah)
    singleOf(::Notes) // what is typed is kept to its end after its page has gone
    singleOf(::RootNotes) // and so are these two
    singleOf(::Findings)
    factoryOf(::DownloadedMushafFonts) bind MushafFonts::class
    factoryOf(::DownloadedVerseFonts) bind VerseFonts::class
    factoryOf(::DownloadAsks)
    factoryOf(::DeviceDownloads) bind Downloads::class
    factoryOf(::ReaderSettings)
    factoryOf(::AppSettings)
    factoryOf(::ChosenWallpaper)
    singleOf(::UsageCounting) // counts one opening each time the app starts
    singleOf(::RoleHeld)
    singleOf(::RoleNews)
    factoryOf(::Listening)
    singleOf(::DeviceListeningChoices) bind ListeningChoices::class // keeps the Mushaf's parts it read
    factoryOf(::ListeningSettings)
    singleOf(::ListeningCounts) bind RecitationUsage::class
    factoryOf(::Radio)
    factory { ClipsOffered(get<ClipMaker>().can) }
    factoryOf(::DeviceClips) bind Clips::class // one for each page: it holds the sound that page plays
    singleOf(::RadioCounts) bind RadioUsage::class
    factoryOf(::LiveVerses)
    // The app's own words for a place come with the page that asks.
    factory { (words: PlaceWords) -> FirstAyahOfAPlace(words, get(), get(), get(), get()) } bind AyahByName::class
    factoryOf(::LivePortions)
    singleOf(::LiveLeaving) // a live is left after its page has gone
    factoryOf(::LiveTurn)
    singleOf(::liveSound)
    singleOf(::LiveBeside) // a live goes on after its page has gone
    singleOf(::DeviceRadioChoices) bind RadioChoices::class
    single<SurahNames> {
        val quran = get<QuranReader>()
        SurahNames { surah -> (quran.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name }
    }
}
