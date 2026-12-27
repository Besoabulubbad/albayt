package app.albayt.core.designsystem

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.model.PageFont
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File

internal actual fun fontFamilyOf(identity: String, file: String?, bytes: ByteArray?): FontFamily? =
    KeptFamilies.always(File(checkNotNull(file) { "Android draws a downloaded font from its TTF file" }))

internal actual fun exactPageFontFamily(font: PageFont.Exact): FontFamily? = KeptFamilies.lately(font.ttf())

internal actual fun loadedPageFontFamily(font: PageFont.Exact): FontFamily? = familyIn(font.ttf())

private fun PageFont.Exact.ttf() = File(checkNotNull(file) { "Android draws a page font from its TTF file" })

/**
 * The font in [file], read here and now, or null when it is not there or is no font. A family made from the file
 * alone (`Font(file)`) reads it when it is first drawn, and one that finds nothing then draws in the phone's own font
 * without a word: a page's codes would come out as letters of no verse.
 */
private fun familyIn(file: File): FontFamily? {
    if (!file.isFile) return null
    val typeface: Typeface? = runCatching { Typeface.Builder(file).build() }.getOrNull()
    return typeface?.let { FontFamily(it) }
}

internal actual val verseLayoutAhead: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

/**
 * The families already made from a font's file, so that a file is opened and read as a font once, not each time a
 * screen that draws with it arrives. The file is read when its family is made ([familyIn]), on the thread that asks,
 * and the family holds what was read; a new family for the same file reads it again. Made anew by each screen as it
 * was composed, that was a fifteenth of the frame in which قُرآن's index arrives (measured on this machine,
 * 25 December 2026).
 *
 * - A font that is one for the whole app (the surahs' names) is kept [always].
 * - Of the pages' fonts the [PAGES] asked for [lately] are kept: the pages the reader holds ready, and the first
 *   page's, which draws every basmala. A page's font is about 150 KB of its file held open, so this holds about a
 *   megabyte; a page left longer ago is read again when it is opened again.
 *
 * A file is known by its path and its length: one fetched again in another shape is read anew. A file that could not
 * be read is not remembered as one, so it is read once it is there.
 */
internal object KeptFamilies {
    private data class Known(val path: String, val length: Long)

    private val forever = HashMap<Known, FontFamily>()

    /** In the order they were last asked for: the eldest is the first to go. */
    private val pages = object : LinkedHashMap<Known, FontFamily>(PAGES, LOAD, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Known, FontFamily>): Boolean = size > PAGES
    }

    @Synchronized
    fun always(file: File): FontFamily? = forever.orRead(file)

    @Synchronized
    fun lately(file: File): FontFamily? = pages.orRead(file)

    private fun MutableMap<Known, FontFamily>.orRead(file: File): FontFamily? {
        val known = Known(file.path, file.length())
        return this[known] ?: familyIn(file)?.also { this[known] = it }
    }

    const val PAGES = 8
    private const val LOAD = 0.75f
}
