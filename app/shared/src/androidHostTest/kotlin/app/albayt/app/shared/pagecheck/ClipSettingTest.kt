package app.albayt.app.shared.pagecheck

import app.albayt.core.model.ClipRun
import org.junit.Test
import kotlin.test.assertEquals

/**
 * How a clip sets its verse (docs/testing/clips.md): every word once, in its room, none on another, in each shape. The
 * whole Quran is set in `whole`; here are the ayahs that are hardest to set, and runs of more than one.
 */
internal class ClipSettingTest : ClipCheck() {

    @Test
    fun in_the_printed_fonts() = check(Letters.Printed)

    @Test
    fun in_the_fallback_font() = check(Letters.Fallback)

    private fun check(letters: Letters) {
        assumeFonts(letters)
        assertEquals(emptyList(), RUNS.flatMap { problems(content(it), letters) })
    }

    private companion object {
        val RUNS = listOf(
            ClipRun(1, 1, 7), // the frame's two pages
            ClipRun(2, 1, 5),
            ClipRun(2, 282, 282), // the longest ayah
            ClipRun(20, 1, 3), // an ayah of one word
            ClipRun(55, 64, 64),
            ClipRun(2, 145, 147), // two pages, and an ayah before and after on each
            ClipRun(56, 22, 23), // an ayah the reciter says twice
            ClipRun(12, 41, 41),
            ClipRun(37, 130, 130), // where his words and the print's are parted differently
            ClipRun(112, 1, 4), // lines the print has in the middle
            ClipRun(108, 1, 3),
        )
    }
}
