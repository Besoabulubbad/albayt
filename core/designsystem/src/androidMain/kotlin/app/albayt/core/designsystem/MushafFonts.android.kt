package app.albayt.core.designsystem

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily =
    KeptFamilies.always(File(checkNotNull(file) { "Android draws a downloaded font from its TTF file" }))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily =
    KeptFamilies.lately(File(checkNotNull(font.file) { "Android draws a page font from its TTF file" }))

internal actual fun loadedPageFontFamily(font: PageFont.Exact): FontFamily? {
    val file = File(checkNotNull(font.file) { "Android draws a page font from its TTF file" })
    if (!file.isFile) return null
    // Built here, so the file is read once, now: a family made from the file alone reads it when first drawn.
    val typeface: Typeface? = runCatching { Typeface.Builder(file).build() }.getOrNull()
    return typeface?.let { FontFamily(it) }
}

internal actual val verseLayoutAhead: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

/**
 * The families already made from a font's file, so that a file is opened and read as a font once, not each time a
 * screen that draws with it arrives. Android reads the file the moment a family is made of it, on the thread that
 * makes it, and the family holds what was read; a new family for the same file reads it again. Made anew by each
 * screen as it was composed, that was a fifteenth of the frame in which قُرآن's index arrives (measured on this
 * machine, 25 December 2026).
 *
 * - A font that is one for the whole app (the surahs' names) is kept [always].
 * - Of the pages' fonts the [PAGES] asked for [lately] are kept: the pages the reader holds ready, and the first
 *   page's, which draws every basmala. A page's font is about 150 KB of its file held open, so this holds about a
 *   megabyte; a page left longer ago is read again when it is opened again.
 *
 * A file is known by its path and its length: one fetched again in another shape is read anew.
 */
internal object KeptFamilies {
    private data class Known(val path: String, val length: Long)

    private val forever = HashMap<Known, FontFamily>()

    /** In the order they were last asked for: the eldest is the first to go. */
    private val pages = object : LinkedHashMap<Known, FontFamily>(PAGES, LOAD, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Known, FontFamily>): Boolean = size > PAGES
    }

    @Synchronized
    fun always(file: File): FontFamily = forever.getOrPut(known(file)) { FontFamily(Font(file)) }

    @Synchronized
    fun lately(file: File): FontFamily = pages.getOrPut(known(file)) { FontFamily(Font(file)) }

    private fun known(file: File) = Known(file.path, file.length())

    const val PAGES = 8
    private const val LOAD = 0.75f
}
