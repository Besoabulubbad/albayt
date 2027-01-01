package app.albayt.core.quran

import app.albayt.core.quran.font.PageFontDownloader
import app.albayt.core.quran.font.PageFontStore
import org.koin.core.module.Module
import org.koin.dsl.module

/** Where the platform keeps the installed copy and the downloaded page fonts. */
internal expect val quranStorageModule: Module

/** Koin module: [QuranReader] over the bundled database and [ContentReader] over the bundled content. */
val quranModule: Module = module {
    includes(quranStorageModule)
    single { QuranDatabaseProvider(get()) }
    single<QuranReader> { SqlQuranReader(get(), get()) }
    single<ContentReader> { BundledContentReader(get(), get()) }
    single { QuranTextIndex(get(), get()) }
    single { IndexedQuranSearch(get(), get(), get(), get()) }
    single<QuranSearch> { get<IndexedQuranSearch>() }
    single<StudySearches> { IndexedStudySearches(get(), get(), get()) }
    single<QuranStudy> { StudyWithSearches(SqlQuranStudy(get(), get(), get(), get(), get()), get()) }
    single {
        val provider = get<QuranDatabaseProvider>()
        val glyphs: suspend (Int) -> Set<Int> = { page ->
            provider.get().quranQueries.pageGlyphs(page.toLong()).executeAsList()
                .flatMapTo(HashSet()) { glyph -> glyph.map(Char::code) }
        }
        PageFontStore(get(), glyphs)
    }
    single { PageFontDownloader(get(), get()) }
}
