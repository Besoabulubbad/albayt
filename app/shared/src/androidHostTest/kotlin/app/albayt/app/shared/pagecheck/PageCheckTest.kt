package app.albayt.app.shared.pagecheck

import org.junit.Test
import org.robolectric.annotation.Config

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

    private companion object {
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
