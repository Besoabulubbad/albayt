package app.albayt.app.shared.pagecheck.whole

import app.albayt.app.shared.pagecheck.ClipCheck
import app.albayt.app.shared.pagecheck.Letters
import app.albayt.core.model.ClipRun
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

/** Each of the 6,236 ayahs set as a clip, in three shapes, in the open, inside the arch and as its page has it. */
internal abstract class WholeQuranInClips(private val letters: Letters) : ClipCheck() {

    @Before
    fun asked() = askedFor()

    @Test
    fun every_ayah() {
        assumeFonts(letters)
        var set = 0
        val found = surahs().flatMap { surah ->
            (1..surah.ayahCount).flatMap { ayah ->
                set++
                val content = content(ClipRun(surah.number, ayah, ayah))
                problems(content, letters).also { forget(content.pages.map { page -> page.number }) }
            }
        }
        println("CLIP CHECK ${letters.named}: $set ayahs, ${found.size} faults")
        assertEquals(emptyList(), found.take(SHOWN))
        assertEquals(AYAHS, set)
    }

    private companion object {
        const val SHOWN = 40
        const val AYAHS = 6_236
    }
}

internal class WholeQuranInClipsInItsFonts : WholeQuranInClips(Letters.Printed)
internal class WholeQuranInClipsInTheFallback : WholeQuranInClips(Letters.Fallback)
