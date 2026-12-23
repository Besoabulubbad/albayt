package app.albayt.core.quran

import android.content.Context
import androidx.work.WorkerFactory
import app.albayt.core.model.PageFont
import app.albayt.core.model.SurahNameFont
import app.albayt.core.quran.db.QuranDatabase
import app.albayt.core.quran.font.AndroidFontFetcher
import app.albayt.core.quran.font.AndroidFontFiles
import app.albayt.core.quran.font.AndroidPageFontCache
import app.albayt.core.quran.font.FontDownloadScheduler
import app.albayt.core.quran.font.FontFetcher
import app.albayt.core.quran.font.FontFiles
import app.albayt.core.quran.font.FontWorkerFactory
import app.albayt.core.quran.font.PageFontProvider
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.font.StorePageFontProvider
import app.albayt.core.quran.font.StoreSurahNameFontProvider
import app.albayt.core.quran.font.SurahNameFontProvider
import app.albayt.core.quran.font.WorkManagerFontScheduler
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import java.io.File

/** Keeps the copy in `noBackupFilesDir/quran`: it is rebuilt from the APK, so it never goes into a backup. */
internal class AndroidQuranStorage(
    private val context: Context,
    private val directory: File = File(context.noBackupFilesDir, "quran"),
) : QuranStorage {

    private val database = File(directory, BundledQuranDatabase.FILE_NAME)
    private val marker = File(directory, "installed.version")

    override fun installedVersion(): String? =
        marker.takeIf { it.exists() && database.exists() }?.readText()?.trim()

    override fun install(database: ByteArray, version: String) {
        directory.mkdirs()
        marker.delete()
        val partial = File(directory, "${BundledQuranDatabase.FILE_NAME}.partial")
        partial.writeBytes(database)
        listOf("", "-journal", "-wal", "-shm").forEach { File(directory, BundledQuranDatabase.FILE_NAME + it).delete() }
        check(partial.renameTo(this.database)) { "Could not install the Quran database" }
        marker.writeText(version)
    }

    // An absolute name opens the file where it is instead of in the default databases directory.
    override fun openDriver(): SqlDriver = AndroidSqliteDriver(QuranDatabase.Schema, context, database.absolutePath)
}

internal actual val quranStorageModule: Module = module {
    single<QuranStorage> { AndroidQuranStorage(get()) }
    single<FontFiles> { AndroidFontFiles(get<Context>()) }
    single<FontFetcher> { AndroidFontFetcher() }
    single<FontDownloadScheduler> { WorkManagerFontScheduler(get()) }
    single { FontWorkerFactory(get()) } bind WorkerFactory::class
    single<PageFontProvider> {
        val cache = get<AndroidPageFontCache>()
        StorePageFontProvider(get(), get()) { page ->
            withContext(Dispatchers.IO) { cache.ttf(page) }?.let { PageFont.Exact(page, it.path) }
        }
    }
    single { AndroidPageFontCache(get<Context>(), get<PageFontStore>()) }
    single<SurahNameFontProvider> {
        val cache = get<AndroidPageFontCache>()
        StoreSurahNameFontProvider(get()) {
            withContext(Dispatchers.IO) { cache.surahNamesTtf() }?.let { SurahNameFont(file = it.path) }
        }
    }
}
