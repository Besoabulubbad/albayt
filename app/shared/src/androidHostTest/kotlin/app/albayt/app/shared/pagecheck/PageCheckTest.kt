package app.albayt.app.shared.pagecheck

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The page check that runs with every check (docs/testing/quran.md, "The page check"): the pages below, on the five
 * screens at the three text sizes, with no recitation and with one under way, in the printed fonts (when QPC_WOFF_DIR
 * gives them) and in the fallback. The whole Mushaf is `WholeMushaf`, which runs when asked for.
 */
internal class PageCheckTest : PageCheck() {

    @Test
    @Config(qualifiers = Screen.NARROW)
    fun a_narrow_screen_in_the_printed_fonts() = check(Screen.Narrow, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.NARROW)
    fun a_narrow_screen_in_the_fallback_font() = check(Screen.Narrow, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.OWNER)
    fun the_owner_s_phone_in_the_printed_fonts() = check(Screen.Owner, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.OWNER)
    fun the_owner_s_phone_in_the_fallback_font() = check(Screen.Owner, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.DESIGN)
    fun the_design_screen_in_the_printed_fonts() = check(Screen.Design, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.DESIGN)
    fun the_design_screen_in_the_fallback_font() = check(Screen.Design, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.COLUMN)
    fun a_column_wide_screen_in_the_printed_fonts() = check(Screen.Column, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.COLUMN)
    fun a_column_wide_screen_in_the_fallback_font() = check(Screen.Column, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.ON_ITS_SIDE)
    fun a_phone_on_its_side_in_the_printed_fonts() = check(Screen.OnItsSide, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.ON_ITS_SIDE)
    fun a_phone_on_its_side_in_the_fallback_font() = check(Screen.OnItsSide, Letters.Fallback, SAMPLE)

    /**
     * A long sitting: forty-nine pages turned, each page's font asked for once, as the reader asks. Then آل عمران
     * opens, whose basmala is drawn in the first page's font, and the reader turns back to page 5. Both fonts' files
     * had left the phone's cache by then, and Android drew their codes in its own font: a page of letters of no verse.
     */
    @Test
    @Config(qualifiers = Screen.OWNER)
    fun a_page_after_a_long_sitting_is_still_in_its_own_letters() {
        assumeFonts(Letters.Printed)
        val given = runBlocking { (1..FAR).associateWith { printedFont(it) } }
        val found = listOf(FAR, NEAR).flatMap { page ->
            val drawn = draw(page, given)
            problemsOf(Case(page, Look(Screen.Owner, Letters.Printed, 1f)), layOut(drawn, 1f), drawn.printed)
        }
        assertEquals(emptyList(), found)
    }

    private companion object {
        /** البقرة ends and آل عمران opens on the first; the second was turned from forty-five pages before. */
        const val FAR = 50
        const val NEAR = 5

        /**
         * Pages chosen for what they hold, not at random:
         * - 1 and 2, in the frame;
         * - 3, a full page of fifteen lines;
         * - 50, a surah opening at the top; 106, one opening lower down; 187, one with no basmala; 604, three surahs;
         * - 189, whose lines are the widest of the Mushaf, and 585 and 210 after it;
         * - 34, 423 and 579, whose fonts carry shaping tables; 565, whose font is built unlike the others;
         * - 254, where the build corrects a glyph (ADR 0033); 454, whose line 11 carries a sajda mark;
         * - 6, 17, 30, 123, 216, 336 and 520, where the first whole run found the worst of each fault ([KnownFaults]).
         */
        val SAMPLE = listOf(
            1, 2, 3, 6, 17, 30, 34, 50, 106, 123, 187, 189, 210, 216, 254, 336, 423, 454, 520, 565, 579, 585, 604,
        )
    }
}
