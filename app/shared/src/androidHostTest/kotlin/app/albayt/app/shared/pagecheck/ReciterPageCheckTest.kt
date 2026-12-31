package app.albayt.app.shared.pagecheck

import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The page a live's reciter reads from, in the check that runs with every check (docs/testing/quran.md, "The page
 * check"): the pages below on the owner's phone as he has it, his phone's class, the narrowest and the design's; and a
 * whole live walked through on one page, whose words must not move. The whole Mushaf is `WholeMushafUnderALive`.
 */
internal class ReciterPageCheckTest : ReciterPageCheck() {

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun the_owner_s_own_phone_in_the_printed_fonts() = checkReciter(Screen.Zoomed, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun the_owner_s_own_phone_in_the_fallback_font() = checkReciter(Screen.Zoomed, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.OWNER)
    fun his_phone_s_class_in_the_printed_fonts() = checkReciter(Screen.Owner, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.OWNER)
    fun his_phone_s_class_in_the_fallback_font() = checkReciter(Screen.Owner, Letters.Fallback, SAMPLE)

    @Test
    @Config(qualifiers = Screen.NARROW)
    fun the_narrowest_phone_in_the_printed_fonts() = checkReciter(Screen.Narrow, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.DESIGN)
    fun the_design_s_phone_in_the_printed_fonts() = checkReciter(Screen.Design, Letters.Printed, SAMPLE)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun no_word_moves_through_a_whole_live_at_100() = still(textScale = 1f)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun no_word_moves_through_a_whole_live_at_130() = still(textScale = 1.3f)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun no_word_moves_through_a_whole_live_at_200() = still(textScale = 2f)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun a_nudge_is_under_its_own_word_and_hides_none_of_it_in_the_printed_fonts() = checkNudge(SAMPLE, Letters.Printed)

    @Test
    @Config(qualifiers = Screen.ZOOMED)
    fun a_nudge_is_under_its_own_word_and_hides_none_of_it_in_the_fallback_font() =
        checkNudge(SAMPLE, Letters.Fallback)

    /** The bar over the page is where a longer word would first go under another. */
    @Test
    @Config(qualifiers = Screen.NARROW)
    fun no_word_moves_through_a_whole_live_on_the_narrowest_phone() = TextScales.forEach {
        checkStill(page = 22, Letters.Fallback, it)
    }

    /** The frame of pages 1 and 2, a full page, and one with a surah's band and its basmala. */
    private fun still(textScale: Float) = listOf(1, 22, 50).forEach { page ->
        checkStill(page, Letters.Fallback, textScale)
        if (printedFonts != null) checkStill(page, Letters.Printed, textScale)
    }

    private companion object {
        /** The frame, full pages, surahs that open at the top, lower down and with no basmala, and the widest lines. */
        val SAMPLE = listOf(1, 2, 3, 22, 50, 106, 187, 189, 210, 454, 585, 604)
    }
}
