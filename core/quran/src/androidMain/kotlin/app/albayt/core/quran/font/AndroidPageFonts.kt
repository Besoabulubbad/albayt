package app.albayt.core.quran.font

import android.content.Context
import java.io.File

/** Page fonts in `noBackupFilesDir/mushaf/<print>`: rebuilt by download, so never in a backup. */
internal class AndroidFontFiles(private val directory: File) : FontFiles {

    constructor(context: Context) : this(File(context.noBackupFilesDir, "mushaf/${FontSource.DIRECTORY}"))

    override fun read(name: String): ByteArray? = File(directory, name).takeIf { it.isFile }?.readBytes()

    override fun exists(name: String): Boolean = File(directory, name).isFile

    override fun write(name: String, bytes: ByteArray) {
        directory.mkdirs()
        val partial = File(directory, "$name.partial")
        partial.writeBytes(bytes)
        if (!partial.renameTo(File(directory, name))) {
            partial.delete()
            error("Could not store $name")
        }
    }

    override fun delete(name: String) {
        File(directory, name).delete()
    }

    override fun deleteSiblings() {
        directory.parentFile?.listFiles().orEmpty().filter { it != directory }.forEach { it.deleteRecursively() }
    }
}

/**
 * Android draws only TTF/OTF, so a page's WOFF is inflated to a TTF the first time the page is drawn and kept in a
 * small cache of recent pages (ADR 0016). The cache is rebuilt from the stored WOFF if the system clears it.
 *
 * **A file that was given out is kept for as long as the app runs.** Whoever asked holds its path and draws with it
 * later: a page turned back to after a long sitting, the basmala of a surah thirty pages on. When it was gone by then
 * Android drew the page's codes in the phone's own font (found 27 December 2026). The next start prunes what it left.
 */
class AndroidPageFontCache internal constructor(
    private val store: PageFontStore,
    private val directory: File,
    private val keep: Int = DEFAULT_KEEP,
) {
    constructor(context: Context, store: PageFontStore) : this(store, File(context.cacheDir, DIRECTORY)) {
        // Earlier caches: hinted, then with the hinting's per-size widths, then other prints.
        OLD_DIRECTORIES.forEach { File(context.cacheDir, it).deleteRecursively() }
    }

    /** The names of the files given out since the app started. */
    private val given = HashSet<String>()

    /** The page's TTF file, or null when the page is not downloaded. */
    @Synchronized
    fun ttf(page: Int): File? {
        PageFontStore.requirePage(page)
        val file = File(directory, "p$page.ttf")
        given += file.name
        if (file.isFile) {
            file.setLastModified(System.currentTimeMillis())
            return file
        }
        val font = store.decoded(page) ?: return null
        directory.mkdirs()
        val partial = File(directory, "${file.name}.partial")
        partial.writeBytes(Woff.unhinted(font)) // FreeType mangles some QPC glyphs with their hinting
        partial.renameTo(file)
        prune()
        return file
    }

    /** The surah-name font as a TTF (kept beside the page cache, never pruned), or null when not downloaded. */
    @Synchronized
    fun surahNamesTtf(): File? {
        val file = File(directory, SURAH_NAMES_TTF)
        if (file.isFile) return file
        val font = store.readSurahNames()?.let { woff ->
            runCatching { Woff.decode(woff) }.getOrElse {
                store.deleteSurahNames()
                null
            }
        } ?: return null
        directory.mkdirs()
        val partial = File(directory, "$SURAH_NAMES_TTF.partial")
        partial.writeBytes(Woff.unhinted(font))
        partial.renameTo(file)
        return file
    }

    private fun prune() {
        directory.listFiles { f -> f.name.endsWith(".ttf") }.orEmpty()
            .sortedByDescending { it.lastModified() }
            .drop(keep)
            .filterNot { it.name in given }
            .forEach { it.delete() }
    }

    private companion object {
        const val DEFAULT_KEEP = 30
        const val DIRECTORY = "mushaf-ttf-1405"
        val OLD_DIRECTORIES = listOf("mushaf-ttf", "mushaf-ttf-unhinted", "mushaf-ttf-outline-widths")

        /** Not ".ttf", so pruning the page cache leaves it alone. */
        const val SURAH_NAMES_TTF = "sura_names.font"
    }
}
